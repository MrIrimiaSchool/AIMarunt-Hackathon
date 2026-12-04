using Efficiency.Api.Auth;
using Microsoft.AspNetCore.SignalR;

namespace Efficiency.Api.Notifications;

/// <summary>
/// Tells SignalR which member a connection belongs to: the <c>sub</c> claim of the access token. (The default
/// provider looks for a claim type our tokens don't use, because inbound claim mapping is turned off.)
/// </summary>
public sealed class MemberUserIdProvider : IUserIdProvider
{
    public string? GetUserId(HubConnectionContext connection) => connection.User.GetMemberId()?.ToString();
}
