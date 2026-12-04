package com.example.efficiency.data.remote

import kotlinx.serialization.Serializable

@Serializable
enum class MemberType { Human, Agent }

@Serializable
enum class AccessRole { Member, TeamLead, Manager, Owner }

@Serializable
enum class TaskPriority { Low, Medium, High }

@Serializable
enum class TaskStatus {
    ToDo, InProgress, Done;

    val next: TaskStatus?
        get() = when (this) {
            ToDo -> InProgress
            InProgress -> Done
            Done -> null
        }
}

@Serializable
data class GroupDto(
    val id: Int,
    val name: String,
    val description: String = "",
)

@Serializable
data class GroupRoleDto(
    val groupId: Int,
    val groupName: String,
    val role: AccessRole,
)

@Serializable
data class MemberDto(
    val id: Int,
    val name: String,
    val type: MemberType,
    val username: String? = null,
    val email: String? = null,
    val accessRole: AccessRole = AccessRole.Member,
    val groups: List<GroupRoleDto> = emptyList(),
)

@Serializable
data class TaskDelegationDto(
    val step: Int,
    val from: MemberDto,
    val to: MemberDto,
    val delegatedAt: String,
)

@Serializable
data class TaskDto(
    val id: Int,
    val title: String,
    val description: String = "",
    val priority: TaskPriority,
    val status: TaskStatus,
    val group: GroupDto,
    val createdBy: MemberDto,
    val assignee: MemberDto? = null,
    val delegations: List<TaskDelegationDto> = emptyList(),
    val remainingDelegations: Int = 0,
    val createdAt: String,
)

@Serializable
data class HealthDto(val status: String)

@Serializable
enum class NotificationType { TaskCompleted, TaskAssigned }

/** One notification for the logged-in member; the app builds the sentence it shows from these fields. */
@Serializable
data class NotificationDto(
    val id: Int,
    val type: NotificationType = NotificationType.TaskCompleted,
    val taskId: Int,
    val taskTitle: String,
    val groupName: String,
    val actor: MemberDto,
    val createdAt: String,
    val isRead: Boolean,
)

@Serializable
data class UnreadCountDto(val count: Int)

@Serializable
data class CreateMemberRequest(
    val name: String,
    val type: MemberType,
    val groupId: Int,
    val role: AccessRole,
)

@Serializable
data class CreateUserRequest(
    val name: String,
    val username: String,
    val email: String,
    val password: String,
    val role: AccessRole,
    val groupId: Int?,
)

@Serializable
data class SetRoleRequest(val role: AccessRole)

@Serializable
data class GroupRequest(
    val name: String,
    val description: String?,
)

@Serializable
data class CreateTaskRequest(
    val title: String,
    val description: String?,
    val priority: TaskPriority,
    val groupId: Int,
    val assigneeId: Int? = null,
)

@Serializable
data class AssignTaskRequest(val memberId: Int)

@Serializable
data class UpdateStatusRequest(val status: TaskStatus)

@Serializable
data class ProblemDetailsDto(
    val title: String? = null,
    val status: Int? = null,
    val detail: String? = null,
    val errors: Map<String, List<String>>? = null,
)

@Serializable
data class LoginRequest(
    val username: String,
    val password: String,
)

@Serializable
data class AuthResponseDto(
    val accessToken: String,
    val tokenType: String,
    val expiresAt: String,
    val member: MemberDto,
)
