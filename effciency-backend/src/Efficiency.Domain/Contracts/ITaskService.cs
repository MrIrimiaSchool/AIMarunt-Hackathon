using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Domain.Contracts;

public interface ITaskService
{
    /// <summary>The Owner sees every task; others see the tasks of their groups.</summary>
    Task<IReadOnlyList<TaskItem>> GetAllAsync(
        int actorId, TaskItemStatus? status, int? assigneeId, int? groupId,
        CancellationToken cancellationToken = default);

    Task<TaskItem> GetByIdAsync(int actorId, int id, CancellationToken cancellationToken = default);

    /// <summary>
    /// Creates a task in a group. The Owner can create in every group; a Manager or TeamLead only in their own
    /// group; Members cannot create tasks. Giving <paramref name="assigneeId"/> delegates it right away.
    /// </summary>
    Task<TaskItem> CreateAsync(
        int actorId, string title, string? description, TaskPriority priority, int groupId, int? assigneeId,
        CancellationToken cancellationToken = default);

    /// <summary>
    /// Hands the task from its holder (the actor) to a lower role in its group, at most 3 times per task.
    /// </summary>
    Task<TaskItem> DelegateAsync(int actorId, int taskId, int memberId, CancellationToken cancellationToken = default);

    Task<TaskItem> ChangeStatusAsync(
        int actorId, int taskId, TaskItemStatus status, CancellationToken cancellationToken = default);
}
