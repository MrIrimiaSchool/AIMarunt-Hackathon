namespace Efficiency.Domain.Enums;

/// <summary>
/// The fixed role hierarchy, ordered by privilege: a higher value outranks every lower one.
/// A member has one organization-wide access role and, in every group they belong to, a group role
/// (Manager, TeamLead or Member) that is never above their access role.
/// </summary>
public enum AccessRole
{
    Member = 0,
    TeamLead = 1,
    Manager = 2,
    Owner = 3
}
