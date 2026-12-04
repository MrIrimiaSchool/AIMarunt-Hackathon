using Efficiency.Domain.Enums;

namespace Efficiency.Domain.Entities;

/// <summary>
/// Tells a member that something happened to a task they took part in, for example that it was completed.
/// </summary>
/// <remarks>
/// The notification points to the task instead of copying its title, so the title stays only in the tasks
/// table, where it is stored encrypted.
/// </remarks>
public sealed class Notification : IEntity
{
    // Required by EF Core to materialize entities from the database.
    private Notification()
    {
    }

    public Notification(
        Member recipient, NotificationType type, TaskItem task, Member actor, DateTimeOffset createdAt)
    {
        Recipient = recipient;
        Type = type;
        Task = task;
        Actor = actor;
        CreatedAt = createdAt;
    }

    public int Id { get; private set; }
    public Member Recipient { get; private set; } = null!;
    public NotificationType Type { get; private set; }
    public TaskItem Task { get; private set; } = null!;

    /// <summary>Who caused the notification, for example the member who completed the task.</summary>
    public Member Actor { get; private set; } = null!;

    public DateTimeOffset CreatedAt { get; private set; }
    public DateTimeOffset? ReadAt { get; private set; }

    public bool IsRead => ReadAt is not null;

    public void MarkAsRead(DateTimeOffset readAt) => ReadAt ??= readAt;
}
