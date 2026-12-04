namespace Efficiency.Api.Logging;

/// <summary>
/// Keeps <see cref="ActivityLogMiddleware"/> from writing a line for the requests of a controller or an action:
/// for endpoints that are polled (health) or that write their own entries (the UI activity log).
/// </summary>
[AttributeUsage(AttributeTargets.Class | AttributeTargets.Method)]
public sealed class SkipActivityLogAttribute : Attribute;
