using Efficiency.Api.Contracts.Notifications;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Microsoft.AspNetCore.SignalR;

namespace Efficiency.Api.Notifications;

/// <summary>Pushes each saved notification to its recipient's open connections.</summary>
public sealed class SignalRNotificationPublisher(
    IHubContext<NotificationsHub> hub,
    ILogger<SignalRNotificationPublisher> logger) : INotificationPublisher
{
    public async Task PublishAsync(
        IReadOnlyCollection<Notification> notifications, CancellationToken cancellationToken = default)
    {
        foreach (var notification in notifications)
        {
            try
            {
                await hub.Clients
                    .User(notification.Recipient.Id.ToString())
                    .SendAsync(NotificationsHub.NotificationReceived, NotificationResponse.From(notification),
                        cancellationToken);
            }
            catch (Exception exception) when (exception is not OperationCanceledException)
            {
                // The notification is already saved; the member will see it when the app next loads the list.
                logger.LogWarning(exception, "Could not push notification {NotificationId} to member {MemberId}.",
                    notification.Id, notification.Recipient.Id);
            }
        }
    }
}
