package com.example.efficiency.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object AuthGraph

@Serializable
data object MainGraph

@Serializable
data object LoginDestination

@Serializable
data object RegisterDestination

@Serializable
data object TasksDestination

@Serializable
data object TeamDestination

@Serializable
data object NotificationsDestination

@Serializable
data object CreateTaskDestination

@Serializable
data class TaskDetailsDestination(val taskId: Int)
