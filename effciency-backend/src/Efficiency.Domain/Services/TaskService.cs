using Efficiency.Domain.Authorization;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;
using Efficiency.Domain.Repositories;
using Microsoft.Extensions.Logging;

namespace Efficiency.Domain.Services;

public sealed class TaskService(
    ITaskRepository tasks,
    IMemberRepository members,
    IGroupRepository groups,
    TimeProvider clock,
    ILogger<TaskService> logger,
    INotificationRepository notifications,
    INotificationPublisher notificationPublisher) : ITaskService
{
    private readonly ILogger<TaskService> _logger = logger;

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
        var group = await groups.GetByIdAsync(groupId, cancellationToken);
        if (group is null)
        {
            _logger.LogWarning("Member {ActorId} tried to create a task in group {GroupId}, which was not found.",
                actorId, groupId);
            throw new NotFoundException("Group", groupId);
        }

        var rank = actor.RankIn(groupId);
        if (rank is null)
        {
            _logger.LogWarning("Member {ActorId} tried to create a task in group {GroupId}, which they do not belong to.",
                actorId, groupId);
            throw new ForbiddenException("You can only create tasks for your own group.");
        }

        if (rank < RoleRules.MinTaskCreatorRole)
        {
            _logger.LogWarning("Member {ActorId}, a {Role} of group {GroupId}, tried to create a task.",
                actorId, rank, groupId);
            throw new ForbiddenException("Members cannot create tasks.");
        }

        var now = clock.GetUtcNow();
        var task = new TaskItem(title, description, priority, group, actor, now);
        if (assigneeId is not null)
        {
            task.DelegateTo(actor, await GetAssigneeAsync(assigneeId.Value, cancellationToken), now);
        }

        await tasks.AddAsync(task, cancellationToken);
        await NotifyAssignedAsync(task, actor, cancellationToken);
        return task;
    }

    public async Task<TaskItem> DelegateAsync(
        int actorId, int taskId, int memberId, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        var task = await GetVisibleAsync(actor, taskId, cancellationToken);

        task.DelegateTo(actor, await GetAssigneeAsync(memberId, cancellationToken), clock.GetUtcNow());
        await tasks.UpdateAsync(task, cancellationToken);
        await NotifyAssignedAsync(task, actor, cancellationToken);
        return task;
    }

    public async Task<TaskItem> ChangeStatusAsync(
        int actorId, int taskId, TaskItemStatus status, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        var task = await GetVisibleAsync(actor, taskId, cancellationToken);
        if (!task.CanChangeStatus(actor))
        {
            _logger.LogWarning(
                "Member {ActorId} tried to change the status of task {TaskId} to {Status} without holding or delegating it.",
                actorId, taskId, status);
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
            await notificationPublisher.PublishAsync(completed, cancellationToken);
        }
    }

    /// <summary>
    /// Tells the member who now holds the task that it was delegated to them. Nothing is sent when the task
    /// is unassigned, when the holder is an AI agent, or when members delegate to themselves.
    /// </summary>
    private async Task NotifyAssignedAsync(TaskItem task, Member assignedBy, CancellationToken cancellationToken)
    {
        if (task.Assignee is not { Type: MemberType.Human } assignee || assignee.Id == assignedBy.Id)
        {
            return;
        }

        var assigned = new List<Notification>
        {
            new(assignee, NotificationType.TaskAssigned, task, assignedBy, clock.GetUtcNow()),
        };
        await notifications.AddRangeAsync(assigned, cancellationToken);
        await notificationPublisher.PublishAsync(assigned, cancellationToken);
    }

    private async Task<TaskItem> GetVisibleAsync(Member actor, int id, CancellationToken cancellationToken)
    {
        var task = await tasks.GetByIdAsync(id, cancellationToken);
        if (task is null)
        {
            _logger.LogWarning("Member {ActorId} asked for task {TaskId}, which was not found.", actor.Id, id);
            throw new NotFoundException("Task", id);
        }

        if (!actor.IsOwner && !actor.BelongsTo(task.Group.Id))
        {
            _logger.LogWarning("Member {ActorId} tried to see task {TaskId} of group {GroupId}, which they do not belong to.",
                actor.Id, id, task.Group.Id);
            throw new ForbiddenException("You can only see the tasks of your own groups.");
        }

        return task;
    }

    private async Task<Member> GetAssigneeAsync(int memberId, CancellationToken cancellationToken)
    {
        var member = await members.GetByIdAsync(memberId, cancellationToken);
        if (member is null)
        {
            _logger.LogWarning("Task assignee {MemberId} was not found.", memberId);
            throw new DomainException($"Member {memberId} does not exist.");
        }

        return member;
    }
}
