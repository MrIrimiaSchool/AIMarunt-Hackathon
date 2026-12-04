using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Domain.Contracts;

/// <summary>
/// Member operations. <c>actorId</c> is the member making the request; every rule of the role hierarchy is
/// checked against them.
/// </summary>
public interface IMemberService
{
    /// <summary>The Owner sees every member; others see themselves and the members of their groups.</summary>
    Task<IReadOnlyList<Member>> GetAllAsync(int actorId, CancellationToken cancellationToken = default);

    Task<Member> GetByIdAsync(int actorId, int id, CancellationToken cancellationToken = default);

    /// <summary>
    /// Creates a member without credentials (e.g. an AI agent) directly in a group. The Owner can add to any
    /// group; a group's Manager only to their group and only with a lower role.
    /// </summary>
    Task<Member> CreateAsync(
        int actorId, string name, MemberType type, int groupId, AccessRole groupRole,
        CancellationToken cancellationToken = default);

    /// <summary>
    /// Creates a human member that can log in, with the Member access role and no group yet: the Owner
    /// or a group's Manager adds them to a group. The password is stored only as a salted PBKDF2 hash.
    /// </summary>
    Task<Member> RegisterAsync(
        string name, string username, string email, string password, CancellationToken cancellationToken = default);

    /// <summary>Returns the member when the credentials match, otherwise <c>null</c>.</summary>
    Task<Member?> LoginAsync(Login login, CancellationToken cancellationToken = default);

    /// <summary>Changes a member's organization-wide role. Only the Owner can do it.</summary>
    Task<Member> SetAccessRoleAsync(
        int actorId, int memberId, AccessRole role, CancellationToken cancellationToken = default);
}
