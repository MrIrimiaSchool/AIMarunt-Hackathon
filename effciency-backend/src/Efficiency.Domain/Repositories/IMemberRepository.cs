using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Domain.Repositories;

public interface IMemberRepository : IRepository<Member>
{
    Task<Member?> GetByUsernameAsync(string username, CancellationToken cancellationToken = default);

    Task<bool> ExistsAsync(string username, string email, CancellationToken cancellationToken = default);

    Task<int> CountWithAccessRoleAsync(AccessRole role, CancellationToken cancellationToken = default);

    /// <summary>Members that belong to at least one of the groups.</summary>
    Task<IReadOnlyList<Member>> GetInGroupsAsync(
        IReadOnlyCollection<int> groupIds, CancellationToken cancellationToken = default);
}
