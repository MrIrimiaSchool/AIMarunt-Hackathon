using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;

namespace Efficiency.Domain.Entities;

public sealed class TaskItem : IEntity
{
    public const int MaxTitleLength = 200;
    public const int MaxDescriptionLength = 4000;

    // Required by EF Core to materialize entities from the database.
    private TaskItem()
    {
    }

    public TaskItem(string title, string? description, TaskPriority priority, DateTimeOffset createdAt)
    {
        Title = Guard.RequiredText(title, nameof(Title), MaxTitleLength);
        Description = Guard.OptionalText(description, nameof(Description), MaxDescriptionLength);
        Priority = priority;
        CreatedAt = createdAt;
    }

    public int Id { get; private set; }
    public string Title { get; private set; } = string.Empty;
    public string Description { get; private set; } = string.Empty;
    public TaskPriority Priority { get; private set; }
    public TaskItemStatus Status { get; private set; } = TaskItemStatus.ToDo;
    public Member? Assignee { get; private set; }
    public DateTimeOffset CreatedAt { get; private set; }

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
