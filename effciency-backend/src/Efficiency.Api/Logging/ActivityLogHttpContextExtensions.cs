using Efficiency.Api.Auth;
using Microsoft.IdentityModel.JsonWebTokens;

namespace Efficiency.Api.Logging;

/// <summary>Who the activity log names as the member of a request.</summary>
public static class ActivityLogHttpContextExtensions
{
    private const int MaxMemberLength = 100;
    private static readonly object MemberKey = new();

    /// <summary>
    /// Names the member of an anonymous request, such as login or register, where the access token cannot.
    /// </summary>
    public static void SetActivityMember(this HttpContext httpContext, string? member, string? role)
    {
        var trimmed = member?.Trim();
        if (trimmed?.Length > MaxMemberLength)
        {
            trimmed = trimmed[..MaxMemberLength];
        }

        httpContext.Items[MemberKey] = (trimmed, role);
    }

    /// <summary>The member set by <see cref="SetActivityMember"/>, else the one the access token names.</summary>
    public static (string? Member, string? Role) GetActivityMember(this HttpContext httpContext)
    {
        if (httpContext.Items.TryGetValue(MemberKey, out var value) && value is ValueTuple<string?, string?> set)
        {
            return set;
        }

        var user = httpContext.User;
        if (user.Identity?.IsAuthenticated != true)
        {
            return (null, null);
        }

        var name = user.FindFirst(JwtRegisteredClaimNames.UniqueName)?.Value;
        var id = user.GetMemberId();
        return (name ?? (id is null ? null : $"#{id}"), user.FindFirst(AuthClaims.AccessRole)?.Value);
    }
}
