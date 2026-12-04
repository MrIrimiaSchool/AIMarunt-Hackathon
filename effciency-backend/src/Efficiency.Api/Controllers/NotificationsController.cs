using Efficiency.Api.Auth;
using Efficiency.Api.Contracts.Notifications;
using Efficiency.Domain.Contracts;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Controllers;

/// <summary>
/// The logged-in member's notifications. New ones are pushed in real time through
/// <see cref="Notifications.NotificationsHub"/>; these endpoints give the list, the unread count and mark them read.
/// </summary>
[ApiController]
[Route("api/notifications")]
public sealed class NotificationsController(INotificationService notificationService) : ControllerBase
{
    /// <summary>The member's 50 most recent notifications, newest first.</summary>
    [HttpGet]
    public async Task<ActionResult<IEnumerable<NotificationResponse>>> GetMine(
        [FromQuery] bool unreadOnly, CancellationToken cancellationToken) =>
        Ok((await notificationService.GetMineAsync(User.GetRequiredMemberId(), unreadOnly, cancellationToken))
            .Select(NotificationResponse.From));

    [HttpGet("unread-count")]
    public async Task<ActionResult<UnreadCountResponse>> GetUnreadCount(CancellationToken cancellationToken) =>
        new UnreadCountResponse(await notificationService.CountUnreadAsync(User.GetRequiredMemberId(), cancellationToken));

    [HttpPut("{id:int}/read")]
    public async Task<ActionResult<NotificationResponse>> MarkAsRead(int id, CancellationToken cancellationToken) =>
        NotificationResponse.From(
            await notificationService.MarkAsReadAsync(User.GetRequiredMemberId(), id, cancellationToken));

    [HttpPut("read-all")]
    public async Task<IActionResult> MarkAllAsRead(CancellationToken cancellationToken)
    {
        await notificationService.MarkAllAsReadAsync(User.GetRequiredMemberId(), cancellationToken);
        return NoContent();
    }
}
