using Efficiency.Domain.Entities;
using Efficiency.Infrastructure.Security;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace Efficiency.Infrastructure.Persistence.Configurations;

internal sealed class MemberConfiguration : IEntityTypeConfiguration<Member>
{
    public void Configure(EntityTypeBuilder<Member> builder)
    {
        builder.ToTable("members");

        builder.HasKey(member => member.Id);
        builder.Property(member => member.Id).HasColumnName("id").UseIdentityAlwaysColumn();

        builder.Property(member => member.Name)
            .HasColumnName("name")
            .HasMaxLength(Member.MaxNameLength)
            .IsRequired();

        builder.Property(member => member.Type)
            .HasColumnName("type")
            .HasConversion<string>()
            .HasMaxLength(20)
            .IsRequired();

        // Credentials are optional: agents (and members created by a manager) cannot log in.
        builder.Property(member => member.Username)
            .HasColumnName("username")
            .HasMaxLength(Member.MaxUsernameLength);
        builder.HasIndex(member => member.Username).IsUnique();

        builder.Property(member => member.Email)
            .HasColumnName("email")
            .HasMaxLength(Member.MaxEmailLength);
        builder.HasIndex(member => member.Email).IsUnique();

        builder.Property(member => member.PasswordHash)
            .HasColumnName("password_hash")
            .HasMaxLength(Pbkdf2PasswordHasher.HashSize);

        builder.Property(member => member.PasswordSalt)
            .HasColumnName("password_salt")
            .HasMaxLength(Pbkdf2PasswordHasher.SaltSize);

        builder.Property(member => member.AccessRole)
            .HasColumnName("access_role")
            .HasConversion<string>()
            .HasMaxLength(20)
            .IsRequired();

        builder.HasMany(member => member.Memberships)
            .WithOne()
            .HasForeignKey(GroupMembershipConfiguration.MemberIdColumn)
            .OnDelete(DeleteBehavior.Cascade);

        builder.Navigation(member => member.Memberships).UsePropertyAccessMode(PropertyAccessMode.Field);

        builder.Ignore(member => member.GroupIds);
    }
}
