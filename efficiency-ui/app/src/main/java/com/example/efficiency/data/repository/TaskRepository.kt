package com.example.efficiency.data.repository

import com.example.efficiency.data.remote.AssignTaskRequest
import com.example.efficiency.data.remote.CreateTaskRequest
import com.example.efficiency.data.remote.EfficiencyApi
import com.example.efficiency.data.remote.ErrorMessageMapper
import com.example.efficiency.data.remote.TaskDto
import com.example.efficiency.data.remote.TaskPriority
import com.example.efficiency.data.remote.TaskStatus
import com.example.efficiency.data.remote.UpdateStatusRequest

class TaskRepository(
    private val api: EfficiencyApi,
    private val errors: ErrorMessageMapper,
) {

    suspend fun getTasks(status: TaskStatus? = null, groupId: Int? = null): Result<List<TaskDto>> =
        errors.safeApiCall { api.getTasks(status = status, groupId = groupId) }

    suspend fun getTask(id: Int): Result<TaskDto> =
        errors.safeApiCall { api.getTask(id) }

    suspend fun createTask(
        title: String,
        description: String?,
        priority: TaskPriority,
        groupId: Int,
        assigneeId: Int?,
    ): Result<TaskDto> =
        errors.safeApiCall { api.createTask(CreateTaskRequest(title, description, priority, groupId, assigneeId)) }

    suspend fun delegateTask(taskId: Int, memberId: Int): Result<TaskDto> =
        errors.safeApiCall { api.delegateTask(taskId, AssignTaskRequest(memberId)) }

    suspend fun updateStatus(taskId: Int, status: TaskStatus): Result<TaskDto> =
        errors.safeApiCall { api.updateStatus(taskId, UpdateStatusRequest(status)) }
}
