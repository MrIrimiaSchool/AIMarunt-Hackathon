using Efficiency.Domain.Enums;

namespace Efficiency.Api.Contracts.Tasks;

public sealed record ChangeStatusRequest(TaskItemStatus Status);
