using Efficiency.Domain.Authorization;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;
using Efficiency.Domain.Repositories;

namespace Efficiency.Domain.Services;

public sealed class TaskService(
    ITaskRepository tasks,
    IMemberRepository members,
    IGroupRepository groups,
    INotificationRepository notifications,
    TimeProvider clock) : ITaskService
{
    public async Task<IReadOnlyList<TaskItem>> GetAllAsync(
        int actorId, TaskItemStatus? status, int? assigneeId, int? groupId,
        CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);

        IReadOnlyCollection<int>? groupIds = actor.IsOwner ? null : actor.GroupIds;
        if (groupId is not null)
        {
            groupIds = groupIds is null || groupIds.Contains(groupId.Value) ? [groupId.Value] : [];
        }

        var found = await tasks.FindAsync(status, assigneeId, groupIds, cancellationToken);
        return found.Where(task => task.IsVisibleTo(actor)).ToList();
    }

    public async Task<TaskItem> GetByIdAsync(int actorId, int id, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        return await GetVisibleAsync(actor, id, cancellationToken);
    }

    public async Task<TaskItem> CreateAsync(
        int actorId, string title, string? description, TaskPriority priority, int groupId, int? assigneeId,
        CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        var group = await groups.GetByIdAsync(groupId, cancellationToken) ?? throw new NotFoundException("Group", groupId);

        var rank = actor.RankIn(groupId)
            ?? throw new ForbiddenException("You can only create tasks for your own group.");
        if (rank < RoleRules.MinTaskCreatorRole)
        {
            throw new ForbiddenException("Members cannot create tasks.");
        }

        var now = clock.GetUtcNow();
        var task = new TaskItem(title, description, priority, group, actor, now);
        if (assigneeId is not null)
        {
            task.DelegateTo(actor, await GetAssigneeAsync(assigneeId.Value, cancellationToken), now);
        }

        await tasks.AddAsync(task, cancellationToken);
        return task;
    }

    public async Task<TaskItem> DelegateAsync(
        int actorId, int taskId, int memberId, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        var task = await GetVisibleAsync(actor, taskId, cancellationToken);

        task.DelegateTo(actor, await GetAssigneeAsync(memberId, cancellationToken), clock.GetUtcNow());
        await tasks.UpdateAsync(task, cancellationToken);
        return task;
    }

    public async Task<TaskItem> ChangeStatusAsync(
        int actorId, int taskId, TaskItemStatus status, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        var task = await GetVisibleAsync(actor, taskId, cancellationToken);
        if (!task.CanChangeStatus(actor))
        {
            throw new ForbiddenException("Only the task's holder, the members who delegated it and the Owner can change its status.");
        }

        var wasDone = task.Status == TaskItemStatus.Done;
        task.ChangeStatus(status);
        await tasks.UpdateAsync(task, cancellationToken);

        if (!wasDone && task.Status == TaskItemStatus.Done)
        {
            await NotifyCompletedAsync(task, actor, cancellationToken);
        }

        return task;
    }

    /// <summary>
    /// Tells everyone who took part in the task that it is done, except the member who completed it.
    /// AI agents are skipped: they cannot log in to read notifications.
    /// </summary>
    private async Task NotifyCompletedAsync(TaskItem task, Member completedBy, CancellationToken cancellationToken)
    {
        var now = clock.GetUtcNow();
        var completed = task.GetParticipants()
            .Where(member => member.Id != completedBy.Id && member.Type == MemberType.Human)
            .Select(member => new Notification(member, NotificationType.TaskCompleted, task, completedBy, now))
            .ToList();

        if (completed.Count > 0)
        {
            await notifications.AddRangeAsync(completed, cancellationToken);
        }
    }

    private async Task<TaskItem> GetVisibleAsync(Member actor, int id, CancellationToken cancellationToken)
    {
        var task = await tasks.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Task", id);
        return task.IsVisibleTo(actor)
            ? task
            : throw new ForbiddenException("You can only see tasks held by your role or a lower one in your groups.");
    }

    private async Task<Member> GetAssigneeAsync(int memberId, CancellationToken cancellationToken) =>
        await members.GetByIdAsync(memberId, cancellationToken)
        ?? throw new DomainException($"Member {memberId} does not exist.");
}
