using Efficiency.Domain.Entities;

namespace Efficiency.Domain.Repositories;

public interface IMemberRepository : IRepository<Member>
{
    Task<Member?> GetByUsernameAsync(string username, CancellationToken cancellationToken = default);

    Task<bool> ExistsAsync(string username, string email, CancellationToken cancellationToken = default);

    Task<int> CountWithRoleAsync(string roleName, CancellationToken cancellationToken = default);
}
