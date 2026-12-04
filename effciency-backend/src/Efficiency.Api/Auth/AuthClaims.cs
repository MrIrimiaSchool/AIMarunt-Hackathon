using System.Security.Claims;
using Microsoft.IdentityModel.JsonWebTokens;

namespace Efficiency.Api.Auth;

public static class AuthClaims
{
    public const string Role = "role";
    public const string Permission = "permission";

    public static int? GetMemberId(this ClaimsPrincipal principal) =>
        int.TryParse(principal.FindFirstValue(JwtRegisteredClaimNames.Sub), out var id) ? id : null;
}
