namespace Efficiency.Domain.Logging;

/// <summary>
/// Writes the activity log of members and of the server: one file per day, named <c>YYYYMMDD.log</c>, appended to
/// all day long, one line per activity:
/// <c>{Timestamp with milliseconds} {Server/UI} {Member} {Role} {Activity} "{Description}" {Alert}</c>.
/// </summary>
public interface ICustomLogger
{
    /// <summary>Stamps the entry with the current time and appends it to today's file. Never throws.</summary>
    void Log(ActivityLogEntry entry);
}
