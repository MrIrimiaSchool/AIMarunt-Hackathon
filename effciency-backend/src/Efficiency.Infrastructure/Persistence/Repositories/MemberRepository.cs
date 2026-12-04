using Efficiency.Domain.Entities;
using Efficiency.Domain.Repositories;
using Microsoft.EntityFrameworkCore;

namespace Efficiency.Infrastructure.Persistence.Repositories;

public sealed class MemberRepository(EfficiencyDbContext db) : EfRepository<Member>(db), IMemberRepository
{
    protected override IQueryable<Member> Query => Db.Members.Include(member => member.Roles);

    public Task<Member?> GetByUsernameAsync(string username, CancellationToken cancellationToken = default) =>
        Query.FirstOrDefaultAsync(member => member.Username == username, cancellationToken);

    public Task<bool> ExistsAsync(string username, string email, CancellationToken cancellationToken = default) =>
        Db.Members.AnyAsync(member => member.Username == username || member.Email == email, cancellationToken);

    public Task<int> CountWithRoleAsync(string roleName, CancellationToken cancellationToken = default) =>
        Db.Members.CountAsync(member => member.Roles.Any(role => role.Name == roleName), cancellationToken);
}
