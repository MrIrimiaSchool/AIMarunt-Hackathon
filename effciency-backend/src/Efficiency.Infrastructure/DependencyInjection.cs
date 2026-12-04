using Efficiency.Domain.Contracts;
using Efficiency.Domain.Repositories;
using Efficiency.Infrastructure.Persistence;
using Efficiency.Infrastructure.Persistence.Repositories;
using Efficiency.Infrastructure.Security;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;

namespace Efficiency.Infrastructure;

public static class DependencyInjection
{
    public const string ConnectionStringName = "Efficiency";

    public static IServiceCollection AddInfrastructure(this IServiceCollection services, IConfiguration configuration)
    {
        var connectionString = configuration.GetConnectionString(ConnectionStringName)
            ?? throw new InvalidOperationException($"Connection string '{ConnectionStringName}' is not configured.");

        // Fails at startup if the key is missing or malformed, rather than at the first save.
        services.AddSingleton(AesGcmFieldEncryptor.FromBase64Key(configuration[AesGcmFieldEncryptor.ConfigurationKey]));

        services.AddDbContext<EfficiencyDbContext>(options => options.UseNpgsql(connectionString));

        services.AddScoped<IMemberRepository, MemberRepository>();
        services.AddScoped<IGroupRepository, GroupRepository>();
        services.AddScoped<ITaskRepository, TaskRepository>();
        services.AddScoped<INotificationRepository, NotificationRepository>();

        services.AddSingleton<IPasswordHasher, Pbkdf2PasswordHasher>();

        return services;
    }
}
