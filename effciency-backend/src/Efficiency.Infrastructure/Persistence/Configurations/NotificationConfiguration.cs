using Efficiency.Domain.Entities;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace Efficiency.Infrastructure.Persistence.Configurations;

internal sealed class NotificationConfiguration : IEntityTypeConfiguration<Notification>
{
    public void Configure(EntityTypeBuilder<Notification> builder)
    {
        builder.ToTable("notifications");

        builder.HasKey(notification => notification.Id);
        builder.Property(notification => notification.Id).HasColumnName("id").UseIdentityAlwaysColumn();

        builder.Property(notification => notification.Type)
            .HasColumnName("type")
            .HasConversion<string>()
            .HasMaxLength(30)
            .IsRequired();

        builder.Property(notification => notification.CreatedAt)
            .HasColumnName("created_at")
            .IsRequired();

        builder.Property(notification => notification.ReadAt).HasColumnName("read_at");

        builder.HasOne(notification => notification.Recipient)
            .WithMany()
            .HasForeignKey("recipient_id")
            .IsRequired()
            .OnDelete(DeleteBehavior.Cascade);

        builder.HasOne(notification => notification.Task)
            .WithMany()
            .HasForeignKey("task_id")
            .IsRequired()
            .OnDelete(DeleteBehavior.Cascade);

        builder.HasOne(notification => notification.Actor)
            .WithMany()
            .HasForeignKey("actor_id")
            .IsRequired()
            .OnDelete(DeleteBehavior.Restrict);

        // The app asks every few seconds for the unread count of one member: this index answers it directly.
        builder.HasIndex("recipient_id", nameof(Notification.ReadAt));
    }
}
