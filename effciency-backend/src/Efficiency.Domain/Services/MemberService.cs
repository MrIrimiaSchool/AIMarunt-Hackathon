using Efficiency.Domain.Authorization;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;
using Efficiency.Domain.Repositories;

namespace Efficiency.Domain.Services;

public sealed class MemberService(
    IMemberRepository members,
    IGroupRepository groups,
    IPasswordHasher passwordHasher) : IMemberService
{
    public const int MinPasswordLength = 8;
    public const int MaxPasswordLength = 128;

    public async Task<IReadOnlyList<Member>> GetAllAsync(int actorId, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        if (actor.IsOwner)
        {
            return await members.GetAllAsync(cancellationToken);
        }

        var visible = await members.GetInGroupsAsync(actor.GroupIds, cancellationToken);
        return visible.Any(member => member.Id == actor.Id) ? visible : [actor, .. visible];
    }

    public async Task<Member> GetByIdAsync(int actorId, int id, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        var member = await members.GetRequiredAsync(id, cancellationToken);
        return actor.CanSee(member)
            ? member
            : throw new ForbiddenException("You can only see the members of your own groups.");
    }

    public async Task<Member> CreateAsync(
        int actorId, string name, MemberType type, int groupId, AccessRole groupRole,
        CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        var group = await groups.GetByIdAsync(groupId, cancellationToken) ?? throw new NotFoundException("Group", groupId);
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
        var normalizedUsername = Member.NormalizeUsername(username);
        var normalizedEmail = Member.NormalizeEmail(email);
        ValidatePassword(password);

        if (await members.ExistsAsync(normalizedUsername, normalizedEmail, cancellationToken))
        {
            throw new ConflictException("A member with this username or email already exists.");
        }

        var member = Member.Register(name, normalizedUsername, normalizedEmail, passwordHasher.Hash(password));
        await members.AddAsync(member, cancellationToken);
        return member;
    }

    public async Task<Member?> LoginAsync(Login login, CancellationToken cancellationToken = default)
    {
        if (string.IsNullOrWhiteSpace(login.Username) || string.IsNullOrEmpty(login.Password))
        {
            return null;
        }

        var member = await members.GetByUsernameAsync(login.Username.Trim().ToLowerInvariant(), cancellationToken);
        if (member is not { CanLogIn: true })
        {
            // Spend the same time as a real check, so response timing does not reveal which usernames exist.
            passwordHasher.Hash(login.Password);
            return null;
        }

        return passwordHasher.Verify(login.Password, member.PasswordHash!, member.PasswordSalt!) ? member : null;
    }

    public async Task<Member> SetAccessRoleAsync(
        int actorId, int memberId, AccessRole role, CancellationToken cancellationToken = default)
    {
        var actor = await members.GetActorAsync(actorId, cancellationToken);
        if (!actor.IsOwner)
        {
            throw new ForbiddenException("Only the Owner can change access roles.");
        }

        var member = await members.GetRequiredAsync(memberId, cancellationToken);
        var losesOwner = member.IsOwner && role != AccessRole.Owner;
        if (losesOwner && await members.CountWithAccessRoleAsync(AccessRole.Owner, cancellationToken) <= 1)
        {
            throw new DomainException("The last Owner cannot lose the Owner role.");
        }

        member.SetAccessRole(role);
        await members.UpdateAsync(member, cancellationToken);
        return member;
    }

    private static void ValidatePassword(string? password)
    {
        if (string.IsNullOrEmpty(password) || password.Length < MinPasswordLength)
        {
            throw new DomainException($"Password must be at least {MinPasswordLength} characters.");
        }

        if (password.Length > MaxPasswordLength)
        {
            throw new DomainException($"Password must be at most {MaxPasswordLength} characters.");
        }
    }
}
