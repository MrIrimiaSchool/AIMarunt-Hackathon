using Efficiency.Api.Contracts.Members;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Api.Contracts.Tasks;

public sealed record TaskResponse(
    int Id,
    string Title,
    string Description,
    TaskPriority Priority,
    TaskItemStatus Status,
    MemberResponse? Assignee,
    DateTimeOffset CreatedAt)
{
    public static TaskResponse From(TaskItem task) => new(
        task.Id,
        task.Title,
        task.Description,
        task.Priority,
        task.Status,
        task.Assignee is null ? null : MemberResponse.From(task.Assignee),
        task.CreatedAt);
}
