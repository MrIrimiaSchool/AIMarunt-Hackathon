using Efficiency.Api.Auth;
using Efficiency.Api.Contracts.Tasks;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Enums;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Controllers;

/// <summary>
/// Reading and changing the status are open to every member: the service limits them to the tasks of their groups,
/// and status changes to the task's holder, the members who delegated it and the Owner.
/// </summary>
[ApiController]
[Authorize]
[Route("api/tasks")]
public sealed class TasksController(ITaskService taskService) : ControllerBase
{
    /// <summary>The Owner sees every task; others see the tasks of their groups.</summary>
    [HttpGet]
    public async Task<ActionResult<IEnumerable<TaskResponse>>> GetAll(
        [FromQuery] TaskItemStatus? status, [FromQuery] int? assigneeId, [FromQuery] int? groupId,
        CancellationToken cancellationToken) =>
        Ok((await taskService.GetAllAsync(User.GetRequiredMemberId(), status, assigneeId, groupId, cancellationToken))
            .Select(TaskResponse.From));

    [HttpGet("{id:int}")]
    public async Task<ActionResult<TaskResponse>> GetById(int id, CancellationToken cancellationToken) =>
        TaskResponse.From(await taskService.GetByIdAsync(User.GetRequiredMemberId(), id, cancellationToken));

    /// <summary>
    /// The Owner creates tasks in any group; a Manager or TeamLead only in their own group; Members cannot.
    /// </summary>
    [HttpPost]
    [Authorize(Policy = AuthPolicies.TaskCreator)]
    public async Task<ActionResult<TaskResponse>> Create(CreateTaskRequest request, CancellationToken cancellationToken)
    {
        var task = await taskService.CreateAsync(
            User.GetRequiredMemberId(), request.Title, request.Description, request.Priority, request.GroupId,
            request.AssigneeId, cancellationToken);
        return CreatedAtAction(nameof(GetById), new { id = task.Id }, TaskResponse.From(task));
    }

    /// <summary>
    /// Delegates the task to a lower role in the task's group, at most 3 times per task. Allowed for the holder,
    /// the Owner, and anyone in the group whose role there is higher than the holder's. Never sideways.
    /// Members cannot delegate.
    /// </summary>
    [HttpPut("{id:int}/assignee")]
    [Authorize(Policy = AuthPolicies.TaskDelegator)]
    public async Task<ActionResult<TaskResponse>> Delegate(
        int id, AssignTaskRequest request, CancellationToken cancellationToken) =>
        TaskResponse.From(await taskService.DelegateAsync(User.GetRequiredMemberId(), id, request.MemberId, cancellationToken));

    [HttpPut("{id:int}/status")]
    public async Task<ActionResult<TaskResponse>> ChangeStatus(
        int id, ChangeStatusRequest request, CancellationToken cancellationToken) =>
        TaskResponse.From(await taskService.ChangeStatusAsync(User.GetRequiredMemberId(), id, request.Status, cancellationToken));
}
