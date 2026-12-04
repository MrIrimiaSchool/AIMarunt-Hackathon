using Efficiency.Domain.Entities;
using Efficiency.Domain.Repositories;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Logging;

namespace Efficiency.Infrastructure.Persistence.Repositories;

public sealed class GroupRepository(EfficiencyDbContext db, ILogger<GroupRepository> logger)
    : EfRepository<Group>(db, logger), IGroupRepository
{
    public Task<bool> NameExistsAsync(string name, int? exceptId = null, CancellationToken cancellationToken = default) =>
        Db.Groups.AnyAsync(group => group.Name == name && group.Id != exceptId, cancellationToken);
}
