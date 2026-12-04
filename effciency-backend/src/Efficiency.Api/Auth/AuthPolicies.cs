namespace Efficiency.Api.Auth;

/// <summary>
/// The endpoint-level authorization policies. Each one asks for a minimum access role (the token's
/// <c>access_role</c> claim): a role or any role above it in the hierarchy Owner &gt; Manager &gt; TeamLead &gt; Member.
/// This is the first gate only. A member's group roles are never above their access role, so a member refused here
/// would also be refused by the domain services. The services then check the member's current roles in the
/// task's or member's group, from the database.
/// </summary>
public static class AuthPolicies
{
    /// <summary>The Owner only: creating and changing groups, changing access roles.</summary>
    public const string Owner = nameof(Owner);

    /// <summary>Manager or above: managing a group's members and creating members.</summary>
    public const string GroupAdministrator = nameof(GroupAdministrator);

    /// <summary>TeamLead or above: creating tasks.</summary>
    public const string TaskCreator = nameof(TaskCreator);

    /// <summary>TeamLead or above: delegating tasks; Members cannot.</summary>
    public const string TaskDelegator = nameof(TaskDelegator);
}
