using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;

namespace Efficiency.Domain.Entities;

public sealed class TaskItem : IEntity
{
    public const int MaxTitleLength = 200;
    public const int MaxDescriptionLength = 4000;

    public TaskItem(int id, string title, string? description, TaskPriority priority, DateTimeOffset createdAt)
    {
        Id = id;
        Title = Guard.RequiredText(title, nameof(Title), MaxTitleLength);
        Description = Guard.OptionalText(description, nameof(Description), MaxDescriptionLength);
        Priority = priority;
        CreatedAt = createdAt;
    }

    public int Id { get; }
    public string Title { get; }
    public string Description { get; }
    public TaskPriority Priority { get; }
    public TaskItemStatus Status { get; private set; } = TaskItemStatus.ToDo;
    public Member? Assignee { get; private set; }
    public DateTimeOffset CreatedAt { get; }

    public void AssignTo(Member member)
    {
        if (Status == TaskItemStatus.Done)
        {
            throw new DomainException("A completed task cannot be reassigned.");
        }

        Assignee = member;
    }

    public void ChangeStatus(TaskItemStatus newStatus)
    {
        if (newStatus != TaskItemStatus.ToDo && Assignee is null)
        {
            throw new DomainException("Assign the task to someone before starting it.");
        }

        Status = newStatus;
    }
}
