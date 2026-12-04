using System.Security.Cryptography;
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
            NotFoundException => new ProblemDetails { Status = StatusCodes.Status404NotFound, Title = "The resource was not found.", Detail = exception.Message },
            ConflictException => new ProblemDetails { Status = StatusCodes.Status409Conflict, Title = "The resource already exists.", Detail = exception.Message },
            ForbiddenException => new ProblemDetails { Status = StatusCodes.Status403Forbidden, Title = "You are not allowed to do this." },
            DomainException => new ProblemDetails { Status = StatusCodes.Status400BadRequest, Title = "The request breaks a business rule.", Detail = exception.Message },
            _ when HasCryptographicCause(exception) => IntegrityProblem(),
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

    // Encrypted data that fails to decrypt was altered, moved between columns or encrypted with another key.
    // The client gets a generic message; the details go only to the server log.
    private ProblemDetails IntegrityProblem()
    {
        logger.LogError("Stored data failed its integrity check (AES-GCM decryption failed).");
        return new ProblemDetails
        {
            Status = StatusCodes.Status500InternalServerError,
            Title = "Stored data failed its integrity check.",
            Detail = "The data was changed outside the application or cannot be decrypted with the current key."
        };
    }

    // EF Core wraps exceptions thrown by value converters, so look through the inner exceptions too.
    private static bool HasCryptographicCause(Exception? exception)
    {
        for (; exception is not null; exception = exception.InnerException)
        {
            if (exception is CryptographicException)
            {
                return true;
            }
        }

        return false;
    }
}
