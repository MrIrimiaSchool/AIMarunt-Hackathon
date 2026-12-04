using Efficiency.Domain.Entities;
using Efficiency.Domain.Repositories;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Logging;

namespace Efficiency.Infrastructure.Persistence.Repositories;

public sealed class NotificationRepository(EfficiencyDbContext db, ILogger<NotificationRepository> logger)
    : EfRepository<Notification>(db, logger), INotificationRepository
{
    protected override IQueryable<Notification> Query =>
        Db.Notifications
            .Include(notification => notification.Recipient)
            .Include(notification => notification.Actor)
            .Include(notification => notification.Task).ThenInclude(task => task.Group);

    public async Task<IReadOnlyList<Notification>> GetForRecipientAsync(
        int recipientId, bool unreadOnly, int limit, CancellationToken cancellationToken = default)
    {
        var query = Query.Where(notification => notification.Recipient.Id == recipientId);
        if (unreadOnly)
        {
            query = query.Where(notification => notification.ReadAt == null);
        }

        return await query
            .OrderByDescending(notification => notification.CreatedAt)
            .ThenByDescending(notification => notification.Id)
            .Take(limit)
            .ToListAsync(cancellationToken);
    }

    public Task<int> CountUnreadAsync(int recipientId, CancellationToken cancellationToken = default) =>
        Db.Notifications.CountAsync(
            notification => notification.Recipient.Id == recipientId && notification.ReadAt == null,
            cancellationToken);

    public async Task AddRangeAsync(
        IReadOnlyCollection<Notification> notifications, CancellationToken cancellationToken = default)
    {
        Db.Notifications.AddRange(notifications);
        await Db.SaveChangesAsync(cancellationToken);
    }

    public Task<int> MarkAllAsReadAsync(
        int recipientId, DateTimeOffset readAt, CancellationToken cancellationToken = default) =>
        Db.Notifications
            .Where(notification => notification.Recipient.Id == recipientId && notification.ReadAt == null)
            .ExecuteUpdateAsync(setters => setters.SetProperty(notification => notification.ReadAt, readAt),
                cancellationToken);
}
