using System.Collections.Concurrent;
using Efficiency.Domain.Entities;
using Efficiency.Domain.Repositories;

namespace Efficiency.Infrastructure.Persistence;

public sealed class InMemoryRepository<T> : IRepository<T> where T : IEntity
{
    private readonly ConcurrentDictionary<int, T> _items = new();
    private int _lastId;

    public int NextId() => Interlocked.Increment(ref _lastId);

    public IReadOnlyList<T> GetAll() => _items.Values.OrderBy(item => item.Id).ToList();

    public T? GetById(int id) => _items.GetValueOrDefault(id);

    public void Add(T entity)
    {
        if (!_items.TryAdd(entity.Id, entity))
        {
            throw new InvalidOperationException($"{typeof(T).Name} {entity.Id} already exists.");
        }
    }

    public void Update(T entity) => _items[entity.Id] = entity;
}
