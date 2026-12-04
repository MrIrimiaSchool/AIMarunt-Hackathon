using Efficiency.Api.Auth;
using Efficiency.Api.Contracts.Auth;
using Efficiency.Api.Contracts.Members;
using Efficiency.Api.Logging;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Controllers;

[ApiController]
[Route("api/auth")]
public sealed class AuthController(
    IMemberService memberService,
    JwtTokenService tokenService,
    ILogger<AuthController> logger) : ControllerBase
{
    private readonly ILogger<AuthController> _logger = logger;

    /// <summary>Creates a human member with the Member access role and no group yet, and returns an access token.</summary>
    [AllowAnonymous]
    [HttpPost("register")]
    public async Task<ActionResult<AuthResponse>> Register(RegisterRequest request, CancellationToken cancellationToken)
    {
        // The request is anonymous: name the member for the activity log, also when registration fails.
        HttpContext.SetActivityMember(request.Username, role: null);
        var member = await memberService.RegisterAsync(
            request.Name, request.Username, request.Email, request.Password, cancellationToken);
        HttpContext.SetActivityMember(member.Username, member.AccessRole.ToString());

        return CreatedAtAction(
            nameof(MembersController.GetById),
            "Members",
            new { id = member.Id },
            AuthResponse.From(tokenService.CreateToken(member), member));
    }

    [AllowAnonymous]
    [HttpPost("login")]
    public async Task<ActionResult<AuthResponse>> Login(LoginRequest request, CancellationToken cancellationToken)
    {
        // The request is anonymous: name the member for the activity log; a failed login keeps the username tried.
        HttpContext.SetActivityMember(request.Username, role: null);
        var member = await memberService.LoginAsync(new Login(request.Username, request.Password), cancellationToken);
        if (member is null)
        {
            return Problem(statusCode: StatusCodes.Status401Unauthorized, title: "Invalid username or password.");
        }

        HttpContext.SetActivityMember(member.Username, member.AccessRole.ToString());
        return AuthResponse.From(tokenService.CreateToken(member), member);
    }

    /// <summary>The member the access token belongs to.</summary>
    [HttpGet("me")]
    [Authorize]
    public async Task<ActionResult<MemberResponse>> Me(CancellationToken cancellationToken)
    {
        var memberId = User.GetMemberId();
        if (memberId is null)
        {
            _logger.LogWarning("The access token of a request to {Path} does not name a member.", Request.Path);
            return Unauthorized();
        }

        return MemberResponse.From(await memberService.GetByIdAsync(memberId.Value, memberId.Value, cancellationToken));
    }
}
