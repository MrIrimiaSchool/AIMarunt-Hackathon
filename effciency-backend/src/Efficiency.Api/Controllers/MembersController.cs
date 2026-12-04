using Efficiency.Api.Contracts.Members;
using Efficiency.Domain.Services;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Controllers;

[ApiController]
[Route("api/members")]
public sealed class MembersController(MemberService memberService) : ControllerBase
{
    [HttpGet]
    public ActionResult<IEnumerable<MemberResponse>> GetAll() =>
        Ok(memberService.GetAll().Select(MemberResponse.From));

    [HttpGet("{id:int}")]
    public ActionResult<MemberResponse> GetById(int id) =>
        MemberResponse.From(memberService.GetById(id));

    [HttpPost]
    public ActionResult<MemberResponse> Create(CreateMemberRequest request)
    {
        var member = memberService.Create(request.Name, request.Type);
        return CreatedAtAction(nameof(GetById), new { id = member.Id }, MemberResponse.From(member));
    }
}
