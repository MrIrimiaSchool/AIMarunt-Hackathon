using Efficiency.Domain.Entities;
using Efficiency.Domain.Repositories;
using Microsoft.EntityFrameworkCore;

namespace Efficiency.Infrastructure.Persistence.Repositories;

public sealed class GroupRepository(EfficiencyDbContext db) : EfRepository<Group>(db), IGroupRepository
{
    public Task<bool> NameExistsAsync(string name, int? exceptId = null, CancellationToken cancellationToken = default) =>
        Db.Groups.AnyAsync(group => group.Name == name && group.Id != exceptId, cancellationToken);
}
