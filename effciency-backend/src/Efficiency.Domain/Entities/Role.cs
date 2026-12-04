using Efficiency.Domain.Authorization;
using Efficiency.Domain.Exceptions;

namespace Efficiency.Domain.Entities;

public sealed class Role : IEntity
{
    public const int MaxNameLength = 50;
    public const int MaxDescriptionLength = 200;

    // Required by EF Core to materialize entities from the database.
    private Role()
    {
    }

    public Role(string name, string? description, IEnumerable<string> permissions)
    {
        Name = Guard.RequiredText(name, nameof(Name), MaxNameLength);
        Update(description, permissions);
    }

    public int Id { get; private set; }
    public string Name { get; private set; } = string.Empty;
    public string Description { get; private set; } = string.Empty;
    public string[] Permissions { get; private set; } = [];

    public bool IsSystemRole => SystemRoles.IsSystemRole(Name);

    public void Update(string? description, IEnumerable<string> permissions)
    {
        var distinct = permissions.Distinct().ToArray();
        var unknown = distinct.Where(permission => !Authorization.Permissions.Exists(permission)).ToArray();
        if (unknown.Length > 0)
        {
            throw new DomainException($"Unknown permission(s): {string.Join(", ", unknown)}.");
        }

        Description = Guard.OptionalText(description, nameof(Description), MaxDescriptionLength);
        Permissions = distinct;
    }
}
