using Efficiency.Api.Contracts.ActivityLog;
using Efficiency.Api.Logging;
using Efficiency.Domain.Logging;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Controllers;

[ApiController]
[Authorize]
[SkipActivityLog]
[Route("api/activity-log")]
public sealed class ActivityLogController(ICustomLogger activityLog) : ControllerBase
{
    private readonly ICustomLogger _activityLog = activityLog;

    /// <summary>Writes an activity of the UI to the activity log, as the member the access token names.</summary>
    [HttpPost]
    public IActionResult Write(UiActivityRequest request)
    {
        var (member, role) = HttpContext.GetActivityMember();
        _activityLog.Log(new ActivityLogEntry(
            LogSource.UI, member, role, request.Activity, request.Description ?? string.Empty, request.Alert));
        return NoContent();
    }
}
