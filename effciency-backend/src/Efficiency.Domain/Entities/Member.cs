using System.Net.Mail;
using Efficiency.Domain.Authorization;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;

namespace Efficiency.Domain.Entities;

/// <summary>
/// A member of the team: a human or an AI agent. Human members can have credentials (and then log in).
/// Every member has an organization-wide <see cref="AccessRole"/> and a group role in each group they belong to.
/// </summary>
public sealed class Member : IEntity
{
    public const int MaxNameLength = 100;
    public const int MinUsernameLength = 3;
    public const int MaxUsernameLength = 50;
    public const int MaxEmailLength = 256;

    private readonly List<GroupMembership> _memberships = [];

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

    public AccessRole AccessRole { get; private set; } = AccessRole.Member;

    public IReadOnlyCollection<GroupMembership> Memberships => _memberships;

    public bool IsOwner => AccessRole == AccessRole.Owner;

    public bool CanLogIn => Username is not null && PasswordHash is not null && PasswordSalt is not null;

    public IReadOnlyList<int> GroupIds => _memberships.Select(membership => membership.GroupId).ToList();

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
        if (Type != MemberType.Human)
        {
            throw new DomainException("Only human members can have a password.");
        }

        if (password.Hash is not { Length: > 0 } || password.Salt is not { Length: > 0 })
        {
            throw new DomainException("Password hash and salt are required.");
        }

        PasswordHash = password.Hash;
        PasswordSalt = password.Salt;
    }

    /// <summary>
    /// Sets the organization-wide role. Group roles above the new access role are lowered to it,
    /// because a group role is never higher than the access role.
    /// </summary>
    public void SetAccessRole(AccessRole role)
    {
        if (!Enum.IsDefined(role))
        {
            throw new DomainException($"Unknown access role: {role}.");
        }

        if (Type == MemberType.Agent && role != AccessRole.Member)
        {
            throw new DomainException("AI agents can only have the Member role.");
        }

        AccessRole = role;
        foreach (var membership in _memberships.Where(membership => membership.Role > role))
        {
            membership.Role = role;
        }
    }

    /// <summary>Adds the member to the group with <paramref name="role"/>, or changes their role there.</summary>
    public void SetGroupRole(Group group, AccessRole role)
    {
        if (!RoleRules.IsGroupRole(role))
        {
            throw new DomainException(
                $"A group role must be {AccessRole.Manager}, {AccessRole.TeamLead} or {AccessRole.Member}.");
        }

        if (role > AccessRole)
        {
            throw new DomainException($"{Name} has the access role {AccessRole}, so they cannot be {role} in a group.");
        }

        var membership = _memberships.FirstOrDefault(membership => membership.GroupId == group.Id);
        if (membership is null)
        {
            _memberships.Add(new GroupMembership(group, role));
        }
        else
        {
            membership.Role = role;
        }
    }

    public void LeaveGroup(int groupId)
    {
        var membership = _memberships.FirstOrDefault(membership => membership.GroupId == groupId)
            ?? throw new DomainException($"{Name} is not a member of group {groupId}.");
        _memberships.Remove(membership);
    }

    public bool BelongsTo(int groupId) => _memberships.Any(membership => membership.GroupId == groupId);

    /// <summary>The member's role in the group, or <c>null</c> when they are not in it.</summary>
    public AccessRole? GetGroupRole(int groupId) =>
        _memberships.FirstOrDefault(membership => membership.GroupId == groupId)?.Role;

    /// <summary>
    /// The rank used for decisions about a group: Owner in every group, otherwise the group role,
    /// or <c>null</c> when the member is not in the group.
    /// </summary>
    public AccessRole? RankIn(int groupId) => IsOwner ? AccessRole.Owner : GetGroupRole(groupId);

    /// <summary>
    /// The Owner sees everyone. Others see themselves and anyone who shares a group with them and holds the
    /// same or a lower role in that group: a Manager sees Managers and below, a TeamLead sees TeamLeads and below.
    /// </summary>
    public bool CanSee(Member other) =>
        IsOwner || other.Id == Id || (!other.IsOwner && other._memberships.Any(membership =>
            GetGroupRole(membership.GroupId) is { } ownRole && membership.Role <= ownRole));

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
}
