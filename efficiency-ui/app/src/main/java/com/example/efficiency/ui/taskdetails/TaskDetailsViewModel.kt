package com.example.efficiency.ui.taskdetails

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.TaskDto
import com.example.efficiency.data.remote.TaskStatus
import com.example.efficiency.data.repository.MemberRepository
import com.example.efficiency.data.repository.TaskRepository
import com.example.efficiency.data.session.Permissions
import com.example.efficiency.data.session.SessionManager
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.navigation.TaskDetailsDestination
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskDetailsUiState(
    val task: LoadState<TaskDto> = LoadState.Loading,
    val isUpdating: Boolean = false,
    val isAssigneeSheetVisible: Boolean = false,
    val members: LoadState<List<MemberDto>> = LoadState.Loading,
    val canAssign: Boolean = false,
    val canChangeStatus: Boolean = false,
)

class TaskDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    private val taskRepository: TaskRepository,
    private val memberRepository: MemberRepository,
    sessionManager: SessionManager,
) : ViewModel() {

    private val taskId = savedStateHandle.toRoute<TaskDetailsDestination>().taskId

    private val _uiState = MutableStateFlow(
        TaskDetailsUiState(
            canAssign = sessionManager.can(Permissions.TASKS_ASSIGN),
            canChangeStatus = sessionManager.can(Permissions.TASKS_STATUS),
        ),
    )
    val uiState: StateFlow<TaskDetailsUiState> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    init {
        loadTask()
    }

    fun onRetry() {
        _uiState.update { it.copy(task = LoadState.Loading) }
        loadTask()
    }

    fun onAssignClick() {
        if (!_uiState.value.canAssign) return
        _uiState.update { it.copy(isAssigneeSheetVisible = true) }
        if (_uiState.value.members !is LoadState.Success) loadMembers()
    }

    fun onRetryMembers() = loadMembers()

    fun onAssigneeSheetDismissed() {
        _uiState.update { it.copy(isAssigneeSheetVisible = false) }
    }

    fun onMemberSelected(member: MemberDto) {
        _uiState.update { it.copy(isAssigneeSheetVisible = false) }
        val task = currentTask() ?: return
        if (task.assignee?.id == member.id) return
        runUpdate { taskRepository.assignTask(taskId, member.id) }
    }

    fun onAdvanceStatus() {
        if (!_uiState.value.canChangeStatus) return
        val task = currentTask() ?: return
        val next = task.status.next ?: return
        if (task.status == TaskStatus.ToDo && task.assignee == null) return
        runUpdate { taskRepository.updateStatus(taskId, next) }
    }

    private fun currentTask(): TaskDto? =
        (_uiState.value.task as? LoadState.Success)?.data?.takeIf { !_uiState.value.isUpdating }

    private fun runUpdate(action: suspend () -> Result<TaskDto>) {
        _uiState.update { it.copy(isUpdating = true) }
        viewModelScope.launch {
            action()
                .onSuccess { task ->
                    _uiState.update { it.copy(task = LoadState.Success(task), isUpdating = false) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isUpdating = false) }
                    _messages.send(error.message.orEmpty())
                }
        }
    }

    private fun loadTask() {
        viewModelScope.launch {
            taskRepository.getTask(taskId)
                .onSuccess { task -> _uiState.update { it.copy(task = LoadState.Success(task)) } }
                .onFailure { error -> _uiState.update { it.copy(task = LoadState.Error(error.message.orEmpty())) } }
        }
    }

    private fun loadMembers() {
        _uiState.update { it.copy(members = LoadState.Loading) }
        viewModelScope.launch {
            memberRepository.getMembers()
                .onSuccess { members -> _uiState.update { it.copy(members = LoadState.Success(members)) } }
                .onFailure { error -> _uiState.update { it.copy(members = LoadState.Error(error.message.orEmpty())) } }
        }
    }
}
