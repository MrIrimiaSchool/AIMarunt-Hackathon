using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Exceptions;
using Efficiency.Domain.Repositories;

namespace Efficiency.Domain.Services;

public sealed class NotificationService(INotificationRepository notifications, TimeProvider clock) : INotificationService
{
    /// <summary>How many notifications a list returns at most; older ones stay in the database.</summary>
    public const int MaxListed = 50;

    public Task<IReadOnlyList<Notification>> GetMineAsync(
        int actorId, bool unreadOnly, CancellationToken cancellationToken = default) =>
        notifications.GetForRecipientAsync(actorId, unreadOnly, MaxListed, cancellationToken);

    public Task<int> CountUnreadAsync(int actorId, CancellationToken cancellationToken = default) =>
        notifications.CountUnreadAsync(actorId, cancellationToken);

    public async Task<Notification> MarkAsReadAsync(
        int actorId, int notificationId, CancellationToken cancellationToken = default)
    {
        var notification = await notifications.GetByIdAsync(notificationId, cancellationToken);

        // Someone else's notification answers "not found", so ids cannot be probed to learn whether they exist.
        if (notification is null || notification.Recipient.Id != actorId)
        {
            throw new NotFoundException("Notification", notificationId);
        }

        notification.MarkAsRead(clock.GetUtcNow());
        await notifications.UpdateAsync(notification, cancellationToken);
        return notification;
    }

    public Task MarkAllAsReadAsync(int actorId, CancellationToken cancellationToken = default) =>
        notifications.MarkAllAsReadAsync(actorId, clock.GetUtcNow(), cancellationToken);
}
