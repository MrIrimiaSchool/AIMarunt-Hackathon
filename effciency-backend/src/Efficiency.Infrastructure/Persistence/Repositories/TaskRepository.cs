using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Repositories;
using Microsoft.EntityFrameworkCore;

namespace Efficiency.Infrastructure.Persistence.Repositories;

public sealed class TaskRepository(EfficiencyDbContext db) : EfRepository<TaskItem>(db), ITaskRepository
{
    protected override IQueryable<TaskItem> Query =>
        Db.Tasks.Include(task => task.Assignee).ThenInclude(member => member!.Roles);

    public async Task<IReadOnlyList<TaskItem>> FindAsync(
        TaskItemStatus? status, int? assigneeId, CancellationToken cancellationToken = default)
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

        return await query.OrderBy(task => task.Id).ToListAsync(cancellationToken);
    }
}
