namespace Efficiency.Api.Contracts.Roles;

public sealed record UpdateRoleRequest(string? Description, IReadOnlyList<string> Permissions);
