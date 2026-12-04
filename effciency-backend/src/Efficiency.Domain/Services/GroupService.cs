using Efficiency.Domain.Authorization;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;
using Efficiency.Domain.Repositories;

namespace Efficiency.Domain.Services;

public sealed class GroupService(IGroupRepository groups, IMemberRepository members) : IGroupService
{
    public async Task<IReadOnlyList<Group>> GetAllAsync(int actorId, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        return actor.IsOwner
            ? await groups.GetAllAsync(cancellationToken)
            : actor.Memberships.Select(membership => membership.Group).OrderBy(group => group.Id).ToList();
    }

    public async Task<Group> GetByIdAsync(int actorId, int id, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        var group = await GetRequiredAsync(id, cancellationToken);
        EnsureCanSee(actor, group);
        return group;
    }

    public async Task<IReadOnlyList<Member>> GetMembersAsync(
        int actorId, int groupId, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        EnsureCanSee(actor, await GetRequiredAsync(groupId, cancellationToken));
        return (await members.GetInGroupsAsync([groupId], cancellationToken)).Where(actor.CanSee).ToList();
    }

    public async Task<Group> CreateAsync(
        int actorId, string name, string? description, CancellationToken cancellationToken = default)
    {
        await EnsureOwnerAsync(actorId, cancellationToken);

        var group = new Group(name, description);
        if (await groups.NameExistsAsync(group.Name, cancellationToken: cancellationToken))
        {
            throw new ConflictException($"Group '{group.Name}' already exists.");
        }

        await groups.AddAsync(group, cancellationToken);
        return group;
    }

    public async Task<Group> UpdateAsync(
        int actorId, int id, string name, string? description, CancellationToken cancellationToken = default)
    {
        await EnsureOwnerAsync(actorId, cancellationToken);

        var group = await GetRequiredAsync(id, cancellationToken);
        group.Update(name, description);
        if (await groups.NameExistsAsync(group.Name, exceptId: id, cancellationToken))
        {
            throw new ConflictException($"Group '{group.Name}' already exists.");
        }

        await groups.UpdateAsync(group, cancellationToken);
        return group;
    }

    public async Task<Member> SetMemberRoleAsync(
        int actorId, int groupId, int memberId, AccessRole role, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        var group = await GetRequiredAsync(groupId, cancellationToken);
        var member = await members.GetRequiredAsync(memberId, cancellationToken);

        RoleRules.EnsureCanManageGroupMember(actor, groupId, member.GetGroupRole(groupId), role);

        member.SetGroupRole(group, role);
        await members.UpdateAsync(member, cancellationToken);
        return member;
    }

    public async Task RemoveMemberAsync(
        int actorId, int groupId, int memberId, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        await GetRequiredAsync(groupId, cancellationToken);
        var member = await members.GetRequiredAsync(memberId, cancellationToken);

        RoleRules.EnsureCanManageGroupMember(actor, groupId, member.GetGroupRole(groupId), newRole: null);

        if (!member.IsOwner && member.BelongsTo(groupId) && member.Memberships.Count == 1)
        {
            throw new DomainException(
                $"Every member must be part of a group: add {member.Name} to another group before removing them from this one.");
        }

        member.LeaveGroup(groupId);
        await members.UpdateAsync(member, cancellationToken);
    }

    private async Task<Group> GetRequiredAsync(int id, CancellationToken cancellationToken) =>
        await groups.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Group", id);

    private async Task EnsureOwnerAsync(int actorId, CancellationToken cancellationToken)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        if (!actor.IsOwner)
        {
            throw new ForbiddenException("Only the Owner can create or change groups.");
        }
    }

    private static void EnsureCanSee(Member actor, Group group)
    {
        if (!actor.IsOwner && !actor.BelongsTo(group.Id))
        {
            throw new ForbiddenException("You can only see your own groups.");
        }
    }
}
