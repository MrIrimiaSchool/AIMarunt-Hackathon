using FluentValidation;

namespace Efficiency.Domain.Logging;

/// <summary>Checks the "ActivityLog" configuration section; the app does not start while it is invalid.</summary>
public sealed class ActivityLogOptionsValidator : AbstractValidator<ActivityLogOptions>
{
    public const int MaxDirectoryPathLength = 240;

    public ActivityLogOptionsValidator()
    {
        RuleFor(options => options.DirectoryPath)
            .Cascade(CascadeMode.Stop)
            .NotEmpty()
            .WithMessage($"{ActivityLogOptions.SectionName}:{nameof(ActivityLogOptions.DirectoryPath)} is required.")
            .MaximumLength(MaxDirectoryPathLength)
            .WithMessage($"{ActivityLogOptions.SectionName}:{nameof(ActivityLogOptions.DirectoryPath)} must be at " +
                $"most {MaxDirectoryPathLength} characters.")
            .Must(IsValidPath)
            .WithMessage($"{ActivityLogOptions.SectionName}:{nameof(ActivityLogOptions.DirectoryPath)} " +
                "'{PropertyValue}' is not a valid folder path.");
    }

    /// <summary>A path the folder can be created at: no invalid characters, and no file-name-only syntax.</summary>
    public static bool IsValidPath(string? path)
    {
        if (string.IsNullOrWhiteSpace(path) || path.IndexOfAny(Path.GetInvalidPathChars()) >= 0)
        {
            return false;
        }

        try
        {
            Path.GetFullPath(path);
            return true;
        }
        catch (Exception exception) when (exception is ArgumentException or NotSupportedException or PathTooLongException)
        {
            return false;
        }
    }
}
