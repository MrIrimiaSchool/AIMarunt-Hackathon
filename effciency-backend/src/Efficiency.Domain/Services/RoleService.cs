using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Exceptions;
using Efficiency.Domain.Repositories;

namespace Efficiency.Domain.Services;

public sealed class RoleService(IRoleRepository roles) : IRoleService
{
    public Task<IReadOnlyList<Role>> GetAllAsync(CancellationToken cancellationToken = default) =>
        roles.GetAllAsync(cancellationToken);

    public async Task<Role> GetByIdAsync(int id, CancellationToken cancellationToken = default) =>
        await roles.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Role", id);

    public async Task<Role> CreateAsync(
        string name, string? description, IReadOnlyCollection<string> permissions,
        CancellationToken cancellationToken = default)
    {
        var role = new Role(name, description, permissions);
        if ((await roles.GetByNamesAsync([role.Name], cancellationToken)).Count > 0)
        {
            throw new ConflictException($"Role '{role.Name}' already exists.");
        }

        await roles.AddAsync(role, cancellationToken);
        return role;
    }

    public async Task<Role> UpdateAsync(
        int id, string? description, IReadOnlyCollection<string> permissions,
        CancellationToken cancellationToken = default)
    {
        var role = await GetByIdAsync(id, cancellationToken);
        if (role.IsSystemRole)
        {
            throw new DomainException($"'{role.Name}' is a system role and cannot be changed.");
        }

        role.Update(description, permissions);
        await roles.UpdateAsync(role, cancellationToken);
        return role;
    }
}
