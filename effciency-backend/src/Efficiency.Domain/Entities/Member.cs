using System.Net.Mail;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;

namespace Efficiency.Domain.Entities;

/// <summary>
/// A member of the team: a human or an AI agent. Human members can have credentials (and then log in) and roles.
/// </summary>
public sealed class Member : IEntity
{
    public const int MaxNameLength = 100;
    public const int MinUsernameLength = 3;
    public const int MaxUsernameLength = 50;
    public const int MaxEmailLength = 256;

    private readonly List<Role> _roles = [];

    // Required by EF Core to materialize entities from the database.
    private Member()
    {
    }

    public Member(string name, MemberType type)
    {
        Name = Guard.RequiredText(name, nameof(Name), MaxNameLength);
        Type = type;
    }

    public int Id { get; private set; }
    public string Name { get; private set; } = string.Empty;
    public MemberType Type { get; private set; }

    public string? Username { get; private set; }
    public string? Email { get; private set; }
    public byte[]? PasswordHash { get; private set; }
    public byte[]? PasswordSalt { get; private set; }

    public IReadOnlyCollection<Role> Roles => _roles;

    public bool CanLogIn => Username is not null && PasswordHash is not null && PasswordSalt is not null;

    /// <summary>Creates a human member that can log in.</summary>
    public static Member Register(string name, string username, string email, HashedPassword password)
    {
        var member = new Member(name, MemberType.Human)
        {
            Username = NormalizeUsername(username),
            Email = NormalizeEmail(email)
        };
        member.SetPassword(password);
        return member;
    }

    public void SetPassword(HashedPassword password)
    {
        EnsureHuman("have a password");
        if (password.Hash is not { Length: > 0 } || password.Salt is not { Length: > 0 })
        {
            throw new DomainException("Password hash and salt are required.");
        }

        PasswordHash = password.Hash;
        PasswordSalt = password.Salt;
    }

    public void AssignRoles(IEnumerable<Role> roles)
    {
        EnsureHuman("have roles");
        _roles.Clear();
        _roles.AddRange(roles.DistinctBy(role => role.Name));
    }

    public bool HasRole(string roleName) => _roles.Any(role => role.Name == roleName);

    public IReadOnlyList<string> GetPermissions() =>
        _roles.SelectMany(role => role.Permissions).Distinct().Order().ToList();

    public static string NormalizeUsername(string? username)
    {
        var value = Guard.RequiredText(username, nameof(Username), MaxUsernameLength).ToLowerInvariant();
        if (value.Length < MinUsernameLength)
        {
            throw new DomainException($"{nameof(Username)} must be at least {MinUsernameLength} characters.");
        }

        return value;
    }

    public static string NormalizeEmail(string? email)
    {
        var value = Guard.RequiredText(email, nameof(Email), MaxEmailLength).ToLowerInvariant();
        if (!MailAddress.TryCreate(value, out var address) || address.Address != value)
        {
            throw new DomainException($"{nameof(Email)} is not a valid email address.");
        }

        return value;
    }

    private void EnsureHuman(string action)
    {
        if (Type != MemberType.Human)
        {
            throw new DomainException($"Only human members can {action}.");
        }
    }
}
