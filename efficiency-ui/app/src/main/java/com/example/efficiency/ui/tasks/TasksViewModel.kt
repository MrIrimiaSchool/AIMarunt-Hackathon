package com.example.efficiency.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.TaskDto
import com.example.efficiency.data.remote.TaskStatus
import com.example.efficiency.data.repository.AuthRepository
import com.example.efficiency.data.repository.TaskRepository
import com.example.efficiency.data.session.canCreateTasks
import com.example.efficiency.data.session.SessionManager
import com.example.efficiency.ui.common.LoadState
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TasksUiState(
    val filter: TaskStatus? = null,
    val tasks: LoadState<List<TaskDto>> = LoadState.Loading,
    val isRefreshing: Boolean = false,
    val canCreateTask: Boolean = false,
    val memberName: String = "",
    val memberRole: AccessRole? = null,
)

class TasksViewModel(
    private val taskRepository: TaskRepository,
    private val authRepository: AuthRepository,
    sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        sessionManager.currentMember.let { member ->
            TasksUiState(
                canCreateTask = member?.canCreateTasks == true,
                memberName = member?.name.orEmpty(),
                memberRole = member?.accessRole,
            )
        },
    )
    val uiState: StateFlow<TasksUiState> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    private var loadJob: Job? = null

    fun onScreenResumed() = load()

    fun onFilterSelected(filter: TaskStatus?) {
        if (filter == _uiState.value.filter) return
        _uiState.update { it.copy(filter = filter, tasks = LoadState.Loading) }
        load()
    }

    fun onRefresh() {
        _uiState.update { it.copy(isRefreshing = true) }
        load()
    }

    fun onRetry() {
        _uiState.update { it.copy(tasks = LoadState.Loading) }
        load()
    }

    fun onLogout() = authRepository.logout()

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val result = taskRepository.getTasks(_uiState.value.filter)
            val hadData = _uiState.value.tasks is LoadState.Success
            result
                .onSuccess { tasks ->
                    _uiState.update { it.copy(tasks = LoadState.Success(tasks), isRefreshing = false) }
                }
                .onFailure { error ->
                    val message = error.message.orEmpty()
                    if (hadData) {
                        _uiState.update { it.copy(isRefreshing = false) }
                        _messages.send(message)
                    } else {
                        _uiState.update { it.copy(tasks = LoadState.Error(message), isRefreshing = false) }
                    }
                }
        }
    }
}
