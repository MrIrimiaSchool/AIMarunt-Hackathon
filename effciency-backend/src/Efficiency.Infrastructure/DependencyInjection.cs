using Efficiency.Domain.Entities;
using Efficiency.Domain.Repositories;
using Efficiency.Infrastructure.Persistence;
using Microsoft.Extensions.DependencyInjection;

namespace Efficiency.Infrastructure;

public static class DependencyInjection
{
    public static IServiceCollection AddInfrastructure(this IServiceCollection services)
    {
        services.AddSingleton<IRepository<Member>, InMemoryRepository<Member>>();
        services.AddSingleton<IRepository<TaskItem>, InMemoryRepository<TaskItem>>();
        return services;
    }
}
