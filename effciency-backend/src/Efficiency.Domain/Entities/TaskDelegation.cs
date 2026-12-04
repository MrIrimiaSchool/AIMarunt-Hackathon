namespace Efficiency.Domain.Entities;

/// <summary>One hand-off of a task, always from a higher role to a lower one.</summary>
public sealed class TaskDelegation
{
    // Required by EF Core to materialize entities from the database.
    private TaskDelegation()
    {
    }

    internal TaskDelegation(int step, Member from, Member to, DateTimeOffset delegatedAt)
    {
        Step = step;
        From = from;
        To = to;
        DelegatedAt = delegatedAt;
    }

    /// <summary>1 for the first assignment, up to <see cref="Authorization.RoleRules.MaxDelegations"/>.</summary>
    public int Step { get; private set; }
    public Member From { get; private set; } = null!;
    public Member To { get; private set; } = null!;
    public DateTimeOffset DelegatedAt { get; private set; }
}
