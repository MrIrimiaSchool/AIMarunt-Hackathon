package com.example.efficiency.ui.createtask

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.efficiency.data.remote.GroupDto
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.TaskPriority
import com.example.efficiency.data.repository.GroupRepository
import com.example.efficiency.data.repository.TaskRepository
import com.example.efficiency.data.session.SessionManager
import com.example.efficiency.data.session.canReceiveFrom
import com.example.efficiency.data.session.canCreateTasksIn
import com.example.efficiency.ui.common.InputLimits
import com.example.efficiency.ui.common.LoadState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreateTaskUiState(
    val title: String = "",
    val description: String = "",
    val priority: TaskPriority = TaskPriority.Medium,
    val groups: LoadState<List<GroupDto>> = LoadState.Loading,
    val groupId: Int? = null,
    val assignees: LoadState<List<MemberDto>> = LoadState.Success(emptyList()),
    val assigneeId: Int? = null,
    val isSaving: Boolean = false,
) {
    val canSave: Boolean get() = title.isNotBlank() && groupId != null && !isSaving
}

sealed interface CreateTaskEvent {
    data object Saved : CreateTaskEvent
    data class ShowMessage(val message: String) : CreateTaskEvent
}

class CreateTaskViewModel(
    private val taskRepository: TaskRepository,
    private val groupRepository: GroupRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateTaskUiState())
    val uiState: StateFlow<CreateTaskUiState> = _uiState.asStateFlow()

    private val _events = Channel<CreateTaskEvent>(Channel.BUFFERED)
    val events: Flow<CreateTaskEvent> = _events.receiveAsFlow()

    init {
        loadGroups()
    }

    fun onRetryGroups() = loadGroups()

    fun onTitleChange(title: String) {
        _uiState.update { it.copy(title = title.take(InputLimits.TASK_TITLE)) }
    }

    fun onDescriptionChange(description: String) {
        _uiState.update { it.copy(description = description.take(InputLimits.TASK_DESCRIPTION)) }
    }

    fun onPriorityChange(priority: TaskPriority) {
        _uiState.update { it.copy(priority = priority) }
    }

    fun onGroupChange(groupId: Int) {
        if (_uiState.value.groupId == groupId) return
        _uiState.update { it.copy(groupId = groupId, assigneeId = null) }
        loadAssignees(groupId)
    }

    fun onAssigneeChange(memberId: Int?) {
        _uiState.update { it.copy(assigneeId = memberId) }
    }

    fun onRetryAssignees() {
        _uiState.value.groupId?.let(::loadAssignees)
    }

    fun onSave() {
        val state = _uiState.value
        val groupId = state.groupId
        if (!state.canSave || groupId == null) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            taskRepository.createTask(
                title = state.title.trim(),
                description = state.description.trim().ifBlank { null },
                priority = state.priority,
                groupId = groupId,
                assigneeId = state.assigneeId,
            )
                .onSuccess { _events.send(CreateTaskEvent.Saved) }
                .onFailure { error ->
                    _uiState.update { it.copy(isSaving = false) }
                    _events.send(CreateTaskEvent.ShowMessage(error.message.orEmpty()))
                }
        }
    }

    private fun loadAssignees(groupId: Int) {
        val me = sessionManager.currentMember ?: return
        _uiState.update { it.copy(assignees = LoadState.Loading) }
        viewModelScope.launch {
            groupRepository.getGroupMembers(groupId)
                .onSuccess { members ->
                    if (_uiState.value.groupId != groupId) return@onSuccess
                    val candidates = members.filter { it.canReceiveFrom(me, groupId) }
                    _uiState.update { it.copy(assignees = LoadState.Success(candidates)) }
                }
                .onFailure { error -> _uiState.update { it.copy(assignees = LoadState.Error(error.message.orEmpty())) } }
        }
    }

    private fun loadGroups() {
        _uiState.update { it.copy(groups = LoadState.Loading) }
        viewModelScope.launch {
            val member = sessionManager.currentMember
            groupRepository.getGroups()
                .onSuccess { groups ->
                    val allowed = groups.filter { member?.canCreateTasksIn(it.id) == true }
                    _uiState.update { it.copy(groups = LoadState.Success(allowed)) }
                    if (_uiState.value.groupId == null) allowed.singleOrNull()?.let { onGroupChange(it.id) }
                }
                .onFailure { error -> _uiState.update { it.copy(groups = LoadState.Error(error.message.orEmpty())) } }
        }
    }
}
