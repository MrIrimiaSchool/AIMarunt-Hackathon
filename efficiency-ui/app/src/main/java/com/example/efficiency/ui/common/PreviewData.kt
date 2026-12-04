package com.example.efficiency.ui.common

import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.MemberType
import com.example.efficiency.data.remote.TaskDto
import com.example.efficiency.data.remote.TaskPriority
import com.example.efficiency.data.remote.TaskStatus

object PreviewData {
    val ana = MemberDto(id = 1, name = "Ana Popescu", type = MemberType.Human)
    val mihai = MemberDto(id = 2, name = "Mihai Ionescu", type = MemberType.Human)
    val agent = MemberDto(id = 3, name = "Asistent Cod", type = MemberType.Agent)

    val members = listOf(ana, mihai, agent)

    val tasks = listOf(
        TaskDto(
            id = 1,
            title = "Pregătește raportul lunar",
            description = "Include cifrele de vânzări și o scurtă analiză.",
            priority = TaskPriority.High,
            status = TaskStatus.InProgress,
            assignee = ana,
            createdAt = "2026-12-04T11:41:11.54+00:00",
        ),
        TaskDto(
            id = 2,
            title = "Generează testele pentru modulul de plăți",
            priority = TaskPriority.Medium,
            status = TaskStatus.ToDo,
            assignee = agent,
            createdAt = "2026-12-03T09:15:00+00:00",
        ),
        TaskDto(
            id = 3,
            title = "Actualizează documentația",
            priority = TaskPriority.Low,
            status = TaskStatus.ToDo,
            assignee = null,
            createdAt = "2026-12-02T16:00:00+00:00",
        ),
    )
}
