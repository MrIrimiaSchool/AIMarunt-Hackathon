using Efficiency.Domain.Exceptions;
using Microsoft.AspNetCore.Diagnostics;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Errors;

public sealed class DomainExceptionHandler(
    IProblemDetailsService problemDetails,
    ILogger<DomainExceptionHandler> logger) : IExceptionHandler
{
    private readonly ILogger<DomainExceptionHandler> _logger = logger;

    public async ValueTask<bool> TryHandleAsync(
        HttpContext httpContext, Exception exception, CancellationToken cancellationToken)
    {
        var problem = exception switch
        {
            NotFoundException => new ProblemDetails { Status = StatusCodes.Status404NotFound, Title = "The resource was not found." },
            ForbiddenException => new ProblemDetails { Status = StatusCodes.Status403Forbidden, Title = "You are not allowed to do this." },
            ConflictException => new ProblemDetails { Status = StatusCodes.Status409Conflict, Title = "The resource already exists." },
            DomainException => new ProblemDetails { Status = StatusCodes.Status400BadRequest, Title = "The request breaks a business rule." },
            _ => null
        };

        if (problem is null)
        {
            // Not a business rule: the exception handler middleware logs it as an error and answers 500.
            return false;
        }

        // Covers the rules checked outside the services too (entities, RoleRules, Guard).
        _logger.LogWarning(
            "{Method} {Path} answered {StatusCode}: {ExceptionType}: {Message}",
            httpContext.Request.Method, httpContext.Request.Path, problem.Status, exception.GetType().Name,
            exception.Message);

        problem.Detail = exception.Message;
        httpContext.Response.StatusCode = problem.Status!.Value;
        return await problemDetails.TryWriteAsync(new ProblemDetailsContext
        {
            HttpContext = httpContext,
            Exception = exception,
            ProblemDetails = problem
        });
    }
}
