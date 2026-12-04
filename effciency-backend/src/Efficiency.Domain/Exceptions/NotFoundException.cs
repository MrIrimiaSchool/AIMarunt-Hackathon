namespace Efficiency.Domain.Exceptions;

public sealed class NotFoundException(string entityName, int id)
    : Exception($"{entityName} {id} was not found.");
