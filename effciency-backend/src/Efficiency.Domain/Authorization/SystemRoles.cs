namespace Efficiency.Domain.Authorization;

public sealed record RoleDefinition(string Name, string Description, IReadOnlyList<string> Permissions);

/// <summary>
/// Built-in roles. They are created/updated on startup and cannot be edited through the API.
/// </summary>
public static class SystemRoles
{
    public const string Admin = "Admin";
    public const string Manager = "Manager";
    public const string Contributor = "Contributor";

    /// <summary>Role given to every member that registers.</summary>
    public const string Default = Contributor;

    public static IReadOnlyList<RoleDefinition> All { get; } =
    [
        new(Admin, "Full access, including role management.", Permissions.All),
        new(Manager, "Manages members and tasks.",
        [
            Permissions.MembersRead, Permissions.MembersWrite,
            Permissions.RolesRead,
            Permissions.TasksRead, Permissions.TasksWrite, Permissions.TasksAssign, Permissions.TasksChangeStatus
        ]),
        new(Contributor, "Sees members and tasks and updates task status.",
        [
            Permissions.MembersRead,
            Permissions.TasksRead, Permissions.TasksChangeStatus
        ])
    ];

    public static bool IsSystemRole(string roleName) => All.Any(role => role.Name == roleName);
}
