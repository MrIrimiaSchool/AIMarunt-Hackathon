using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Api.Contracts.Members;

public sealed record GroupRoleResponse(int GroupId, string GroupName, AccessRole Role);

// Never expose PasswordHash / PasswordSalt to clients.
public sealed record MemberResponse(
    int Id,
    string Name,
    MemberType Type,
    string? Username,
    string? Email,
    AccessRole AccessRole,
    IReadOnlyList<GroupRoleResponse> Groups)
{
    public static MemberResponse From(Member member) => new(
        member.Id,
        member.Name,
        member.Type,
        member.Username,
        member.Email,
        member.AccessRole,
        member.Memberships
            .OrderBy(membership => membership.GroupId)
            .Select(membership => new GroupRoleResponse(membership.GroupId, membership.Group.Name, membership.Role))
            .ToList());
}

/// <summary>A member as shown inside another resource (e.g. a task).</summary>
public sealed record MemberSummary(int Id, string Name, MemberType Type)
{
    public static MemberSummary From(Member member) => new(member.Id, member.Name, member.Type);
}
