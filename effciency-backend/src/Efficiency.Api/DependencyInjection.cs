using Efficiency.Api.Configuration;
using Efficiency.Api.Logging;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Logging;
using Efficiency.Domain.Services;
using FluentValidation;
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
