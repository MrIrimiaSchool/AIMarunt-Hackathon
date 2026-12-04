using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Domain.Repositories;

public interface ITaskRepository : IRepository<TaskItem>
{
    Task<IReadOnlyList<TaskItem>> FindAsync(
        TaskItemStatus? status, int? assigneeId, CancellationToken cancellationToken = default);
}
