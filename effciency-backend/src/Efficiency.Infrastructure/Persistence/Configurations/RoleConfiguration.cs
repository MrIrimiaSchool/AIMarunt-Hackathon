using Efficiency.Domain.Entities;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace Efficiency.Infrastructure.Persistence.Configurations;

internal sealed class RoleConfiguration : IEntityTypeConfiguration<Role>
{
    public void Configure(EntityTypeBuilder<Role> builder)
    {
        builder.ToTable("roles");

        builder.HasKey(role => role.Id);
        builder.Property(role => role.Id).HasColumnName("id").UseIdentityAlwaysColumn();

        builder.Property(role => role.Name)
            .HasColumnName("name")
            .HasMaxLength(Role.MaxNameLength)
            .IsRequired();
        builder.HasIndex(role => role.Name).IsUnique();

        builder.Property(role => role.Description)
            .HasColumnName("description")
            .HasMaxLength(Role.MaxDescriptionLength)
            .IsRequired();

        // Stored as a PostgreSQL text[] column.
        builder.Property(role => role.Permissions)
            .HasColumnName("permissions")
            .IsRequired();
    }
}
