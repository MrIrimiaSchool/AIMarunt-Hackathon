using Efficiency.Domain.Entities;
using Efficiency.Domain.Repositories;
using Microsoft.EntityFrameworkCore;

namespace Efficiency.Infrastructure.Persistence.Repositories;

public sealed class RoleRepository(EfficiencyDbContext db) : EfRepository<Role>(db), IRoleRepository
{
    public async Task<IReadOnlyList<Role>> GetByNamesAsync(
        IEnumerable<string> names, CancellationToken cancellationToken = default)
    {
        var wanted = names.Distinct().ToArray();
        return await Db.Roles.Where(role => wanted.Contains(role.Name)).ToListAsync(cancellationToken);
    }
}
