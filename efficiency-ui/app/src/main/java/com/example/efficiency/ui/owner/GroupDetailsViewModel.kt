package com.example.efficiency.ui.owner

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.efficiency.data.remote.GroupDto
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.TaskStatus
import com.example.efficiency.data.repository.GroupRepository
import com.example.efficiency.data.repository.TaskRepository
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.navigation.GroupDetailsDestination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GroupDetails(val group: GroupDto, val members: List<MemberDto>, val activeTasks: Int?)

data class GroupDetailsUiState(
    val details: LoadState<GroupDetails> = LoadState.Loading,
)

class GroupDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    private val groupRepository: GroupRepository,
    private val taskRepository: TaskRepository,
) : ViewModel() {

    val groupId = savedStateHandle.toRoute<GroupDetailsDestination>().groupId

    private val _uiState = MutableStateFlow(GroupDetailsUiState())
    val uiState: StateFlow<GroupDetailsUiState> = _uiState.asStateFlow()

    fun onScreenResumed() = load()

    fun onRetry() {
        _uiState.update { it.copy(details = LoadState.Loading) }
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val result = groupRepository.getGroup(groupId).mapCatching { group ->
                val activeTasks = taskRepository.getTasks(groupId = groupId).getOrNull()
                    ?.count { it.status != TaskStatus.Done }
                GroupDetails(group, groupRepository.getGroupMembers(groupId).getOrThrow(), activeTasks)
            }
            result
                .onSuccess { details -> _uiState.update { it.copy(details = LoadState.Success(details)) } }
                .onFailure { error ->
                    if (_uiState.value.details !is LoadState.Success) {
                        _uiState.update { it.copy(details = LoadState.Error(error.message.orEmpty())) }
                    }
                }
        }
    }
}
