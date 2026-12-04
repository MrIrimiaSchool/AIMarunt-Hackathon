using System.ComponentModel.DataAnnotations;

namespace Efficiency.Api.Contracts.ActivityLog;

/// <summary>An activity the UI reports for the signed-in member, such as a screen opened or an error shown.</summary>
public sealed record UiActivityRequest(
    [Required, StringLength(100, MinimumLength = 1)] string Activity,
    [StringLength(2000)] string? Description,
    bool Alert = false);
