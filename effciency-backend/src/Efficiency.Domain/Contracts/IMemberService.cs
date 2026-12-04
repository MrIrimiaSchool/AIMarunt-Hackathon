using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;

namespace Efficiency.Domain.Contracts;

public interface IMemberService
{
    Task<IReadOnlyList<Member>> GetAllAsync(CancellationToken cancellationToken = default);

    Task<Member> GetByIdAsync(int id, CancellationToken cancellationToken = default);

    /// <summary>Creates a member without credentials (e.g. an AI agent).</summary>
    Task<Member> CreateAsync(string name, MemberType type, CancellationToken cancellationToken = default);

    /// <summary>
    /// Creates a human member that can log in, with the default role.
    /// The password is stored only as a salted PBKDF2 hash.
    /// </summary>
    Task<Member> RegisterAsync(
        string name, string username, string email, string password, CancellationToken cancellationToken = default);

    /// <summary>Returns the member when the credentials match, otherwise <c>null</c>.</summary>
    Task<Member?> LoginAsync(Login login, CancellationToken cancellationToken = default);

    /// <summary>Replaces the member's roles.</summary>
    Task<Member> AssignRolesAsync(
        int memberId, IReadOnlyCollection<string> roleNames, CancellationToken cancellationToken = default);
}
