using Efficiency.Domain.Entities;

namespace Efficiency.Domain.Repositories;

public interface IRoleRepository : IRepository<Role>
{
    Task<IReadOnlyList<Role>> GetByNamesAsync(IEnumerable<string> names, CancellationToken cancellationToken = default);
}
