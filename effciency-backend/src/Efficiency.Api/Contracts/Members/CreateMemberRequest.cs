using Efficiency.Domain.Enums;

namespace Efficiency.Api.Contracts.Members;

public sealed record CreateMemberRequest(string Name, MemberType Type);
