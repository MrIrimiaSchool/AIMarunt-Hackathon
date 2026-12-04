using Efficiency.Domain.Entities;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace Efficiency.Infrastructure.Persistence.Configurations;

internal sealed class GroupMembershipConfiguration : IEntityTypeConfiguration<GroupMembership>
{
    public const string MemberIdColumn = "member_id";

    public void Configure(EntityTypeBuilder<GroupMembership> builder)
    {
        builder.ToTable("group_members");

        builder.Property<int>(MemberIdColumn).HasColumnName(MemberIdColumn);
        builder.Property(membership => membership.GroupId).HasColumnName("group_id");
        builder.HasKey(MemberIdColumn, nameof(GroupMembership.GroupId));

        builder.Property(membership => membership.Role)
            .HasColumnName("role")
            .HasConversion<string>()
            .HasMaxLength(20)
            .IsRequired();

        builder.HasOne(membership => membership.Group)
            .WithMany()
            .HasForeignKey(membership => membership.GroupId)
            .OnDelete(DeleteBehavior.Cascade);
    }
}
