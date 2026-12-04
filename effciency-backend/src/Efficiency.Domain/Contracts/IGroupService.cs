using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Domain.Contracts;

public interface IGroupService
{
    /// <summary>The Owner sees every group; others see the groups they belong to.</summary>
    Task<IReadOnlyList<Group>> GetAllAsync(int actorId, CancellationToken cancellationToken = default);

    Task<Group> GetByIdAsync(int actorId, int id, CancellationToken cancellationToken = default);

    Task<IReadOnlyList<Member>> GetMembersAsync(int actorId, int groupId, CancellationToken cancellationToken = default);

    /// <summary>Only the Owner creates groups.</summary>
    Task<Group> CreateAsync(
        int actorId, string name, string? description, CancellationToken cancellationToken = default);

    /// <summary>Only the Owner renames groups.</summary>
    Task<Group> UpdateAsync(
        int actorId, int id, string name, string? description, CancellationToken cancellationToken = default);

    /// <summary>
    /// Adds a member to the group with a group role (Manager, TeamLead or Member), or changes their role there.
    /// The Owner manages every group; a group's Manager manages only members and roles below their own.
    /// </summary>
    Task<Member> SetMemberRoleAsync(
        int actorId, int groupId, int memberId, AccessRole role, CancellationToken cancellationToken = default);

    /// <summary>Removes a member from the group. A member's last group cannot be taken away.</summary>
    Task RemoveMemberAsync(int actorId, int groupId, int memberId, CancellationToken cancellationToken = default);
}
