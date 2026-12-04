package com.example.efficiency.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object TasksDestination

@Serializable
data object TeamDestination

@Serializable
data object CreateTaskDestination

@Serializable
data class TaskDetailsDestination(val taskId: Int)
