using System.Text;
using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Options;

namespace Efficiency.Domain.Logging;

/// <summary>
/// Appends activities to <c>{DirectoryPath}/YYYYMMDD.log</c>, local time. The file of the day is created by its
/// first line and appended to after that, across restarts too; the first line after midnight starts the next file.
/// Registered as a singleton: one lock keeps lines from concurrent requests whole.
/// </summary>
public sealed class DailyFileLogger(
    IOptions<ActivityLogOptions> options,
    TimeProvider clock,
    ILogger<DailyFileLogger> logger) : ICustomLogger
{
    private static readonly Encoding Utf8WithoutBom = new UTF8Encoding(encoderShouldEmitUTF8Identifier: false);

    private readonly string _directoryPath = Path.GetFullPath(options.Value.DirectoryPath);
    private readonly TimeProvider _clock = clock;
    private readonly ILogger<DailyFileLogger> _logger = logger;
    private readonly Lock _writeLock = new();

    public void Log(ActivityLogEntry entry)
    {
        ArgumentNullException.ThrowIfNull(entry);

        var timestamp = _clock.GetLocalNow();
        var line = ActivityLogFormatter.Format(timestamp, entry) + Environment.NewLine;
        var path = Path.Combine(_directoryPath, ActivityLogFormatter.FileName(timestamp));

        try
        {
            lock (_writeLock)
            {
                Directory.CreateDirectory(_directoryPath);
                File.AppendAllText(path, line, Utf8WithoutBom);
            }
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException)
        {
            // The activity log must never break the request that is being logged.
            _logger.LogError(exception, "Could not write the activity log file {Path}.", path);
        }
    }
}
