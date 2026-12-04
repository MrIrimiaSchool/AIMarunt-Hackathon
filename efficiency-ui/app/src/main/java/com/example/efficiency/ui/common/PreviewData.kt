package com.example.efficiency.ui.common

import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.GroupDto
import com.example.efficiency.data.remote.GroupRoleDto
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.MemberType
import com.example.efficiency.data.remote.TaskDelegationDto
import com.example.efficiency.data.remote.TaskDto
import com.example.efficiency.data.remote.TaskPriority
import com.example.efficiency.data.remote.TaskStatus

object PreviewData {
    val sales = GroupDto(id = 1, name = "Vânzări", description = "Echipa de vânzări.")
    val legal = GroupDto(id = 2, name = "Juridic", description = "Contracte și conformitate.")

    val groups = listOf(sales, legal)

    val owner = MemberDto(
        id = 1,
        name = "Owner",
        type = MemberType.Human,
        username = "owner",
        email = "owner@efficiency.dev",
        accessRole = AccessRole.Owner,
    )
    val ana = MemberDto(
        id = 2,
        name = "Ana Popescu",
        type = MemberType.Human,
        username = "ana",
        email = "ana@example.com",
        accessRole = AccessRole.Manager,
        groups = listOf(
            GroupRoleDto(sales.id, sales.name, AccessRole.Manager),
            GroupRoleDto(legal.id, legal.name, AccessRole.TeamLead),
        ),
    )
    val mihai = MemberDto(
        id = 3,
        name = "Mihai Ionescu",
        type = MemberType.Human,
        accessRole = AccessRole.TeamLead,
        groups = listOf(GroupRoleDto(sales.id, sales.name, AccessRole.TeamLead)),
    )
    val agent = MemberDto(
        id = 4,
        name = "Analist documente",
        type = MemberType.Agent,
        groups = listOf(GroupRoleDto(sales.id, sales.name, AccessRole.Member)),
    )

    val members = listOf(owner, ana, mihai, agent)

    val tasks = listOf(
        TaskDto(
            id = 1,
            title = "Raport lunar de vânzări",
            description = "Sumar pe regiuni pentru noiembrie.",
            priority = TaskPriority.High,
            status = TaskStatus.InProgress,
            group = sales,
            createdBy = owner,
            assignee = mihai,
            delegations = listOf(
                TaskDelegationDto(1, owner, ana, "2026-12-04T11:41:11+00:00"),
                TaskDelegationDto(2, ana, mihai, "2026-12-04T12:10:00+00:00"),
            ),
            remainingDelegations = 1,
            createdAt = "2026-12-04T11:41:11.54+00:00",
        ),
        TaskDto(
            id = 2,
            title = "Verificare contract furnizor",
            priority = TaskPriority.Medium,
            status = TaskStatus.ToDo,
            group = legal,
            createdBy = owner,
            remainingDelegations = 3,
            createdAt = "2026-12-03T09:15:00+00:00",
        ),
    )
}
