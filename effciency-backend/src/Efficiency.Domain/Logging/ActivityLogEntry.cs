namespace Efficiency.Domain.Logging;

/// <summary>
/// One line of the activity log. The timestamp is added by the <see cref="ICustomLogger"/> when it writes the line.
/// </summary>
/// <param name="Source">Server or UI.</param>
/// <param name="Member">Who did it (username or name); <c>null</c> for the server itself or an anonymous caller.</param>
/// <param name="Role">The member's access role; <c>null</c> when there is no member.</param>
/// <param name="Activity">A short name of what happened, such as <c>Auth.Login</c> or <c>ServerStarted</c>.</param>
/// <param name="Description">The details.</param>
/// <param name="Alert"><c>true</c> when someone should look at it: a failure, a refusal or an error.</param>
public sealed record ActivityLogEntry(
    LogSource Source,
    string? Member,
    string? Role,
    string Activity,
    string Description,
    bool Alert = false)
{
    /// <summary>An activity of the server itself, with no member.</summary>
    public static ActivityLogEntry Server(string activity, string description, bool alert = false) =>
        new(LogSource.Server, Member: null, Role: null, activity, description, alert);
}
