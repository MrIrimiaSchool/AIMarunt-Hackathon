using Efficiency.Api.Contracts.Members;
using Efficiency.Domain.Authorization;
using Efficiency.Domain.Contracts;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Controllers;

[ApiController]
[Route("api/members")]
public sealed class MembersController(IMemberService memberService) : ControllerBase
{
    [HttpGet]
    [Authorize(Policy = Permissions.MembersRead)]
    public async Task<ActionResult<IEnumerable<MemberResponse>>> GetAll(CancellationToken cancellationToken) =>
        Ok((await memberService.GetAllAsync(cancellationToken)).Select(MemberResponse.From));

    [HttpGet("{id:int}")]
    [Authorize(Policy = Permissions.MembersRead)]
    public async Task<ActionResult<MemberResponse>> GetById(int id, CancellationToken cancellationToken) =>
        MemberResponse.From(await memberService.GetByIdAsync(id, cancellationToken));

    /// <summary>Creates a member without credentials (e.g. an AI agent). Humans log in via api/auth/register.</summary>
    [HttpPost]
    [Authorize(Policy = Permissions.MembersWrite)]
    public async Task<ActionResult<MemberResponse>> Create(CreateMemberRequest request, CancellationToken cancellationToken)
    {
        var member = await memberService.CreateAsync(request.Name, request.Type, cancellationToken);
        return CreatedAtAction(nameof(GetById), new { id = member.Id }, MemberResponse.From(member));
    }

    [HttpPut("{id:int}/roles")]
    [Authorize(Policy = Permissions.RolesAssign)]
    public async Task<ActionResult<MemberResponse>> AssignRoles(
        int id, AssignRolesRequest request, CancellationToken cancellationToken) =>
        MemberResponse.From(await memberService.AssignRolesAsync(id, request.Roles, cancellationToken));

}
