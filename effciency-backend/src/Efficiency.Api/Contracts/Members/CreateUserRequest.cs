using Efficiency.Domain.Enums;

namespace Efficiency.Api.Contracts.Members;

/// <summary>
/// A human member that can log in, created by the Owner. Everyone but another Owner starts in
/// <c>GroupId</c>, with a group role equal to their access role (at most Manager).
/// </summary>
public sealed record CreateUserRequest(
    string Name,
    string Username,
    string Email,
    string Password,
    AccessRole Role = AccessRole.Member,
    int? GroupId = null);
