namespace Efficiency.Domain.Entities;

/// <summary>A team. Its members hold a group role of Manager, TeamLead or Member; tasks always belong to a group.</summary>
public sealed class Group : IEntity
{
    public const int MaxNameLength = 100;
    public const int MaxDescriptionLength = 500;

    // Required by EF Core to materialize entities from the database.
    private Group()
    {
    }

    public Group(string name, string? description) => Update(name, description);

    public int Id { get; private set; }
    public string Name { get; private set; } = string.Empty;
    public string Description { get; private set; } = string.Empty;

    public void Update(string name, string? description)
    {
        Name = Guard.RequiredText(name, nameof(Name), MaxNameLength);
        Description = Guard.OptionalText(description, nameof(Description), MaxDescriptionLength);
    }
}
