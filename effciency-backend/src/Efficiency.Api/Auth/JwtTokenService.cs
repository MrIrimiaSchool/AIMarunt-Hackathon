using System.Security.Claims;
using Efficiency.Domain.Entities;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;

namespace Efficiency.Api.Auth;

public sealed record AccessToken(string Token, DateTimeOffset ExpiresAt);

/// <summary>
/// Issues signed JWTs whose claims carry the member's id, roles and permissions (RBAC).
/// </summary>
public sealed class JwtTokenService(IOptions<JwtOptions> options, TimeProvider clock)
{
    public AccessToken CreateToken(Member member)
    {
        var jwt = options.Value;
        var now = clock.GetUtcNow();
        var expiresAt = now.AddMinutes(jwt.ExpiryMinutes);

        var claims = new List<Claim>
        {
            new(JwtRegisteredClaimNames.Sub, member.Id.ToString()),
            new(JwtRegisteredClaimNames.UniqueName, member.Username ?? member.Name),
            new(JwtRegisteredClaimNames.Jti, Guid.NewGuid().ToString())
        };
        claims.AddRange(member.Roles.Select(role => new Claim(AuthClaims.Role, role.Name)));
        claims.AddRange(member.GetPermissions().Select(permission => new Claim(AuthClaims.Permission, permission)));

        var descriptor = new SecurityTokenDescriptor
        {
            Subject = new ClaimsIdentity(claims),
            Issuer = jwt.Issuer,
            Audience = jwt.Audience,
            IssuedAt = now.UtcDateTime,
            NotBefore = now.UtcDateTime,
            Expires = expiresAt.UtcDateTime,
            SigningCredentials = new SigningCredentials(
                new SymmetricSecurityKey(jwt.GetSigningKeyBytes()), SecurityAlgorithms.HmacSha256)
        };

        return new AccessToken(new JsonWebTokenHandler().CreateToken(descriptor), expiresAt);
    }
}
