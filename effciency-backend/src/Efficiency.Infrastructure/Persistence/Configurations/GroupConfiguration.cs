using Efficiency.Domain.Entities;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace Efficiency.Infrastructure.Persistence.Configurations;

internal sealed class GroupConfiguration : IEntityTypeConfiguration<Group>
{
    public void Configure(EntityTypeBuilder<Group> builder)
    {
        builder.ToTable("groups");

        builder.HasKey(group => group.Id);
        builder.Property(group => group.Id).HasColumnName("id").UseIdentityAlwaysColumn();

        builder.Property(group => group.Name)
            .HasColumnName("name")
            .HasMaxLength(Group.MaxNameLength)
            .IsRequired();
        builder.HasIndex(group => group.Name).IsUnique();

        builder.Property(group => group.Description)
            .HasColumnName("description")
            .HasMaxLength(Group.MaxDescriptionLength)
            .IsRequired();
    }
}
