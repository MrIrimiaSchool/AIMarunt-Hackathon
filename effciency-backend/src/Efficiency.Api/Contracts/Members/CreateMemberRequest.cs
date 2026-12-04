using Efficiency.Domain.Enums;

namespace Efficiency.Api.Contracts.Members;

/// <summary>A member without credentials, created directly in a group with the given group role.</summary>
public sealed record CreateMemberRequest(string Name, MemberType Type, int GroupId, AccessRole Role = AccessRole.Member);
