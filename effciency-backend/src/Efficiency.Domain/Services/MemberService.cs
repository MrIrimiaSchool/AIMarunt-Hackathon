using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Exceptions;
using Efficiency.Domain.Repositories;

namespace Efficiency.Domain.Services;

public sealed class MemberService(IRepository<Member> members)
{
    public IReadOnlyList<Member> GetAll() => members.GetAll();

    public Member GetById(int id) =>
        members.GetById(id) ?? throw new NotFoundException("Member", id);

    public Member Create(string name, MemberType type)
    {
        var member = new Member(members.NextId(), name, type);
        members.Add(member);
        return member;
    }
}
