using Efficiency.Domain.Entities;

namespace Efficiency.Domain.Repositories;

public interface IGroupRepository : IRepository<Group>
{
    Task<bool> NameExistsAsync(string name, int? exceptId = null, CancellationToken cancellationToken = default);
}
