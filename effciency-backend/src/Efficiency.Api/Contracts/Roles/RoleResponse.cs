using Efficiency.Domain.Entities;

namespace Efficiency.Api.Contracts.Roles;

public sealed record RoleResponse(
    int Id,
    string Name,
    string Description,
    bool IsSystemRole,
    IReadOnlyList<string> Permissions)
{
    public static RoleResponse From(Role role) =>
        new(role.Id, role.Name, role.Description, role.IsSystemRole, role.Permissions.Order().ToList());
}
