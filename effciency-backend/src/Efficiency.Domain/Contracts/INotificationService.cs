using Efficiency.Domain.Entities;

namespace Efficiency.Domain.Contracts;

/// <summary>A member's own notifications. Nobody can read or change another member's notifications.</summary>
public interface INotificationService
{
    Task<IReadOnlyList<Notification>> GetMineAsync(
        int actorId, bool unreadOnly, CancellationToken cancellationToken = default);

    Task<int> CountUnreadAsync(int actorId, CancellationToken cancellationToken = default);

    Task<Notification> MarkAsReadAsync(int actorId, int notificationId, CancellationToken cancellationToken = default);

    Task MarkAllAsReadAsync(int actorId, CancellationToken cancellationToken = default);
}
