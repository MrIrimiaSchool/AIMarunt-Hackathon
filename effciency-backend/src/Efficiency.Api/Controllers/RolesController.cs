using Efficiency.Api.Contracts.Roles;
using Efficiency.Domain.Authorization;
using Efficiency.Domain.Contracts;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace Efficiency.Api.Controllers;

[ApiController]
[Route("api/roles")]
public sealed class RolesController(IRoleService roleService) : ControllerBase
{
    [HttpGet]
    [Authorize(Policy = Permissions.RolesRead)]
    public async Task<ActionResult<IEnumerable<RoleResponse>>> GetAll(CancellationToken cancellationToken) =>
        Ok((await roleService.GetAllAsync(cancellationToken)).Select(RoleResponse.From));

    [HttpGet("{id:int}")]
    [Authorize(Policy = Permissions.RolesRead)]
    public async Task<ActionResult<RoleResponse>> GetById(int id, CancellationToken cancellationToken) =>
        RoleResponse.From(await roleService.GetByIdAsync(id, cancellationToken));

    /// <summary>Every permission a role can contain.</summary>
    [HttpGet("permissions")]
    [Authorize(Policy = Permissions.RolesRead)]
    public ActionResult<IEnumerable<string>> GetPermissions() => Ok(Permissions.All);

    [HttpPost]
    [Authorize(Policy = Permissions.RolesWrite)]
    public async Task<ActionResult<RoleResponse>> Create(CreateRoleRequest request, CancellationToken cancellationToken)
    {
        var role = await roleService.CreateAsync(request.Name, request.Description, request.Permissions, cancellationToken);
        return CreatedAtAction(nameof(GetById), new { id = role.Id }, RoleResponse.From(role));
    }

    [HttpPut("{id:int}")]
    [Authorize(Policy = Permissions.RolesWrite)]
    public async Task<ActionResult<RoleResponse>> Update(
        int id, UpdateRoleRequest request, CancellationToken cancellationToken) =>
        RoleResponse.From(await roleService.UpdateAsync(id, request.Description, request.Permissions, cancellationToken));
}
