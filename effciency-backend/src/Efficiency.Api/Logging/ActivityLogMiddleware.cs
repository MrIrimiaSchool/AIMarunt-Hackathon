using System.Diagnostics;
using Efficiency.Domain.Logging;
using Microsoft.AspNetCore.Diagnostics;
using Microsoft.AspNetCore.Mvc.Controllers;

namespace Efficiency.Api.Logging;

/// <summary>
/// Writes one activity log line per request: the member and role from the access token, the action as the
/// activity (<c>Tasks.Create</c>), the method, path, status and duration as the description, and an alert for
/// every answer of 400 or more. It runs first in the pipeline, so it sees the final status, also when the
/// exception handler turned an exception into the answer; the exception's message is added to the description.
/// </summary>
public sealed class ActivityLogMiddleware(ICustomLogger activityLog) : IMiddleware
{
    private readonly ICustomLogger _activityLog = activityLog;

    public async Task InvokeAsync(HttpContext context, RequestDelegate next)
    {
        var started = Stopwatch.GetTimestamp();
        Exception? unhandled = null;
        try
        {
            await next(context);
        }
        catch (Exception exception)
        {
            unhandled = exception;
            throw;
        }
        finally
        {
            Write(context, started, unhandled);
        }
    }

    private void Write(HttpContext context, long started, Exception? unhandled)
    {
        var handled = context.Features.Get<IExceptionHandlerFeature>();
        var endpoint = handled?.Endpoint ?? context.GetEndpoint();
        if (endpoint?.Metadata.GetMetadata<SkipActivityLogAttribute>() is not null)
        {
            return;
        }

        var error = unhandled ?? handled?.Error;
        var status = unhandled is null ? context.Response.StatusCode : StatusCodes.Status500InternalServerError;
        var elapsed = Stopwatch.GetElapsedTime(started).TotalMilliseconds;

        var description = $"{context.Request.Method} {context.Request.Path} -> {status} in {elapsed:0} ms";
        if (error is not null)
        {
            description += $": {error.GetType().Name}: {error.Message}";
        }

        var (member, role) = context.GetActivityMember();
        _activityLog.Log(new ActivityLogEntry(
            LogSource.Server, member, role, ActivityName(endpoint), description, Alert: status >= 400));
    }

    private static string ActivityName(Endpoint? endpoint) =>
        endpoint?.Metadata.GetMetadata<ControllerActionDescriptor>() is { } action
            ? $"{action.ControllerName}.{action.ActionName}"
            : "Request";
}
