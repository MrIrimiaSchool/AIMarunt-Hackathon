using Efficiency.Domain.Entities;

namespace Efficiency.Domain.Contracts;

/// <summary>
/// Delivers notifications that were just saved to their recipients right away (the API does it with SignalR).
/// Delivery is best effort: a recipient who is offline still finds the notification in their list later.
/// </summary>
public interface INotificationPublisher
{
    Task PublishAsync(IReadOnlyCollection<Notification> notifications, CancellationToken cancellationToken = default);
}
