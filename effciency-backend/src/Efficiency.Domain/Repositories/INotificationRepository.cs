using Efficiency.Domain.Entities;

namespace Efficiency.Domain.Repositories;

public interface INotificationRepository : IRepository<Notification>
{
    /// <summary>The member's most recent notifications, newest first.</summary>
    Task<IReadOnlyList<Notification>> GetForRecipientAsync(
        int recipientId, bool unreadOnly, int limit, CancellationToken cancellationToken = default);

    Task<int> CountUnreadAsync(int recipientId, CancellationToken cancellationToken = default);

    Task AddRangeAsync(IReadOnlyCollection<Notification> notifications, CancellationToken cancellationToken = default);

    /// <summary>Marks every unread notification of the member as read; returns how many changed.</summary>
    Task<int> MarkAllAsReadAsync(int recipientId, DateTimeOffset readAt, CancellationToken cancellationToken = default);
}
