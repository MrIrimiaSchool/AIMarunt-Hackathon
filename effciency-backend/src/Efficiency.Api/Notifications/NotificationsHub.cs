using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.SignalR;

namespace Efficiency.Api.Notifications;

/// <summary>
/// Real-time channel at <c>/hubs/notifications</c>. The app connects with its JWT (Authorization header) and
/// receives <see cref="NotificationsHub.NotificationReceived"/> messages; it never calls the hub. SignalR knows
/// each connection's member from the token (<see cref="MemberUserIdProvider"/>), so a message sent to a member
/// reaches only that member's connections.
/// </summary>
[Authorize]
public sealed class NotificationsHub : Hub
{
    public const string Path = "/hubs/notifications";

    /// <summary>Client method name; its argument is a <see cref="Contracts.Notifications.NotificationResponse"/>.</summary>
    public const string NotificationReceived = nameof(NotificationReceived);
}
