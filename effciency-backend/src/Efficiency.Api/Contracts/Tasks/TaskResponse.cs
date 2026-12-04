using Efficiency.Api.Contracts.Groups;
using Efficiency.Api.Contracts.Members;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Api.Contracts.Tasks;

public sealed record TaskDelegationResponse(int Step, MemberSummary From, MemberSummary To, DateTimeOffset DelegatedAt);

public sealed record TaskResponse(
    int Id,
    string Title,
    string Description,
    TaskPriority Priority,
    TaskItemStatus Status,
    GroupResponse Group,
    MemberSummary CreatedBy,
    MemberSummary? Assignee,
    IReadOnlyList<TaskDelegationResponse> Delegations,
    int RemainingDelegations,
    DateTimeOffset CreatedAt)
{
    public static TaskResponse From(TaskItem task) => new(
        task.Id,
        task.Title,
        task.Description,
        task.Priority,
        task.Status,
        GroupResponse.From(task.Group),
        MemberSummary.From(task.CreatedBy),
        task.Assignee is null ? null : MemberSummary.From(task.Assignee),
        task.Delegations
            .OrderBy(delegation => delegation.Step)
            .Select(delegation => new TaskDelegationResponse(
                delegation.Step, MemberSummary.From(delegation.From), MemberSummary.From(delegation.To),
                delegation.DelegatedAt))
            .ToList(),
        task.RemainingDelegations,
        task.CreatedAt);
}
