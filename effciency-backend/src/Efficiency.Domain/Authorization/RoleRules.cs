using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;

namespace Efficiency.Domain.Authorization;

/// <summary>The rules of the role hierarchy (Owner &gt; Manager &gt; TeamLead &gt; Member).</summary>
public static class RoleRules
{
    /// <summary>The highest role a member can hold inside a group; the Owner is above all groups.</summary>
    public const AccessRole MaxGroupRole = AccessRole.Manager;

    /// <summary>The lowest role that can create tasks in a group.</summary>
    public const AccessRole MinTaskCreatorRole = AccessRole.TeamLead;

    /// <summary>The lowest role that can delegate a task it holds.</summary>
    public const AccessRole MinTaskDelegatorRole = AccessRole.TeamLead;

    /// <summary>The lowest role that can manage a group's members.</summary>
    public const AccessRole MinGroupAdministratorRole = AccessRole.Manager;

    /// <summary>How many times a task can be handed down, counting the first assignment.</summary>
    public const int MaxDelegations = 3;

    public static bool IsGroupRole(AccessRole role) => Enum.IsDefined(role) && role <= MaxGroupRole;

    /// <summary>
    /// Checks that <paramref name="actor"/> may give <paramref name="newRole"/> in the group to a member whose
    /// group role is now <paramref name="currentRole"/> (<c>null</c> when they are not in it yet). The Owner manages
    /// every group; a group's Manager manages only members, and roles, below their own.
    /// </summary>
    public static void EnsureCanManageGroupMember(
        Member actor, int groupId, AccessRole? currentRole, AccessRole? newRole)
    {
        if (actor.IsOwner)
        {
            return;
        }

        var actorRank = actor.RankIn(groupId)
            ?? throw new ForbiddenException("You can only manage the members of your own group.");
        if (actorRank < MinGroupAdministratorRole)
        {
            throw new ForbiddenException("Only the Owner or the group's Manager can manage its members.");
        }

        if (currentRole >= actorRank || newRole >= actorRank)
        {
            throw new ForbiddenException("You can only manage members, and give roles, below your own role.");
        }
    }
}
