using System.Security.Claims;
using Efficiency.Domain.Exceptions;
using Microsoft.IdentityModel.JsonWebTokens;

namespace Efficiency.Api.Auth;

public static class AuthClaims
{
    /// <summary>The member's organization-wide role (Owner, Manager, TeamLead or Member).</summary>
    public const string AccessRole = "access_role";

    public static int? GetMemberId(this ClaimsPrincipal principal) =>
        int.TryParse(principal.FindFirstValue(JwtRegisteredClaimNames.Sub), out var id) ? id : null;

    /// <summary>The id of the member making the request; every endpoint but login and register has one.</summary>
    public static int GetRequiredMemberId(this ClaimsPrincipal principal) =>
        principal.GetMemberId() ?? throw new ForbiddenException("The access token does not name a member.");
}
