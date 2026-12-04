package com.example.efficiency.ui.common

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.efficiency.R
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.MemberType
import com.example.efficiency.data.remote.TaskPriority
import com.example.efficiency.data.remote.TaskStatus
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@StringRes
fun TaskStatus.labelRes(): Int = when (this) {
    TaskStatus.ToDo -> R.string.status_todo
    TaskStatus.InProgress -> R.string.status_in_progress
    TaskStatus.Done -> R.string.status_done
}

@StringRes
fun TaskPriority.labelRes(): Int = when (this) {
    TaskPriority.Low -> R.string.priority_low
    TaskPriority.Medium -> R.string.priority_medium
    TaskPriority.High -> R.string.priority_high
}

@StringRes
fun MemberType.labelRes(): Int = when (this) {
    MemberType.Human -> R.string.member_human
    MemberType.Agent -> R.string.member_agent
}

fun MemberType.icon(): ImageVector = when (this) {
    MemberType.Human -> Icons.Filled.Person
    MemberType.Agent -> Icons.Filled.SmartToy
}

private val createdAtFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

fun formatCreatedAt(isoDateTime: String): String =
    runCatching {
        OffsetDateTime.parse(isoDateTime)
            .atZoneSameInstant(ZoneId.systemDefault())
            .format(createdAtFormatter)
    }.getOrDefault(isoDateTime)

@StringRes
fun AccessRole.labelRes(): Int = when (this) {
    AccessRole.Owner -> R.string.role_owner
    AccessRole.Manager -> R.string.role_manager
    AccessRole.TeamLead -> R.string.role_team_lead
    AccessRole.Member -> R.string.role_member
}
