using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Repositories;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Logging;

namespace Efficiency.Infrastructure.Persistence.Repositories;

public sealed class MemberRepository(EfficiencyDbContext db, ILogger<MemberRepository> logger)
    : EfRepository<Member>(db, logger), IMemberRepository
{
    protected override IQueryable<Member> Query =>
        Db.Members.Include(member => member.Memberships).ThenInclude(membership => membership.Group);

    public Task<Member?> GetByUsernameAsync(string username, CancellationToken cancellationToken = default) =>
        Query.FirstOrDefaultAsync(member => member.Username == username, cancellationToken);

    public Task<bool> ExistsAsync(string username, string email, CancellationToken cancellationToken = default) =>
        Db.Members.AnyAsync(member => member.Username == username || member.Email == email, cancellationToken);

    public Task<int> CountWithAccessRoleAsync(AccessRole role, CancellationToken cancellationToken = default) =>
        Db.Members.CountAsync(member => member.AccessRole == role, cancellationToken);

    public async Task<IReadOnlyList<Member>> GetInGroupsAsync(
        IReadOnlyCollection<int> groupIds, CancellationToken cancellationToken = default)
    {
        var ids = groupIds.ToArray();
        return await Query
            .Where(member => member.Memberships.Any(membership => ids.Contains(membership.GroupId)))
            .OrderBy(member => member.Id)
            .ToListAsync(cancellationToken);
    }
}
