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

        // A small software company: product, two development teams, QA and DevOps.
        var backend = new Group("Dezvoltare Backend", "API-uri, servicii și baze de date.");
        var frontend = new Group("Dezvoltare Frontend", "Aplicația web și interfața cu utilizatorul.");
        var qa = new Group("QA & Testare", "Testare manuală și automată, controlul calității.");
        var devops = new Group("DevOps", "Infrastructură cloud, CI/CD și monitorizare.");
        var product = new Group("Produs", "Roadmap, cerințe și relația cu clienții.");
        foreach (var group in new[] { backend, frontend, qa, devops, product })
        {
            await groups.AddAsync(group);
        }

        var existing = await members.GetAllAsync();

        // Managers
        var andrei = await AddMemberAsync(members, existing, "Andrei Stan", MemberType.Human, AccessRole.Manager,
            (backend, AccessRole.Manager), (frontend, AccessRole.Manager), (devops, AccessRole.Manager));
        var elena = await AddMemberAsync(members, existing, "Elena Dumitrescu", MemberType.Human, AccessRole.Manager,
            (product, AccessRole.Manager), (qa, AccessRole.Manager));

        // Team leads
        var radu = await AddMemberAsync(members, existing, "Radu Marin", MemberType.Human, AccessRole.TeamLead,
            (backend, AccessRole.TeamLead), (devops, AccessRole.TeamLead));
        var ioana = await AddMemberAsync(members, existing, "Ioana Georgescu", MemberType.Human, AccessRole.TeamLead,
            (frontend, AccessRole.TeamLead), (product, AccessRole.TeamLead));
        var alexandru = await AddMemberAsync(members, existing, "Alexandru Neagu", MemberType.Human, AccessRole.TeamLead,
            (qa, AccessRole.TeamLead));

        // Developers and testers
        var cristian = await AddMemberAsync(members, existing, "Cristian Vasile", MemberType.Human, AccessRole.Member,
            (backend, AccessRole.Member));
        var diana = await AddMemberAsync(members, existing, "Diana Lungu", MemberType.Human, AccessRole.Member,
            (backend, AccessRole.Member), (devops, AccessRole.Member));
        var maria = await AddMemberAsync(members, existing, "Maria Constantin", MemberType.Human, AccessRole.Member,
            (frontend, AccessRole.Member));
        var bianca = await AddMemberAsync(members, existing, "Bianca Toma", MemberType.Human, AccessRole.Member,
            (qa, AccessRole.Member));

        // AI agents
        var codeReviewer = await AddMemberAsync(members, existing, "Agent code review", MemberType.Agent, AccessRole.Member,
            (backend, AccessRole.Member), (frontend, AccessRole.Member));
        var testGenerator = await AddMemberAsync(members, existing, "Agent generare teste", MemberType.Agent, AccessRole.Member,
            (qa, AccessRole.Member));
        var monitor = await AddMemberAsync(members, existing, "Agent monitorizare", MemberType.Agent, AccessRole.Member,
            (devops, AccessRole.Member));
        var docWriter = await AddMemberAsync(members, existing, "Agent documentație", MemberType.Agent, AccessRole.Member,
            (product, AccessRole.Member), (backend, AccessRole.Member));

        // Backend
        var auth = new TaskItem("Implementare autentificare OAuth2", "Login cu Google și Microsoft, refresh tokens și revocare sesiuni.",
            TaskPriority.High, backend, owner, now.AddDays(-12));
        auth.DelegateTo(owner, andrei, now.AddDays(-12));
        auth.DelegateTo(andrei, radu, now.AddDays(-11));
        auth.DelegateTo(radu, cristian, now.AddDays(-10));
        auth.ChangeStatus(TaskItemStatus.InProgress);
        await tasks.AddAsync(auth);

        var invoices = new TaskItem("Endpoint export facturi PDF", "GET /api/invoices/{id}/pdf, cu paginare pentru liniile de factură.",
            TaskPriority.Medium, backend, andrei, now.AddDays(-9));
        invoices.DelegateTo(andrei, radu, now.AddDays(-9));
        invoices.DelegateTo(radu, diana, now.AddDays(-8));
        invoices.ChangeStatus(TaskItemStatus.Done);
        await tasks.AddAsync(invoices);

        var slowQueries = new TaskItem("Optimizare interogări lente pe rapoarte", "Indexuri lipsă pe tabelul orders; timpul de răspuns depășește 3s.",
            TaskPriority.High, backend, radu, now.AddDays(-3));
        slowQueries.DelegateTo(radu, diana, now.AddDays(-3));
        await tasks.AddAsync(slowQueries);

        var prReview = new TaskItem("Review PR #482 – refactorizare servicii de plăți", "Verificare tratare erori și acoperire cu teste.",
            TaskPriority.Medium, backend, radu, now.AddDays(-1));
        prReview.DelegateTo(radu, codeReviewer, now.AddDays(-1));
        prReview.ChangeStatus(TaskItemStatus.InProgress);
        await tasks.AddAsync(prReview);

        // Frontend
        var dashboard = new TaskItem("Redesign dashboard client", "Noile machete din Figma, cu suport pentru dark mode.",
            TaskPriority.High, frontend, owner, now.AddDays(-14));
        dashboard.DelegateTo(owner, andrei, now.AddDays(-14));
        dashboard.DelegateTo(andrei, ioana, now.AddDays(-13));
        dashboard.DelegateTo(ioana, maria, now.AddDays(-12));
        dashboard.ChangeStatus(TaskItemStatus.InProgress);
        await tasks.AddAsync(dashboard);

        var accessibility = new TaskItem("Audit accesibilitate WCAG 2.1", "Contrast, navigare din tastatură și etichete ARIA pe formulare.",
            TaskPriority.Low, frontend, ioana, now.AddDays(-5));
        accessibility.DelegateTo(ioana, codeReviewer, now.AddDays(-5));
        accessibility.ChangeStatus(TaskItemStatus.Done);
        await tasks.AddAsync(accessibility);

        await tasks.AddAsync(new TaskItem("Migrare la React 19", "Evaluare impact și plan de migrare pe module.",
            TaskPriority.Medium, frontend, andrei, now.AddDays(-2)));

        // QA
        var regression = new TaskItem("Testare regresie release 3.4", "Suita completă de regresie înainte de lansarea de vineri.",
            TaskPriority.High, qa, elena, now.AddDays(-4));
        regression.DelegateTo(elena, alexandru, now.AddDays(-4));
        regression.DelegateTo(alexandru, bianca, now.AddDays(-3));
        regression.ChangeStatus(TaskItemStatus.InProgress);
        await tasks.AddAsync(regression);

        var e2e = new TaskItem("Generare teste E2E pentru checkout", "Scenarii Playwright pentru coș, plată cu cardul și cupoane.",
            TaskPriority.Medium, qa, alexandru, now.AddDays(-2));
        e2e.DelegateTo(alexandru, testGenerator, now.AddDays(-2));
        await tasks.AddAsync(e2e);

        // DevOps
        var pipeline = new TaskItem("Pipeline CI/CD pentru staging", "Build, teste și deploy automat la fiecare merge în main.",
            TaskPriority.High, devops, owner, now.AddDays(-20));
        pipeline.DelegateTo(owner, andrei, now.AddDays(-20));
        pipeline.DelegateTo(andrei, radu, now.AddDays(-19));
        pipeline.DelegateTo(radu, diana, now.AddDays(-18));
        pipeline.ChangeStatus(TaskItemStatus.Done);
        await tasks.AddAsync(pipeline);

        var alerts = new TaskItem("Alerte pentru erori 5xx în producție", "Prag de alertare și notificări pe canalul #incidents.",
            TaskPriority.Medium, devops, radu, now.AddDays(-6));
        alerts.DelegateTo(radu, monitor, now.AddDays(-6));
        alerts.ChangeStatus(TaskItemStatus.InProgress);
        await tasks.AddAsync(alerts);

        await tasks.AddAsync(new TaskItem("Reînnoire certificate SSL", "Certificatele pentru api.* și app.* expiră luna viitoare.",
            TaskPriority.Low, devops, andrei, now.AddDays(-1)));

        // Product
        var roadmap = new TaskItem("Roadmap Q1 2027", "Prioritizarea funcționalităților cerute de clienți.",
            TaskPriority.High, product, owner, now.AddDays(-7));
        roadmap.DelegateTo(owner, elena, now.AddDays(-7));
        roadmap.ChangeStatus(TaskItemStatus.InProgress);
        await tasks.AddAsync(roadmap);

        var releaseNotes = new TaskItem("Release notes versiunea 3.4", "Rezumat al noutăților și al bug-urilor rezolvate, pentru clienți.",
            TaskPriority.Medium, product, elena, now.AddDays(-2));
        releaseNotes.DelegateTo(elena, ioana, now.AddDays(-2));
        releaseNotes.DelegateTo(ioana, docWriter, now.AddDays(-1));
        await tasks.AddAsync(releaseNotes);

        await tasks.AddAsync(new TaskItem("Interviuri cu utilizatorii", "5 sesiuni de feedback despre noul flux de onboarding.",
            TaskPriority.Low, product, elena, now));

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
