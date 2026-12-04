using Efficiency.Domain.Authorization;
using Efficiency.Domain.Contracts;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;
using Efficiency.Domain.Repositories;

namespace Efficiency.Domain.Services;

public sealed class MemberService(
    IMemberRepository members,
    IRoleRepository roles,
    IPasswordHasher passwordHasher) : IMemberService
{
    public const int MinPasswordLength = 8;
    public const int MaxPasswordLength = 128;

    public Task<IReadOnlyList<Member>> GetAllAsync(CancellationToken cancellationToken = default) =>
        members.GetAllAsync(cancellationToken);

    public async Task<Member> GetByIdAsync(int id, CancellationToken cancellationToken = default) =>
        await members.GetByIdAsync(id, cancellationToken) ?? throw new NotFoundException("Member", id);

    public async Task<Member> CreateAsync(string name, MemberType type, CancellationToken cancellationToken = default)
    {
        var member = new Member(name, type);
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
        member.AssignRoles(await GetRolesAsync([SystemRoles.Default], cancellationToken));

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

    public async Task<Member> AssignRolesAsync(
        int memberId, IReadOnlyCollection<string> roleNames, CancellationToken cancellationToken = default)
    {
        var member = await GetByIdAsync(memberId, cancellationToken);
        var newRoles = await GetRolesAsync(roleNames, cancellationToken);

        var losesAdmin = member.HasRole(SystemRoles.Admin) && newRoles.All(role => role.Name != SystemRoles.Admin);
        if (losesAdmin && await members.CountWithRoleAsync(SystemRoles.Admin, cancellationToken) <= 1)
        {
            throw new DomainException("The last Admin cannot lose the Admin role.");
        }

        member.AssignRoles(newRoles);
        await members.UpdateAsync(member, cancellationToken);
        return member;
    }

    private async Task<IReadOnlyList<Role>> GetRolesAsync(
        IReadOnlyCollection<string> roleNames, CancellationToken cancellationToken)
    {
        var found = await roles.GetByNamesAsync(roleNames, cancellationToken);
        var missing = roleNames.Except(found.Select(role => role.Name)).ToArray();
        if (missing.Length > 0)
        {
            throw new DomainException($"Unknown role(s): {string.Join(", ", missing)}.");
        }

        return found;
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
