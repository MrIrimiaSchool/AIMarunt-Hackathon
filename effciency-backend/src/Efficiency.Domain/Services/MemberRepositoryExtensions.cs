using Efficiency.Domain.Entities;
using Efficiency.Domain.Exceptions;
using Efficiency.Domain.Repositories;

namespace Efficiency.Domain.Services;

internal static class MemberRepositoryExtensions
{
    /// <summary>Loads the member making the request, with their groups.</summary>
    public static async Task<Member> GetActorAsync(
        this IMemberRepository members, int actorId, CancellationToken cancellationToken) =>
        await members.GetByIdAsync(actorId, cancellationToken)
        ?? throw new ForbiddenException("Your account no longer exists.");

    public static async Task<Member> GetRequiredAsync(
        this IMemberRepository members, int memberId, CancellationToken cancellationToken) =>
        await members.GetByIdAsync(memberId, cancellationToken) ?? throw new NotFoundException("Member", memberId);
}
