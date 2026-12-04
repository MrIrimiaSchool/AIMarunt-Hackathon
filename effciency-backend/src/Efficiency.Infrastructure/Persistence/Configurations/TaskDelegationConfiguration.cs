using Efficiency.Domain.Entities;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace Efficiency.Infrastructure.Persistence.Configurations;

internal sealed class TaskDelegationConfiguration : IEntityTypeConfiguration<TaskDelegation>
{
    public const string TaskIdColumn = "task_id";

    public void Configure(EntityTypeBuilder<TaskDelegation> builder)
    {
        builder.ToTable("task_delegations");

        builder.Property<int>(TaskIdColumn).HasColumnName(TaskIdColumn);
        builder.Property(delegation => delegation.Step).HasColumnName("step");
        builder.HasKey(TaskIdColumn, nameof(TaskDelegation.Step));

        builder.Property(delegation => delegation.DelegatedAt)
            .HasColumnName("delegated_at")
            .IsRequired();

        builder.HasOne(delegation => delegation.From)
            .WithMany()
            .HasForeignKey("from_member_id")
            .IsRequired()
            .OnDelete(DeleteBehavior.Restrict);

        builder.HasOne(delegation => delegation.To)
            .WithMany()
            .HasForeignKey("to_member_id")
            .IsRequired()
            .OnDelete(DeleteBehavior.Restrict);
    }
}
