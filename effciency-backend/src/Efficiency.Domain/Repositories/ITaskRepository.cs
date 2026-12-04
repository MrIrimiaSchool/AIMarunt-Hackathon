using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Domain.Repositories;

public interface ITaskRepository : IRepository<TaskItem>
{
    /// <param name="groupIds">Only tasks of these groups; <c>null</c> for every group.</param>
    Task<IReadOnlyList<TaskItem>> FindAsync(
        TaskItemStatus? status, int? assigneeId, IReadOnlyCollection<int>? groupIds,
        CancellationToken cancellationToken = default);
}
