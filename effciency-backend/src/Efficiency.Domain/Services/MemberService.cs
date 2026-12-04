using Efficiency.Domain.Authorization;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;
using Efficiency.Domain.Repositories;
using Microsoft.Extensions.Logging;

namespace Efficiency.Domain.Services;

public sealed class MemberService(
    IMemberRepository members,
    IGroupRepository groups,
    IPasswordHasher passwordHasher,
    ILogger<MemberService> logger) : IMemberService
{
    public const int MinPasswordLength = 8;
    public const int MaxPasswordLength = 128;

    private readonly ILogger<MemberService> _logger = logger;

    public async Task<IReadOnlyList<Member>> GetAllAsync(int actorId, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        if (actor.IsOwner)
        {
            return await members.GetAllAsync(cancellationToken);
        }

        var visible = (await members.GetInGroupsAsync(actor.GroupIds, cancellationToken)).Where(actor.CanSee).ToList();
        return visible.Any(member => member.Id == actor.Id) ? visible : [actor, .. visible];
    }

    public async Task<Member> GetByIdAsync(int actorId, int id, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        var member = await members.GetRequiredAsync(id, cancellationToken);
        if (!actor.CanSee(member))
        {
            _logger.LogWarning("Member {ActorId} tried to see member {MemberId}, who is not in their groups.",
                actorId, id);
            throw new ForbiddenException("You can only see the members of your own groups.");
        }

        return member;
    }

    public async Task<Member> CreateAsync(
        int actorId, string name, MemberType type, int groupId, AccessRole groupRole,
        CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        var group = await groups.GetByIdAsync(groupId, cancellationToken);
        if (group is null)
        {
            _logger.LogWarning("Member {ActorId} tried to create a member in group {GroupId}, which was not found.",
                actorId, groupId);
            throw new NotFoundException("Group", groupId);
        }

        RoleRules.EnsureCanManageGroupMember(actor, groupId, currentRole: null, newRole: groupRole);

        var member = new Member(name, type);
        member.SetAccessRole(groupRole);
        member.SetGroupRole(group, groupRole);

        await members.AddAsync(member, cancellationToken);
        return member;
    }

    public async Task<Member> RegisterAsync(
        string name, string username, string email, string password, CancellationToken cancellationToken = default)
    {
        var member = await NewUserAsync(name, username, email, password, cancellationToken);
        await members.AddAsync(member, cancellationToken);
        return member;
    }

    public async Task<Member> CreateUserAsync(
        int actorId, string name, string username, string email, string password, AccessRole role, int? groupId,
        CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        if (!actor.IsOwner)
        {
            throw new ForbiddenException("Only the Owner can create users.");
        }

        Group? group = null;
        if (role != AccessRole.Owner)
        {
            if (groupId is null)
            {
                throw new DomainException("Choose a group: every member must be part of one.");
            }

            group = await groups.GetByIdAsync(groupId.Value, cancellationToken)
                ?? throw new NotFoundException("Group", groupId.Value);
        }

        var member = await NewUserAsync(name, username, email, password, cancellationToken);
        member.SetAccessRole(role);
        if (group is not null)
        {
            member.SetGroupRole(group, role > RoleRules.MaxGroupRole ? RoleRules.MaxGroupRole : role);
        }

        await members.AddAsync(member, cancellationToken);
        return member;
    }

    private async Task<Member> NewUserAsync(
        string name, string username, string email, string password, CancellationToken cancellationToken)
    {
        var normalizedUsername = Member.NormalizeUsername(username);
        var normalizedEmail = Member.NormalizeEmail(email);
        ValidatePassword(normalizedUsername, password);

        if (await members.ExistsAsync(normalizedUsername, normalizedEmail, cancellationToken))
        {
            _logger.LogWarning(
                "Registration as {Username} was refused: a member with this username or email already exists.",
                normalizedUsername);
            throw new ConflictException("A member with this username or email already exists.");
        }

        return Member.Register(name, normalizedUsername, normalizedEmail, passwordHasher.Hash(password));
    }

    public async Task<Member?> LoginAsync(Login login, CancellationToken cancellationToken = default)
    {
        if (string.IsNullOrWhiteSpace(login.Username) || string.IsNullOrEmpty(login.Password))
        {
            _logger.LogWarning("Login refused: the username or the password is missing.");
            return null;
        }

        var username = login.Username.Trim().ToLowerInvariant();
        var member = await members.GetByUsernameAsync(username, cancellationToken);
        if (member is not { CanLogIn: true })
        {
            // Spend the same time as a real check, so response timing does not reveal which usernames exist.
            passwordHasher.Hash(login.Password);
            _logger.LogWarning("Login as {Username} refused: no member with these credentials exists.", username);
            return null;
        }

        if (!passwordHasher.Verify(login.Password, member.PasswordHash!, member.PasswordSalt!))
        {
            _logger.LogWarning("Login as {Username} (member {MemberId}) refused: wrong password.", username, member.Id);
            return null;
        }

        return member;
    }

    public async Task<Member> SetAccessRoleAsync(
        int actorId, int memberId, AccessRole role, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        if (!actor.IsOwner)
        {
            _logger.LogWarning(
                "Member {ActorId}, who is not the Owner, tried to change the access role of member {MemberId} to {Role}.",
                actorId, memberId, role);
            throw new ForbiddenException("Only the Owner can change access roles.");
        }

        var member = await members.GetRequiredAsync(memberId, cancellationToken);
        var losesOwner = member.IsOwner && role != AccessRole.Owner;
        if (losesOwner && await members.CountWithAccessRoleAsync(AccessRole.Owner, cancellationToken) <= 1)
        {
            _logger.LogWarning(
                "Member {ActorId} tried to take the Owner role from member {MemberId}, the last Owner.",
                actorId, memberId);
            throw new DomainException("The last Owner cannot lose the Owner role.");
        }

        member.SetAccessRole(role);
        await members.UpdateAsync(member, cancellationToken);
        return member;
    }

    private void ValidatePassword(string username, string? password)
    {
        if (string.IsNullOrEmpty(password) || password.Length < MinPasswordLength)
        {
            _logger.LogWarning("Registration as {Username} was refused: the password is too short.", username);
            throw new DomainException($"Password must be at least {MinPasswordLength} characters.");
        }

        if (password.Length > MaxPasswordLength)
        {
            _logger.LogWarning("Registration as {Username} was refused: the password is too long.", username);
            throw new DomainException($"Password must be at most {MaxPasswordLength} characters.");
        }
    }
}
