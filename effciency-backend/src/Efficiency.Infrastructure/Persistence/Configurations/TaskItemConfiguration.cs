using Efficiency.Domain.Entities;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace Efficiency.Infrastructure.Persistence.Configurations;

internal sealed class TaskItemConfiguration : IEntityTypeConfiguration<TaskItem>
{
    public void Configure(EntityTypeBuilder<TaskItem> builder)
    {
        builder.ToTable("tasks");

        builder.HasKey(task => task.Id);
        builder.Property(task => task.Id).HasColumnName("id").UseIdentityAlwaysColumn();

        // Title and description are stored encrypted (see EfficiencyDbContext), which makes them longer
        // than the plain text, so the columns are unbounded text. The length limits are enforced by TaskItem.
        builder.Property(task => task.Title)
            .HasColumnName("title")
            .HasColumnType("text")
            .IsRequired();

        builder.Property(task => task.Description)
            .HasColumnName("description")
            .HasColumnType("text")
            .IsRequired();

        builder.Property(task => task.Priority)
            .HasColumnName("priority")
            .HasConversion<string>()
            .HasMaxLength(20)
            .IsRequired();

        builder.Property(task => task.Status)
            .HasColumnName("status")
            .HasConversion<string>()
            .HasMaxLength(20)
            .IsRequired();

        builder.Property(task => task.CreatedAt)
            .HasColumnName("created_at")
            .IsRequired();

        builder.HasOne(task => task.Assignee)
            .WithMany()
            .HasForeignKey("assignee_id")
            .OnDelete(DeleteBehavior.SetNull);

        builder.HasOne(task => task.Group)
            .WithMany()
            .HasForeignKey("group_id")
            .IsRequired()
            .OnDelete(DeleteBehavior.Restrict);

        builder.HasOne(task => task.CreatedBy)
            .WithMany()
            .HasForeignKey("created_by_id")
            .IsRequired()
            .OnDelete(DeleteBehavior.Restrict);

        builder.HasMany(task => task.Delegations)
            .WithOne()
            .HasForeignKey(TaskDelegationConfiguration.TaskIdColumn)
            .OnDelete(DeleteBehavior.Cascade);

        builder.Navigation(task => task.Delegations).UsePropertyAccessMode(PropertyAccessMode.Field);
    }
}
