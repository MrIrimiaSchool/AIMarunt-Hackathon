using Efficiency.Api.Auth;
using Efficiency.Api.Contracts.Groups;
using Efficiency.Api.Contracts.Members;
using Efficiency.Domain.Contracts;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Controllers;

/// <summary>Reading is open to every member; the service limits it to their own groups.</summary>
[ApiController]
[Authorize]
[Route("api/groups")]
public sealed class GroupsController(IGroupService groupService) : ControllerBase
{
    /// <summary>The Owner sees every group; others see the groups they belong to.</summary>
    [HttpGet]
    public async Task<ActionResult<IEnumerable<GroupResponse>>> GetAll(CancellationToken cancellationToken) =>
        Ok((await groupService.GetAllAsync(User.GetRequiredMemberId(), cancellationToken)).Select(GroupResponse.From));

    [HttpGet("{id:int}")]
    public async Task<ActionResult<GroupResponse>> GetById(int id, CancellationToken cancellationToken) =>
        GroupResponse.From(await groupService.GetByIdAsync(User.GetRequiredMemberId(), id, cancellationToken));

    [HttpGet("{id:int}/members")]
    public async Task<ActionResult<IEnumerable<MemberResponse>>> GetMembers(int id, CancellationToken cancellationToken) =>
        Ok((await groupService.GetMembersAsync(User.GetRequiredMemberId(), id, cancellationToken))
            .Select(MemberResponse.From));

    /// <summary>Owner only.</summary>
    [HttpPost]
    [Authorize(Policy = AuthPolicies.Owner)]
    public async Task<ActionResult<GroupResponse>> Create(GroupRequest request, CancellationToken cancellationToken)
    {
        var group = await groupService.CreateAsync(
            User.GetRequiredMemberId(), request.Name, request.Description, cancellationToken);
        return CreatedAtAction(nameof(GetById), new { id = group.Id }, GroupResponse.From(group));
    }

    /// <summary>Owner only.</summary>
    [HttpPut("{id:int}")]
    [Authorize(Policy = AuthPolicies.Owner)]
    public async Task<ActionResult<GroupResponse>> Update(
        int id, GroupRequest request, CancellationToken cancellationToken) =>
        GroupResponse.From(await groupService.UpdateAsync(
            User.GetRequiredMemberId(), id, request.Name, request.Description, cancellationToken));

    /// <summary>
    /// Adds the member to the group with a group role (Manager, TeamLead or Member) or changes it.
    /// The Owner manages every group; a group's Manager only members and roles below their own.
    /// </summary>
    [HttpPut("{id:int}/members/{memberId:int}")]
    [Authorize(Policy = AuthPolicies.GroupAdministrator)]
    public async Task<ActionResult<MemberResponse>> SetMemberRole(
        int id, int memberId, SetRoleRequest request, CancellationToken cancellationToken) =>
        MemberResponse.From(await groupService.SetMemberRoleAsync(
            User.GetRequiredMemberId(), id, memberId, request.Role, cancellationToken));

    /// <summary>The Owner, or the group's Manager for members below their own role.</summary>
    [HttpDelete("{id:int}/members/{memberId:int}")]
    [Authorize(Policy = AuthPolicies.GroupAdministrator)]
    public async Task<IActionResult> RemoveMember(int id, int memberId, CancellationToken cancellationToken)
    {
        await groupService.RemoveMemberAsync(User.GetRequiredMemberId(), id, memberId, cancellationToken);
        return NoContent();
    }
}
