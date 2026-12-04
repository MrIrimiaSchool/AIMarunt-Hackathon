namespace Efficiency.Domain.Exceptions;

/// <summary>The current member is not allowed to do this (HTTP 403).</summary>
public sealed class ForbiddenException(string message) : Exception(message);
