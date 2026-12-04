using Efficiency.Api.Auth;
using Efficiency.Api.Contracts.Members;
using Efficiency.Domain.Contracts;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Controllers;

/// <summary>Reading is open to every member; the service limits it to themselves and their groups.</summary>
[ApiController]
[Authorize]
[Route("api/members")]
public sealed class MembersController(IMemberService memberService) : ControllerBase
{
    /// <summary>The Owner sees every member; others see themselves and the members of their groups.</summary>
    [HttpGet]
    public async Task<ActionResult<IEnumerable<MemberResponse>>> GetAll(CancellationToken cancellationToken) =>
        Ok((await memberService.GetAllAsync(User.GetRequiredMemberId(), cancellationToken)).Select(MemberResponse.From));

    [HttpGet("{id:int}")]
    public async Task<ActionResult<MemberResponse>> GetById(int id, CancellationToken cancellationToken) =>
        MemberResponse.From(await memberService.GetByIdAsync(User.GetRequiredMemberId(), id, cancellationToken));

    /// <summary>
    /// Creates a member without credentials (e.g. an AI agent) in a group. Humans log in via api/auth/register.
    /// The Owner can add to any group; a group's Manager only to their group, with a lower role.
    /// </summary>
    [HttpPost]
    [Authorize(Policy = AuthPolicies.GroupAdministrator)]
    public async Task<ActionResult<MemberResponse>> Create(CreateMemberRequest request, CancellationToken cancellationToken)
    {
        var member = await memberService.CreateAsync(
            User.GetRequiredMemberId(), request.Name, request.Type, request.GroupId, request.Role, cancellationToken);
        return CreatedAtAction(nameof(GetById), new { id = member.Id }, MemberResponse.From(member));
    }

    /// <summary>Changes a member's organization-wide role (Owner only).</summary>
    [HttpPut("{id:int}/access-role")]
    [Authorize(Policy = AuthPolicies.Owner)]
    public async Task<ActionResult<MemberResponse>> SetAccessRole(
        int id, SetRoleRequest request, CancellationToken cancellationToken) =>
        MemberResponse.From(
            await memberService.SetAccessRoleAsync(User.GetRequiredMemberId(), id, request.Role, cancellationToken));
}
