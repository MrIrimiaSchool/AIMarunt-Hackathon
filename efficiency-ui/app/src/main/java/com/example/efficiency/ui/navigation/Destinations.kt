package com.example.efficiency.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object AuthGraph

@Serializable
data object MainGraph

@Serializable
data object LoginDestination

@Serializable
data object DashboardDestination

@Serializable
data object GroupsDestination

@Serializable
data object TasksDestination

@Serializable
data object TeamDestination

@Serializable
data object NotificationsDestination

@Serializable
data object CreateTaskDestination

@Serializable
data object CreateUserDestination

@Serializable
data class TaskDetailsDestination(val taskId: Int)

@Serializable
data class UserDetailsDestination(val memberId: Int)

@Serializable
data class GroupDetailsDestination(val groupId: Int)
