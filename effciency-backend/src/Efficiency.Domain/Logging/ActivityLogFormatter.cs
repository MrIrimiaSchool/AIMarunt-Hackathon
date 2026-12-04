using System.Globalization;
using System.Text;

namespace Efficiency.Domain.Logging;

/// <summary>
/// Turns an entry into one line of the activity log and names the file of a day.
/// Values are cleaned so that each entry stays on one line and its fields stay apart: the single-word fields have
/// their spaces replaced by <c>_</c>, an empty one is written <c>-</c>, and the description is quoted.
/// </summary>
public static class ActivityLogFormatter
{
    public const string TimestampFormat = "yyyy-MM-dd HH:mm:ss.fff";
    public const string FileDateFormat = "yyyyMMdd";
    public const string FileExtension = ".log";

    private const string Empty = "-";

    /// <summary>The file a line written at <paramref name="timestamp"/> goes to, e.g. <c>20261204.log</c>.</summary>
    public static string FileName(DateTimeOffset timestamp) =>
        timestamp.ToString(FileDateFormat, CultureInfo.InvariantCulture) + FileExtension;

    public static string Format(DateTimeOffset timestamp, ActivityLogEntry entry) =>
        string.Join(' ',
            timestamp.ToString(TimestampFormat, CultureInfo.InvariantCulture),
            entry.Source.ToString(),
            Word(entry.Member),
            Word(entry.Role),
            Word(entry.Activity),
            Quoted(entry.Description),
            entry.Alert ? "true" : "false");

    private static string Word(string? value)
    {
        if (string.IsNullOrWhiteSpace(value))
        {
            return Empty;
        }

        var word = new StringBuilder(value.Length);
        foreach (var character in value.Trim())
        {
            word.Append(char.IsWhiteSpace(character) || char.IsControl(character) ? '_' : character);
        }

        return word.ToString();
    }

    private static string Quoted(string? value)
    {
        if (string.IsNullOrWhiteSpace(value))
        {
            return "\"\"";
        }

        var text = new StringBuilder(value.Length + 2).Append('"');
        foreach (var character in value.Trim())
        {
            text.Append(character switch
            {
                '"' => "\\\"",
                '\\' => "\\\\",
                _ when char.IsControl(character) => " ",
                _ => character.ToString()
            });
        }

        return text.Append('"').ToString();
    }
}
