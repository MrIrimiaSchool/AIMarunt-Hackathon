using Efficiency.Domain.Entities;

namespace Efficiency.Domain.Repositories;

public interface IRepository<T> where T : IEntity
{
    int NextId();
    IReadOnlyList<T> GetAll();
    T? GetById(int id);
    void Add(T entity);
    void Update(T entity);
}
