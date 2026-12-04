using Efficiency.Domain.Enums;

namespace Efficiency.Api.Contracts.Tasks;

/// <summary>A new task in a group; with <c>AssigneeId</c> it is delegated to that member right away.</summary>
public sealed record CreateTaskRequest(
    string Title,
    string? Description,
    int GroupId,
    int? AssigneeId = null,
    TaskPriority Priority = TaskPriority.Medium);
