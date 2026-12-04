using Efficiency.Domain.Entities;
using Efficiency.Infrastructure.Security;
using Microsoft.EntityFrameworkCore;

namespace Efficiency.Infrastructure.Persistence;

public sealed class EfficiencyDbContext(
    DbContextOptions<EfficiencyDbContext> options,
    AesGcmFieldEncryptor encryptor) : DbContext(options)
{
    public DbSet<Member> Members => Set<Member>();
    public DbSet<Group> Groups => Set<Group>();
    public DbSet<TaskItem> Tasks => Set<TaskItem>();
    public DbSet<Notification> Notifications => Set<Notification>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        modelBuilder.ApplyConfigurationsFromAssembly(typeof(EfficiencyDbContext).Assembly);

        // Confidentiality at rest: task text is stored encrypted with AES-256-GCM.
        modelBuilder.Entity<TaskItem>(task =>
        {
            task.Property(t => t.Title).HasConversion(new EncryptedStringConverter(encryptor, "tasks.title"));
            task.Property(t => t.Description).HasConversion(new EncryptedStringConverter(encryptor, "tasks.description"));
        });
    }
}
