using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Repositories;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Logging;

namespace Efficiency.Infrastructure.Persistence.Repositories;

public sealed class TaskRepository(EfficiencyDbContext db, ILogger<TaskRepository> logger)
    : EfRepository<TaskItem>(db, logger), ITaskRepository
{
    protected override IQueryable<TaskItem> Query =>
        Db.Tasks
            .Include(task => task.Group)
            .Include(task => task.CreatedBy).ThenInclude(member => member.Memberships)
            .Include(task => task.Assignee).ThenInclude(member => member!.Memberships)
            .Include(task => task.Delegations).ThenInclude(delegation => delegation.From)
            .Include(task => task.Delegations).ThenInclude(delegation => delegation.To)
            .AsSplitQuery();

    public async Task<IReadOnlyList<TaskItem>> FindAsync(
        TaskItemStatus? status, int? assigneeId, IReadOnlyCollection<int>? groupIds,
        CancellationToken cancellationToken = default)
    {
        var query = Query;
        if (status is not null)
        {
            query = query.Where(task => task.Status == status);
        }

        if (assigneeId is not null)
        {
            query = query.Where(task => task.Assignee != null && task.Assignee.Id == assigneeId);
        }

        if (groupIds is not null)
        {
            var ids = groupIds.ToArray();
            query = query.Where(task => ids.Contains(task.Group.Id));
        }

        return await query.OrderBy(task => task.Id).ToListAsync(cancellationToken);
    }
}
