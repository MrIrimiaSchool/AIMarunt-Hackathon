using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Logging;
using Efficiency.Domain.Repositories;
using Efficiency.Infrastructure.Security;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Storage;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Logging;

namespace Efficiency.Infrastructure.Persistence;

public static class SeedData
{
    /// <summary>
    /// Applies pending migrations, creates the bootstrap Owner from the "SeedOwner" configuration section when
    /// there is no Owner yet and, when there are no groups, adds demo groups, members and tasks.
    /// </summary>
    public static async Task ApplyAsync(IServiceProvider services, IConfiguration configuration)
    {
        await using var scope = services.CreateAsyncScope();
        var provider = scope.ServiceProvider;
        var logger = provider.GetRequiredService<ILoggerFactory>().CreateLogger(typeof(SeedData));
        var activityLog = provider.GetRequiredService<ICustomLogger>();

        try
        {
            var database = provider.GetRequiredService<EfficiencyDbContext>();
            var pending = (await database.Database.GetPendingMigrationsAsync()).ToList();
            await database.Database.MigrateAsync();
            if (pending.Count > 0)
            {
                activityLog.Log(ActivityLogEntry.Server(
                    "DatabaseMigrated", $"Applied {pending.Count} migration(s): {string.Join(", ", pending)}."));
            }

            var encryptExistingTasks = pending.Any(migration => migration.EndsWith("_EncryptTaskText", StringComparison.Ordinal));

            if (encryptExistingTasks)
            {
                await EncryptExistingTasksAsync(database, provider.GetRequiredService<AesGcmFieldEncryptor>());
            }

            var owner = await SeedOwnerAsync(provider, configuration.GetSection("SeedOwner"), logger, activityLog);
            if (owner is not null)
            {
                await SeedDemoDataAsync(provider, owner, activityLog);
            }
        }
        catch (Exception exception)
        {
            logger.LogError(exception, "Applying the database migrations or seeding the data failed.");
            activityLog.Log(ActivityLogEntry.Server(
                "SeedFailed",
                $"Applying the database migrations or seeding the data failed: {exception.GetType().Name}: {exception.Message}",
                alert: true));
            throw;
        }

        await SeedUsersAsync(provider, configuration.GetSection("SeedUsers"));
    }

    /// <summary>
    /// Makes sure every account in the "SeedUsers" configuration section can log in and sees its team: a missing
    /// account is created with its password, and an account without any group is added to its configured groups
    /// (by name) with its role, capped at Manager. Accounts that already belong to a group are left as they are.
    /// </summary>
    private static async Task SeedUsersAsync(IServiceProvider provider, IConfigurationSection section)
    {
        var members = provider.GetRequiredService<IMemberRepository>();
        var allGroups = await provider.GetRequiredService<IGroupRepository>().GetAllAsync();

        foreach (var entry in section.GetChildren())
        {
            var username = entry["Username"];
            if (string.IsNullOrWhiteSpace(username) || !Enum.TryParse<AccessRole>(entry["Role"], out var role))
            {
                continue;
            }

            var member = await members.GetByUsernameAsync(Member.NormalizeUsername(username));
            if (member is null)
            {
                var email = entry["Email"];
                var password = entry["Password"];
                if (string.IsNullOrWhiteSpace(email) || string.IsNullOrEmpty(password))
                {
                    continue;
                }

                member = await provider.GetRequiredService<IMemberService>()
                    .RegisterAsync(entry["Name"] ?? username, username, email, password);
            }
            else if (member.Memberships.Count > 0)
            {
                continue;
            }

            member.SetAccessRole(role);
            var groupRole = role > AccessRole.Manager ? AccessRole.Manager : role;
            var groupNames = entry.GetSection("Groups").GetChildren().Select(group => group.Value).ToList();
            foreach (var group in allGroups.Where(group => groupNames.Contains(group.Name)))
            {
                member.SetGroupRole(group, groupRole);
            }

            await members.UpdateAsync(member);
        }
    }

    /// <summary>
    /// Runs once, right after the EncryptTaskText migration: tasks saved before encryption existed are plain
    /// text, so they are encrypted in place. Later, a plain-text value in these columns can only come from a
    /// change made outside the application, and reading it fails the integrity check on purpose.
    /// </summary>
    private static async Task EncryptExistingTasksAsync(EfficiencyDbContext db, AesGcmFieldEncryptor encryptor)
    {
        await using var transaction = await db.Database.BeginTransactionAsync();

        var rows = new List<(int Id, string Title, string Description)>();
        await using (var select = db.Database.GetDbConnection().CreateCommand())
        {
            select.CommandText = "SELECT id, title, description FROM tasks";
            select.Transaction = transaction.GetDbTransaction();
            await using var reader = await select.ExecuteReaderAsync();
            while (await reader.ReadAsync())
            {
                rows.Add((reader.GetInt32(0), reader.GetString(1), reader.GetString(2)));
            }
        }

        foreach (var (id, title, description) in rows)
        {
            var encryptedTitle = encryptor.Encrypt(title, "tasks.title");
            var encryptedDescription = encryptor.Encrypt(description, "tasks.description");
            await db.Database.ExecuteSqlAsync(
                $"UPDATE tasks SET title = {encryptedTitle}, description = {encryptedDescription} WHERE id = {id}");
        }

        await transaction.CommitAsync();
    }

