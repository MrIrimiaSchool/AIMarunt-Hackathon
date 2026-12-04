using Efficiency.Domain.Entities;
using Efficiency.Domain.Enums;
using Efficiency.Domain.Repositories;
using Microsoft.Extensions.DependencyInjection;

namespace Efficiency.Infrastructure.Persistence;

public static class SeedData
{
    public static void Apply(IServiceProvider services)
    {
        var members = services.GetRequiredService<IRepository<Member>>();
        var tasks = services.GetRequiredService<IRepository<TaskItem>>();
        var now = DateTimeOffset.UtcNow;

        var ana = AddMember(members, "Ana Popescu", MemberType.Human);
        AddMember(members, "Mihai Ionescu", MemberType.Human);
        var analyst = AddMember(members, "Analist documente", MemberType.Agent);
        AddMember(members, "Redactor rapoarte", MemberType.Agent);

        var report = new TaskItem(tasks.NextId(), "Raport lunar de vânzări", "Sumar pe regiuni pentru noiembrie.", TaskPriority.High, now);
        report.AssignTo(analyst);
        report.ChangeStatus(TaskItemStatus.InProgress);
        tasks.Add(report);

        var review = new TaskItem(tasks.NextId(), "Verificare contract furnizor", "Clauzele de confidențialitate.", TaskPriority.Medium, now);
        review.AssignTo(ana);
        tasks.Add(review);

        tasks.Add(new TaskItem(tasks.NextId(), "Pregătire prezentare client", null, TaskPriority.Low, now));
    }

    private static Member AddMember(IRepository<Member> members, string name, MemberType type)
    {
        var member = new Member(members.NextId(), name, type);
        members.Add(member);
        return member;
    }
}
