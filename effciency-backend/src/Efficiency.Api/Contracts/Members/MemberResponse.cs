using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Api.Contracts.Members;

public sealed record MemberResponse(int Id, string Name, MemberType Type)
{
    public static MemberResponse From(Member member) => new(member.Id, member.Name, member.Type);
}
