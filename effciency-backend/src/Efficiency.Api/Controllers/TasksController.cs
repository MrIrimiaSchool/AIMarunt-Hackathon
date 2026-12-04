using Efficiency.Api.Contracts.Tasks;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Services;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Controllers;

[ApiController]
[Route("api/tasks")]
public sealed class TasksController(TaskService taskService) : ControllerBase
{
    [HttpGet]
    public ActionResult<IEnumerable<TaskResponse>> GetAll(
        [FromQuery] TaskItemStatus? status, [FromQuery] int? assigneeId) =>
        Ok(taskService.GetAll(status, assigneeId).Select(TaskResponse.From));

    [HttpGet("{id:int}")]
    public ActionResult<TaskResponse> GetById(int id) =>
        TaskResponse.From(taskService.GetById(id));

    [HttpPost]
    public ActionResult<TaskResponse> Create(CreateTaskRequest request)
    {
        var task = taskService.Create(request.Title, request.Description, request.Priority);
        return CreatedAtAction(nameof(GetById), new { id = task.Id }, TaskResponse.From(task));
    }

    [HttpPut("{id:int}/assignee")]
    public ActionResult<TaskResponse> Assign(int id, AssignTaskRequest request) =>
        TaskResponse.From(taskService.Assign(id, request.MemberId));

    [HttpPut("{id:int}/status")]
    public ActionResult<TaskResponse> ChangeStatus(int id, ChangeStatusRequest request) =>
        TaskResponse.From(taskService.ChangeStatus(id, request.Status));
}
