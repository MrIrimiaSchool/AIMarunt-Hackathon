using Efficiency.Api.Auth;
using Efficiency.Api.Contracts.Members;
using Efficiency.Domain.Entities;

namespace Efficiency.Api.Contracts.Auth;

public sealed record AuthResponse(
    string AccessToken,
    string TokenType,
    DateTimeOffset ExpiresAt,
    MemberResponse Member,
    IReadOnlyList<string> Permissions)
{
    public static AuthResponse From(AccessToken token, Member member) => new(
        token.Token,
        "Bearer",
        token.ExpiresAt,
        MemberResponse.From(member),
        member.GetPermissions());
}
