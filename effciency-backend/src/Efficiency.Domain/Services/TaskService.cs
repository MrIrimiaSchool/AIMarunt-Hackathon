using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;
using Efficiency.Domain.Repositories;

namespace Efficiency.Domain.Services;

public sealed class TaskService(IRepository<TaskItem> tasks, IRepository<Member> members, TimeProvider clock)
{
    public IReadOnlyList<TaskItem> GetAll(TaskItemStatus? status, int? assigneeId) =>
        tasks.GetAll()
            .Where(task => status is null || task.Status == status)
            .Where(task => assigneeId is null || task.Assignee?.Id == assigneeId)
            .ToList();

    public TaskItem GetById(int id) =>
        tasks.GetById(id) ?? throw new NotFoundException("Task", id);

    public TaskItem Create(string title, string? description, TaskPriority priority)
    {
        var task = new TaskItem(tasks.NextId(), title, description, priority, clock.GetUtcNow());
        tasks.Add(task);
        return task;
    }

    public TaskItem Assign(int taskId, int memberId)
    {
        var task = GetById(taskId);
        var member = members.GetById(memberId)
            ?? throw new DomainException($"Member {memberId} does not exist.");

        task.AssignTo(member);
        tasks.Update(task);
        return task;
    }

    public TaskItem ChangeStatus(int taskId, TaskItemStatus status)
    {
        var task = GetById(taskId);

        task.ChangeStatus(status);
        tasks.Update(task);
        return task;
    }
}
