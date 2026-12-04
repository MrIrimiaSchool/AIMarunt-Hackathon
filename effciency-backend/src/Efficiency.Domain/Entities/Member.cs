using Efficiency.Domain.Enums;

namespace Efficiency.Domain.Entities;

public sealed class Member : IEntity
{
    public const int MaxNameLength = 100;

    public Member(int id, string name, MemberType type)
    {
        Id = id;
        Name = Guard.RequiredText(name, nameof(Name), MaxNameLength);
        Type = type;
    }

    public int Id { get; }
    public string Name { get; }
    public MemberType Type { get; }
}