    private static async Task<Member?> SeedOwnerAsync(
        IServiceProvider provider, IConfigurationSection section, ILogger logger, ICustomLogger activityLog)
    {
        var members = provider.GetRequiredService<IMemberRepository>();
        var existing = (await members.GetAllAsync()).FirstOrDefault(member => member.IsOwner);
        if (existing is not null)
        {
            return existing;
        }

        var username = section["Username"];
        var email = section["Email"];
        var password = section["Password"];
        if (string.IsNullOrWhiteSpace(username) || string.IsNullOrWhiteSpace(email) || string.IsNullOrEmpty(password))
        {
            logger.LogWarning(
                "There is no Owner and the {Section} configuration section lacks a Username, Email or Password: " +
                "no Owner and no demo data were seeded.", section.Path);
            activityLog.Log(ActivityLogEntry.Server(
                "SeedOwnerSkipped",
                $"There is no Owner and the {section.Path} configuration section lacks a Username, Email or Password.",
                alert: true));
            return null;
        }

        var owner = await members.GetByUsernameAsync(Member.NormalizeUsername(username))
            ?? await provider.GetRequiredService<IMemberService>()
                .RegisterAsync(section["Name"] ?? "Owner", username, email, password);
        owner.SetAccessRole(AccessRole.Owner);
        await members.UpdateAsync(owner);
        activityLog.Log(new ActivityLogEntry(
            LogSource.Server, owner.Username, owner.AccessRole.ToString(), "SeedOwner",
            $"Member {owner.Id} was made the Owner from the {section.Path} configuration section."));
        return owner;
    }

    private static async Task SeedDemoDataAsync(IServiceProvider provider, Member owner, ICustomLogger activityLog)
    {
        var groups = provider.GetRequiredService<IGroupRepository>();
        if ((await groups.GetAllAsync()).Count > 0)
        {
            return;
        }

        var members = provider.GetRequiredService<IMemberRepository>();
        var tasks = provider.GetRequiredService<ITaskRepository>();
        var now = DateTimeOffset.UtcNow;

        var sales = new Group("Vânzări", "Echipa de vânzări.");
        var legal = new Group("Juridic", "Contracte și conformitate.");
        await groups.AddAsync(sales);
        await groups.AddAsync(legal);

        var existing = await members.GetAllAsync();
        var ana = await AddMemberAsync(members, existing, "Ana Popescu", MemberType.Human, AccessRole.Manager,
            (sales, AccessRole.Manager), (legal, AccessRole.TeamLead));
        var mihai = await AddMemberAsync(members, existing, "Mihai Ionescu", MemberType.Human, AccessRole.TeamLead,
            (sales, AccessRole.TeamLead));
        var analyst = await AddMemberAsync(members, existing, "Analist documente", MemberType.Agent, AccessRole.Member,
            (sales, AccessRole.Member));
        var writer = await AddMemberAsync(members, existing, "Redactor rapoarte", MemberType.Agent, AccessRole.Member,
            (legal, AccessRole.Member));

        // Owner → Manager → TeamLead → Member: the full chain of 3 delegations.
        var report = new TaskItem("Raport lunar de vânzări", "Sumar pe regiuni pentru noiembrie.", TaskPriority.High, sales, owner, now);
        report.DelegateTo(owner, ana, now);
        report.DelegateTo(ana, mihai, now);
        report.DelegateTo(mihai, analyst, now);
        report.ChangeStatus(TaskItemStatus.InProgress);
        await tasks.AddAsync(report);

        var review = new TaskItem("Verificare contract furnizor", "Clauzele de confidențialitate.", TaskPriority.Medium, legal, owner, now);
        review.DelegateTo(owner, ana, now);
        review.DelegateTo(ana, writer, now);
        await tasks.AddAsync(review);

        await tasks.AddAsync(new TaskItem("Pregătire prezentare client", null, TaskPriority.Low, sales, ana, now));

        activityLog.Log(ActivityLogEntry.Server("SeedDemoData", "Added the demo groups, members and tasks."));
    }

    private static async Task<Member> AddMemberAsync(
        IMemberRepository members, IReadOnlyList<Member> existing, string name, MemberType type,
        AccessRole accessRole, params (Group Group, AccessRole Role)[] memberships)
    {
        // Databases seeded before groups existed already have these demo members.
        var member = existing.FirstOrDefault(member => member.Name == name && member.Type == type)
            ?? new Member(name, type);

        member.SetAccessRole(accessRole);
        foreach (var (group, role) in memberships)
        {
            member.SetGroupRole(group, role);
        }

        if (member.Id == 0)
        {
            await members.AddAsync(member);
        }
        else
        {
            await members.UpdateAsync(member);
        }

        return member;
    }
}
