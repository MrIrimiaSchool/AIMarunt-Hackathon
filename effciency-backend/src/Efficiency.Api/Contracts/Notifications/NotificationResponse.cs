using Efficiency.Api.Contracts.Members;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Api.Contracts.Notifications;

/// <summary>
/// One notification. The client builds the sentence it shows from these fields
/// (for example "«Raport lunar» was completed by Mihai"), in its own language.
/// </summary>
public sealed record NotificationResponse(
    int Id,
    NotificationType Type,
    int TaskId,
    string TaskTitle,
    string GroupName,
    MemberSummary Actor,
    DateTimeOffset CreatedAt,
    bool IsRead)
{
    public static NotificationResponse From(Notification notification) => new(
        notification.Id,
        notification.Type,
        notification.Task.Id,
        notification.Task.Title,
        notification.Task.Group.Name,
        MemberSummary.From(notification.Actor),
        notification.CreatedAt,
        notification.IsRead);
}

public sealed record UnreadCountResponse(int Count);
