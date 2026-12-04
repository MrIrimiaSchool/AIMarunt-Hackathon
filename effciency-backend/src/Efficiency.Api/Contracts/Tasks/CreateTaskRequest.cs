using Efficiency.Domain.Enums;

namespace Efficiency.Api.Contracts.Tasks;

public sealed record CreateTaskRequest(string Title, string? Description, TaskPriority Priority = TaskPriority.Medium);
