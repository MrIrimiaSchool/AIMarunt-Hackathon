using Efficiency.Domain.Entities;

namespace Efficiency.Domain.Contracts;

public interface IRoleService
{
    Task<IReadOnlyList<Role>> GetAllAsync(CancellationToken cancellationToken = default);

    Task<Role> GetByIdAsync(int id, CancellationToken cancellationToken = default);

    Task<Role> CreateAsync(
        string name, string? description, IReadOnlyCollection<string> permissions,
        CancellationToken cancellationToken = default);

    /// <summary>Updates a custom role. System roles are read-only.</summary>
    Task<Role> UpdateAsync(
        int id, string? description, IReadOnlyCollection<string> permissions,
        CancellationToken cancellationToken = default);
}
