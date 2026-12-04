using Efficiency.Api.Configuration;
using System.Text.Json.Serialization;
using Efficiency.Api.Logging;
using Efficiency.Api.Notifications;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Logging;
using Efficiency.Domain.Services;
using FluentValidation;
using Microsoft.AspNetCore.SignalR;
using Microsoft.Extensions.DependencyInjection.Extensions;

namespace Efficiency.Api;

public static class DependencyInjection
{
    public static IServiceCollection AddServices(this IServiceCollection services)
    {
        services.TryAddSingleton(TimeProvider.System);

        services.AddScoped<IMemberService, MemberService>();
        services.AddScoped<IGroupService, GroupService>();
        services.AddScoped<ITaskService, TaskService>();
        services.AddScoped<INotificationService, NotificationService>();

        return services;
    }

    /// <summary>
    /// SignalR for real-time notifications: enums travel as names (like in the REST API), each connection is
    /// identified by the member id in its token, and saved notifications are pushed through the hub.
    /// </summary>
    public static IServiceCollection AddRealTimeNotifications(this IServiceCollection services)
    {
        services.AddSignalR()
            .AddJsonProtocol(options =>
                options.PayloadSerializerOptions.Converters.Add(new JsonStringEnumConverter(allowIntegerValues: false)));
        services.AddSingleton<IUserIdProvider, MemberUserIdProvider>();
        services.AddScoped<INotificationPublisher, SignalRNotificationPublisher>();

        return services;
    }

    /// <summary>
    /// The daily activity log (<c>YYYYMMDD.log</c>) of members and of the server: the file writer, the middleware
    /// that logs every request and the hosted service that logs the server's start and stop.
    /// </summary>
    public static IServiceCollection AddActivityLog(this IServiceCollection services)
    {
        // The validators of the options are singletons, as the options are.
        services.AddValidatorsFromAssemblyContaining<ActivityLogOptionsValidator>(
            ServiceLifetime.Singleton, includeInternalTypes: false);

        services.AddOptions<ActivityLogOptions>()
            .BindConfiguration(ActivityLogOptions.SectionName)
            .PostConfigure<IHostEnvironment>((options, environment) =>
            {
                // Relative to the content root, not to whatever folder the app was started from.
                if (ActivityLogOptionsValidator.IsValidPath(options.DirectoryPath))
                {
                    options.DirectoryPath = Path.GetFullPath(options.DirectoryPath, environment.ContentRootPath);
                }
            })
            .ValidateFluently()
            .ValidateOnStart();

        services.TryAddSingleton(TimeProvider.System);
        services.AddSingleton<ICustomLogger, DailyFileLogger>();
        services.AddSingleton<ActivityLogMiddleware>();
        services.AddHostedService<ServerLifetimeActivityLogger>();

        return services;
    }
}
