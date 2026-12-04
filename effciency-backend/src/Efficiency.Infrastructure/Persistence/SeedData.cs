using Efficiency.Domain.Authorization;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Repositories;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;

namespace Efficiency.Infrastructure.Persistence;

public static class SeedData
{
    /// <summary>
    /// Applies pending migrations, keeps the system roles in sync with the code, creates the bootstrap
    /// Admin from the "SeedAdmin" configuration section and, on an empty database, adds demo members and tasks.
    /// </summary>
    public static async Task ApplyAsync(IServiceProvider services, IConfiguration configuration)
    {
        await using var scope = services.CreateAsyncScope();
        var provider = scope.ServiceProvider;

        await provider.GetRequiredService<EfficiencyDbContext>().Database.MigrateAsync();

        await SyncSystemRolesAsync(provider.GetRequiredService<IRoleRepository>());
        await SeedAdminAsync(provider, configuration.GetSection("SeedAdmin"));
        await SeedDemoDataAsync(provider);
    }

    private static async Task SyncSystemRolesAsync(IRoleRepository roles)
    {
        var existing = await roles.GetByNamesAsync(SystemRoles.All.Select(definition => definition.Name));

        foreach (var definition in SystemRoles.All)
        {
            var role = existing.FirstOrDefault(role => role.Name == definition.Name);
            if (role is null)
            {
                await roles.AddAsync(new Role(definition.Name, definition.Description, definition.Permissions));
            }
            else
            {
                role.Update(definition.Description, definition.Permissions);
                await roles.UpdateAsync(role);
            }
        }
    }

    private static async Task SeedAdminAsync(IServiceProvider provider, IConfigurationSection section)
    {
        var username = section["Username"];
        var email = section["Email"];
        var password = section["Password"];
        if (string.IsNullOrWhiteSpace(username) || string.IsNullOrWhiteSpace(email) || string.IsNullOrEmpty(password))
        {
            return;
        }

        var members = provider.GetRequiredService<IMemberRepository>();
        if (await members.GetByUsernameAsync(Member.NormalizeUsername(username)) is not null)
        {
            return;
        }

        var memberService = provider.GetRequiredService<IMemberService>();
        var admin = await memberService.RegisterAsync(section["Name"] ?? "Administrator", username, email, password);
        await memberService.AssignRolesAsync(admin.Id, [SystemRoles.Admin]);
    }

    private static async Task SeedDemoDataAsync(IServiceProvider provider)
    {
        var tasks = provider.GetRequiredService<ITaskRepository>();
        if ((await tasks.GetAllAsync()).Count > 0)
        {
            return;
        }

        var members = provider.GetRequiredService<IMemberRepository>();
        var now = DateTimeOffset.UtcNow;

        var ana = await AddMemberAsync(members, "Ana Popescu", MemberType.Human);
        await AddMemberAsync(members, "Mihai Ionescu", MemberType.Human);
        var analyst = await AddMemberAsync(members, "Analist documente", MemberType.Agent);
        await AddMemberAsync(members, "Redactor rapoarte", MemberType.Agent);

        var report = new TaskItem("Raport lunar de vânzări", "Sumar pe regiuni pentru noiembrie.", TaskPriority.High, now);
        report.AssignTo(analyst);
        report.ChangeStatus(TaskItemStatus.InProgress);
        await tasks.AddAsync(report);

        var review = new TaskItem("Verificare contract furnizor", "Clauzele de confidențialitate.", TaskPriority.Medium, now);
        review.AssignTo(ana);
        await tasks.AddAsync(review);

        await tasks.AddAsync(new TaskItem("Pregătire prezentare client", null, TaskPriority.Low, now));
    }

    private static async Task<Member> AddMemberAsync(IMemberRepository members, string name, MemberType type)
    {
        var member = new Member(name, type);
        await members.AddAsync(member);
        return member;
    }
}
