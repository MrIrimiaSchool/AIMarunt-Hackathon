using Efficiency.Api.Contracts.Tasks;
using Efficiency.Domain.Authorization;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Enums;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Controllers;

[ApiController]
[Route("api/tasks")]
public sealed class TasksController(ITaskService taskService) : ControllerBase
{
    [HttpGet]
    [Authorize(Policy = Permissions.TasksRead)]
    public async Task<ActionResult<IEnumerable<TaskResponse>>> GetAll(
        [FromQuery] TaskItemStatus? status, [FromQuery] int? assigneeId, CancellationToken cancellationToken) =>
        Ok((await taskService.GetAllAsync(status, assigneeId, cancellationToken)).Select(TaskResponse.From));

    [HttpGet("{id:int}")]
    [Authorize(Policy = Permissions.TasksRead)]
    public async Task<ActionResult<TaskResponse>> GetById(int id, CancellationToken cancellationToken) =>
        TaskResponse.From(await taskService.GetByIdAsync(id, cancellationToken));

    [HttpPost]
    [Authorize(Policy = Permissions.TasksWrite)]
    public async Task<ActionResult<TaskResponse>> Create(CreateTaskRequest request, CancellationToken cancellationToken)
    {
        var task = await taskService.CreateAsync(request.Title, request.Description, request.Priority, cancellationToken);
        return CreatedAtAction(nameof(GetById), new { id = task.Id }, TaskResponse.From(task));
    }

    [HttpPut("{id:int}/assignee")]
    [Authorize(Policy = Permissions.TasksAssign)]
    public async Task<ActionResult<TaskResponse>> Assign(
        int id, AssignTaskRequest request, CancellationToken cancellationToken) =>
        TaskResponse.From(await taskService.AssignAsync(id, request.MemberId, cancellationToken));

    [HttpPut("{id:int}/status")]
    [Authorize(Policy = Permissions.TasksChangeStatus)]
    public async Task<ActionResult<TaskResponse>> ChangeStatus(
        int id, ChangeStatusRequest request, CancellationToken cancellationToken) =>
        TaskResponse.From(await taskService.ChangeStatusAsync(id, request.Status, cancellationToken));
}
