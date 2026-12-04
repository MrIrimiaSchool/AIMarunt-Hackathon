namespace Efficiency.Domain.Authorization;

/// <summary>
/// Every permission the application knows about. Roles are sets of these; endpoints require one of them.
/// </summary>
public static class Permissions
{
    public const string MembersRead = "members.read";
    public const string MembersWrite = "members.write";

    public const string RolesRead = "roles.read";
    public const string RolesWrite = "roles.write";
    public const string RolesAssign = "roles.assign";

    public const string TasksRead = "tasks.read";
    public const string TasksWrite = "tasks.write";
    public const string TasksAssign = "tasks.assign";
    public const string TasksChangeStatus = "tasks.status";

    public static IReadOnlyList<string> All { get; } =
    [
        MembersRead, MembersWrite,
        RolesRead, RolesWrite, RolesAssign,
        TasksRead, TasksWrite, TasksAssign, TasksChangeStatus
    ];

    public static bool Exists(string permission) => All.Contains(permission);
}
