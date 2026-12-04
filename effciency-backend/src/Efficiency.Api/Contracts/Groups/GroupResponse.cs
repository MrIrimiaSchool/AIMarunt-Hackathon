using Efficiency.Domain.Entities;

namespace Efficiency.Api.Contracts.Groups;

public sealed record GroupResponse(int Id, string Name, string Description)
{
    public static GroupResponse From(Group group) => new(group.Id, group.Name, group.Description);
}
