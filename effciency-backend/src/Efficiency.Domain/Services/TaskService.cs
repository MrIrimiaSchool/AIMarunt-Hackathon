using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;
using Efficiency.Domain.Repositories;

namespace Efficiency.Domain.Services;

public sealed class TaskService(ITaskRepository tasks, IMemberRepository members, TimeProvider clock) : ITaskService
{
    public Task<IReadOnlyList<TaskItem>> GetAllAsync(
        TaskItemStatus? status, int? assigneeId, CancellationToken cancellationToken = default) =>
        tasks.FindAsync(status, assigneeId, cancellationToken);

    public async Task<TaskItem> GetByIdAsync(int id, CancellationToken cancellationToken = default) =>
        await tasks.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Task", id);

    public async Task<TaskItem> CreateAsync(
        string title, string? description, TaskPriority priority, CancellationToken cancellationToken = default)
    {
        var task = new TaskItem(title, description, priority, clock.GetUtcNow());
        await tasks.AddAsync(task, cancellationToken);
        return task;
    }

    public async Task<TaskItem> AssignAsync(int taskId, int memberId, CancellationToken cancellationToken = default)
    {
        var task = await GetByIdAsync(taskId, cancellationToken);
        var member = await members.GetByIdAsync(memberId, cancellationToken)
            ?? throw new DomainException($"Member {memberId} does not exist.");

        task.AssignTo(member);
        await tasks.UpdateAsync(task, cancellationToken);
        return task;
    }

    public async Task<TaskItem> ChangeStatusAsync(
        int taskId, TaskItemStatus status, CancellationToken cancellationToken = default)
    {
        var task = await GetByIdAsync(taskId, cancellationToken);

        task.ChangeStatus(status);
        await tasks.UpdateAsync(task, cancellationToken);
        return task;
    }
}
