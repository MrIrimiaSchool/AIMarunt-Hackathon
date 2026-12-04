using Efficiency.Domain.Authorization;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;

namespace Efficiency.Domain.Entities;

/// <summary>
/// A task of a group. It is handed down the hierarchy (Owner → Manager → TeamLead → Member) by delegation:
/// each hand-off goes to a strictly lower role in the group, at most <see cref="RoleRules.MaxDelegations"/> times.
/// </summary>
public sealed class TaskItem : IEntity
{
    public const int MaxTitleLength = 200;
    public const int MaxDescriptionLength = 4000;

    private readonly List<TaskDelegation> _delegations = [];

    // Required by EF Core to materialize entities from the database.
    private TaskItem()
    {
    }

    public TaskItem(
        string title, string? description, TaskPriority priority, Group group, Member createdBy,
        DateTimeOffset createdAt)
    {
        Title = Guard.RequiredText(title, nameof(Title), MaxTitleLength);
        Description = Guard.OptionalText(description, nameof(Description), MaxDescriptionLength);
        Priority = priority;
        Group = group;
        CreatedBy = createdBy;
        CreatedAt = createdAt;
    }

    public int Id { get; private set; }
    public string Title { get; private set; } = string.Empty;
    public string Description { get; private set; } = string.Empty;
    public TaskPriority Priority { get; private set; }
    public TaskItemStatus Status { get; private set; } = TaskItemStatus.ToDo;
    public Group Group { get; private set; } = null!;
    public Member CreatedBy { get; private set; } = null!;
    public Member? Assignee { get; private set; }
    public DateTimeOffset CreatedAt { get; private set; }

    public IReadOnlyCollection<TaskDelegation> Delegations => _delegations;

    public int RemainingDelegations => RoleRules.MaxDelegations - _delegations.Count;

    /// <summary>Who holds the task now: the assignee, or the creator while it is unassigned.</summary>
    public Member Holder => Assignee ?? CreatedBy;

    /// <summary>
    /// Hands the task from <paramref name="from"/> to <paramref name="to"/>, who must be in the task's group with a
    /// lower role than <paramref name="from"/>. <paramref name="from"/> is the holder, the Owner, or a member of the
    /// group whose role there is higher than the holder's. Nobody delegates sideways.
    /// </summary>
    public void DelegateTo(Member from, Member to, DateTimeOffset delegatedAt)
    {
        if (Status == TaskItemStatus.Done)
        {
            throw new DomainException("A completed task cannot be delegated.");
        }

        var fromRank = from.RankIn(Group.Id)
            ?? throw new ForbiddenException("You can only delegate tasks of your own group.");

        var holderRank = Holder.RankIn(Group.Id) ?? AccessRole.Member;
        if (from.Id != Holder.Id && fromRank <= holderRank)
        {
            throw new ForbiddenException("You can only delegate tasks held by a lower role than yours.");
        }

        if (fromRank < RoleRules.MinTaskDelegatorRole)
        {
            throw new ForbiddenException("Members cannot delegate tasks.");
        }

        if (_delegations.Count >= RoleRules.MaxDelegations)
        {
            throw new DomainException(
                $"This task was already delegated {RoleRules.MaxDelegations} times, the maximum.");
        }

        var toRank = to.RankIn(Group.Id)
            ?? throw new DomainException($"{to.Name} is not a member of the group '{Group.Name}'.");
        if (toRank >= fromRank)
        {
            throw new DomainException(
                $"Tasks can only be delegated downwards: {to.Name} is {toRank}, you are {fromRank}.");
        }

        _delegations.Add(new TaskDelegation(_delegations.Count + 1, from, to, delegatedAt));
        Assignee = to;
    }

    /// <summary>
    /// Everyone who took part in the task: its creator, every member in the delegation chain and the current
    /// assignee, each once.
    /// </summary>
    public IReadOnlyList<Member> GetParticipants() =>
        new[] { CreatedBy }
            .Concat(_delegations.SelectMany(delegation => new[] { delegation.From, delegation.To }))
            .Concat(Assignee is null ? [] : [Assignee])
            .DistinctBy(member => member.Id)
            .ToList();

    /// <summary>
    /// The Owner sees every task. Everyone sees the tasks they created, hold or took part in delegating.
    /// Other members of the task's group see it when its holder has the same or a lower role there than they do.
    /// </summary>
    public bool IsVisibleTo(Member member)
    {
        if (member.IsOwner || member.Id == Holder.Id || member.Id == CreatedBy.Id ||
            _delegations.Any(delegation => delegation.From.Id == member.Id || delegation.To.Id == member.Id))
        {
            return true;
        }

        var ownRole = member.GetGroupRole(Group.Id);
        return ownRole is not null && (Holder.RankIn(Group.Id) ?? AccessRole.Member) <= ownRole;
    }

    /// <summary>The holder, anyone who handed the task down and the Owner can update its status.</summary>
    public bool CanChangeStatus(Member member) =>
        member.IsOwner
        || member.Id == Holder.Id
        || member.Id == CreatedBy.Id
        || _delegations.Any(delegation => delegation.From.Id == member.Id);

    public void ChangeStatus(TaskItemStatus newStatus)
    {
        if (newStatus != TaskItemStatus.ToDo && Assignee is null)
        {
            throw new DomainException("Assign the task to someone before starting it.");
        }

        Status = newStatus;
    }
}
