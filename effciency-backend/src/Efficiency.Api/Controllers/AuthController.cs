using Efficiency.Api.Auth;
using Efficiency.Api.Contracts.Auth;
using Efficiency.Api.Contracts.Members;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Controllers;

[ApiController]
[Route("api/auth")]
public sealed class AuthController(IMemberService memberService, JwtTokenService tokenService) : ControllerBase
{
    /// <summary>Creates a human member with the Member access role and no group yet, and returns an access token.</summary>
    [AllowAnonymous]
    [HttpPost("register")]
    public async Task<ActionResult<AuthResponse>> Register(RegisterRequest request, CancellationToken cancellationToken)
    {
        var member = await memberService.RegisterAsync(
            request.Name, request.Username, request.Email, request.Password, cancellationToken);

        return CreatedAtAction(
            nameof(MembersController.GetById), "Members", new { id = member.Id },
            AuthResponse.From(tokenService.CreateToken(member), member));
    }

    [AllowAnonymous]
    [HttpPost("login")]
    public async Task<ActionResult<AuthResponse>> Login(LoginRequest request, CancellationToken cancellationToken)
    {
        var member = await memberService.LoginAsync(new Login(request.Username, request.Password), cancellationToken);
        return member is null
            ? Problem(statusCode: StatusCodes.Status401Unauthorized, title: "Invalid username or password.")
            : AuthResponse.From(tokenService.CreateToken(member), member);
    }

    /// <summary>The member the access token belongs to.</summary>
    [HttpGet("me")]
    public async Task<ActionResult<MemberResponse>> Me(CancellationToken cancellationToken)
    {
        var memberId = User.GetMemberId();
        return memberId is null
            ? Unauthorized()
            : MemberResponse.From(await memberService.GetByIdAsync(memberId.Value, memberId.Value, cancellationToken));
    }
}
