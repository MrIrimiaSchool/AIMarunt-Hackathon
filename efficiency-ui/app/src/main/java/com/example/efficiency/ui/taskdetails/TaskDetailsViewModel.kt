package com.example.efficiency.ui.taskdetails

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.TaskDto
import com.example.efficiency.data.remote.TaskStatus
import com.example.efficiency.data.repository.GroupRepository
import com.example.efficiency.data.repository.MemberRepository
import com.example.efficiency.data.repository.TaskRepository
import com.example.efficiency.data.session.SessionManager
import com.example.efficiency.data.session.canChangeStatus
import com.example.efficiency.data.session.canDelegate
import com.example.efficiency.data.session.canReceiveFrom
import com.example.efficiency.data.session.rankIn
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
    val candidates: LoadState<List<MemberDto>> = LoadState.Loading,
    val canDelegate: Boolean = false,
    val canChangeStatus: Boolean = false,
    val people: Map<Int, MemberDto> = emptyMap(),
)

class TaskDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    private val taskRepository: TaskRepository,
    private val groupRepository: GroupRepository,
    private val memberRepository: MemberRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val taskId = savedStateHandle.toRoute<TaskDetailsDestination>().taskId

    private val _uiState = MutableStateFlow(TaskDetailsUiState())
    val uiState: StateFlow<TaskDetailsUiState> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    init {
        loadTask()
        loadPeople()
    }

    fun onRetry() {
        _uiState.update { it.copy(task = LoadState.Loading) }
        loadTask()
    }

    fun onAssignClick() {
        if (!_uiState.value.canDelegate) return
        _uiState.update { it.copy(isAssigneeSheetVisible = true) }
        loadCandidates()
    }

    fun onRetryMembers() = loadCandidates()

    fun onAssigneeSheetDismissed() {
        _uiState.update { it.copy(isAssigneeSheetVisible = false) }
    }

    fun onMemberSelected(member: MemberDto) {
        _uiState.update { it.copy(isAssigneeSheetVisible = false) }
        val task = currentTask() ?: return
        if (task.assignee?.id == member.id) return
        runUpdate { taskRepository.delegateTask(taskId, member.id) }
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

    private fun showTask(task: TaskDto) {
        _uiState.update { it.copy(task = LoadState.Success(task)) }
        refreshPermissions()
    }

    private fun refreshPermissions() {
        val member = sessionManager.currentMember
        _uiState.update { state ->
            val task = (state.task as? LoadState.Success)?.data ?: return@update state
            val holderRank = state.people[(task.assignee ?: task.createdBy).id]?.rankIn(task.group.id)
            state.copy(
                canDelegate = member?.canDelegate(task, holderRank) == true,
                canChangeStatus = member?.canChangeStatus(task) == true,
            )
        }
    }

    private fun runUpdate(action: suspend () -> Result<TaskDto>) {
        _uiState.update { it.copy(isUpdating = true) }
        viewModelScope.launch {
            action()
                .onSuccess(::showTask)
                .onFailure { error -> _messages.send(error.message.orEmpty()) }
            _uiState.update { it.copy(isUpdating = false) }
        }
    }

    private fun loadTask() {
        viewModelScope.launch {
            taskRepository.getTask(taskId)
                .onSuccess(::showTask)
                .onFailure { error -> _uiState.update { it.copy(task = LoadState.Error(error.message.orEmpty())) } }
        }
    }

    private fun loadPeople() {
        viewModelScope.launch {
            memberRepository.getMembers().onSuccess { members ->
                _uiState.update { state -> state.copy(people = members.associateBy { it.id }) }
                refreshPermissions()
            }
        }
    }

    private fun loadCandidates() {
        val task = (_uiState.value.task as? LoadState.Success)?.data ?: return
        val me = sessionManager.currentMember ?: return
        _uiState.update { it.copy(candidates = LoadState.Loading) }
        viewModelScope.launch {
            groupRepository.getGroupMembers(task.group.id)
                .onSuccess { members ->
                    val candidates = members.filter { it.canReceiveFrom(me, task.group.id) }
                    _uiState.update { it.copy(candidates = LoadState.Success(candidates)) }
                }
                .onFailure { error -> _uiState.update { it.copy(candidates = LoadState.Error(error.message.orEmpty())) } }
        }
    }
}
