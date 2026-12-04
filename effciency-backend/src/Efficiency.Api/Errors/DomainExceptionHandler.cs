using Efficiency.Domain.Exceptions;
using Microsoft.AspNetCore.Diagnostics;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Errors;

public sealed class DomainExceptionHandler(IProblemDetailsService problemDetails) : IExceptionHandler
{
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
            return false;
        }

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
