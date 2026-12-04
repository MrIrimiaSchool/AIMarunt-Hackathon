namespace Efficiency.Api.Contracts.Members;

/// <summary>The complete set of roles the member should have; replaces the current roles.</summary>
public sealed record AssignRolesRequest(IReadOnlyList<string> Roles);
