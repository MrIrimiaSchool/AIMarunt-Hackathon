using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Api.Contracts.Members;

// Never expose PasswordHash / PasswordSalt to clients.
public sealed record MemberResponse(
    int Id,
    string Name,
    MemberType Type,
    string? Username,
    string? Email,
    IReadOnlyList<string> Roles)
{
    public static MemberResponse From(Member member) => new(
        member.Id,
        member.Name,
        member.Type,
        member.Username,
        member.Email,
        member.Roles.Select(role => role.Name).Order().ToList());
}
