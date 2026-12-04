using Efficiency.Domain.Entities;
using Microsoft.EntityFrameworkCore;

namespace Efficiency.Infrastructure.Persistence;

public sealed class EfficiencyDbContext(DbContextOptions<EfficiencyDbContext> options) : DbContext(options)
{
    public DbSet<Member> Members => Set<Member>();
    public DbSet<Role> Roles => Set<Role>();
    public DbSet<TaskItem> Tasks => Set<TaskItem>();

    protected override void OnModelCreating(ModelBuilder modelBuilder) =>
        modelBuilder.ApplyConfigurationsFromAssembly(typeof(EfficiencyDbContext).Assembly);
}
