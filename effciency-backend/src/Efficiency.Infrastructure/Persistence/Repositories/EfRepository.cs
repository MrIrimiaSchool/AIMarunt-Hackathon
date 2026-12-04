using Efficiency.Domain.Entities;
using Efficiency.Domain.Exceptions;
using Efficiency.Domain.Repositories;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Logging;
using Npgsql;

namespace Efficiency.Infrastructure.Persistence.Repositories;

public abstract class EfRepository<T>(EfficiencyDbContext db, ILogger logger) : IRepository<T>
    where T : class, IEntity
{
    private readonly ILogger _logger = logger;

    protected EfficiencyDbContext Db => db;

    /// <summary>The query every read starts from; override to include navigations.</summary>
    protected virtual IQueryable<T> Query => db.Set<T>();

    public async Task<IReadOnlyList<T>> GetAllAsync(CancellationToken cancellationToken = default) =>
        await Query.OrderBy(entity => entity.Id).ToListAsync(cancellationToken);

    public Task<T?> GetByIdAsync(int id, CancellationToken cancellationToken = default) =>
        Query.FirstOrDefaultAsync(entity => entity.Id == id, cancellationToken);

    public async Task AddAsync(T entity, CancellationToken cancellationToken = default)
    {
        db.Set<T>().Add(entity);
        await SaveChangesAsync(cancellationToken);
    }

    public async Task UpdateAsync(T entity, CancellationToken cancellationToken = default)
    {
        if (db.Entry(entity).State == EntityState.Detached)
        {
            db.Set<T>().Update(entity);
        }

        await SaveChangesAsync(cancellationToken);
    }

    private async Task SaveChangesAsync(CancellationToken cancellationToken)
    {
        try
        {
            await db.SaveChangesAsync(cancellationToken);
        }
        catch (DbUpdateException ex) when (ex.InnerException is PostgresException { SqlState: PostgresErrorCodes.UniqueViolation })
        {
            // A concurrent request got past the service's duplicate check; the unique index is the final guard.
            _logger.LogWarning(ex, "Saving a {Entity} broke a unique index.", typeof(T).Name);
            db.ChangeTracker.Clear();
            throw new ConflictException($"This {typeof(T).Name.ToLowerInvariant()} conflicts with an existing one.");
        }
    }
}
