using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Domain.Contracts;

public interface ITaskService
{
    Task<IReadOnlyList<TaskItem>> GetAllAsync(
        TaskItemStatus? status, int? assigneeId, CancellationToken cancellationToken = default);

    Task<TaskItem> GetByIdAsync(int id, CancellationToken cancellationToken = default);

    Task<TaskItem> CreateAsync(
        string title, string? description, TaskPriority priority, CancellationToken cancellationToken = default);

    Task<TaskItem> AssignAsync(int taskId, int memberId, CancellationToken cancellationToken = default);

    Task<TaskItem> ChangeStatusAsync(int taskId, TaskItemStatus status, CancellationToken cancellationToken = default);
}
