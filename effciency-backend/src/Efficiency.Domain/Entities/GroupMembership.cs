using Efficiency.Domain.Enums;

namespace Efficiency.Domain.Entities;

/// <summary>A member's place in a group, with the role they hold there.</summary>
public sealed class GroupMembership
{
    // Required by EF Core to materialize entities from the database.
    private GroupMembership()
    {
    }

    internal GroupMembership(Group group, AccessRole role)
    {
        Group = group;
        GroupId = group.Id;
        Role = role;
    }

    public int GroupId { get; private set; }
    public Group Group { get; private set; } = null!;
    public AccessRole Role { get; internal set; }
}
