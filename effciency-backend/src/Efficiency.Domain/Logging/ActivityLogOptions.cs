namespace Efficiency.Domain.Logging;

/// <summary>
/// The "ActivityLog" configuration section, bound as <c>IOptions&lt;ActivityLogOptions&gt;</c> and checked at
/// startup by <see cref="ActivityLogOptionsValidator"/>.
/// </summary>
public sealed class ActivityLogOptions
{
    public const string SectionName = "ActivityLog";

    /// <summary>The folder of the daily files; a relative path is resolved against the app's content root.</summary>
    public string DirectoryPath { get; set; } = string.Empty;
}
