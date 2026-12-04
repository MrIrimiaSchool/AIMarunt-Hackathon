package com.example.efficiency.ui.owner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.efficiency.data.remote.GroupDto
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.repository.GroupRepository
import com.example.efficiency.data.repository.MemberRepository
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

data class CreateGroupForm(
    val name: String = "",
    val description: String = "",
    val isSaving: Boolean = false,
) {
    val canSave: Boolean get() = name.isNotBlank() && !isSaving
}

data class GroupSummary(val group: GroupDto, val members: List<MemberDto>)

data class GroupsUiState(
    val groups: LoadState<List<GroupSummary>> = LoadState.Loading,
    val totalMembers: Int = 0,
    val query: String = "",
    val createForm: CreateGroupForm? = null,
) {
    val visibleGroups: List<GroupSummary>
        get() {
            val all = (groups as? LoadState.Success)?.data.orEmpty()
            val text = query.trim()
            return if (text.isEmpty()) {
                all
            } else {
                all.filter {
                    it.group.name.contains(text, ignoreCase = true) ||
                        it.group.description.contains(text, ignoreCase = true)
                }
            }
        }
}

class GroupsViewModel(
    private val groupRepository: GroupRepository,
    private val memberRepository: MemberRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GroupsUiState())
    val uiState: StateFlow<GroupsUiState> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    fun onScreenResumed() = load()

    fun onRetry() {
        _uiState.update { it.copy(groups = LoadState.Loading) }
        load()
    }

    fun onQueryChange(query: String) = _uiState.update { it.copy(query = query) }

    fun onCreateClick() = _uiState.update { it.copy(createForm = CreateGroupForm()) }

    fun onCreateDismiss() = _uiState.update { it.copy(createForm = null) }

    fun onNameChange(name: String) = updateForm { it.copy(name = name.take(InputLimits.GROUP_NAME)) }

    fun onDescriptionChange(description: String) =
        updateForm { it.copy(description = description.take(InputLimits.GROUP_DESCRIPTION)) }

    fun onConfirmCreate() {
        val form = _uiState.value.createForm ?: return
        if (!form.canSave) return
        updateForm { it.copy(isSaving = true) }
        viewModelScope.launch {
            groupRepository.createGroup(form.name.trim(), form.description.trim().ifBlank { null })
                .onSuccess {
                    _uiState.update { it.copy(createForm = null) }
                    load()
                }
                .onFailure { error ->
                    updateForm { it.copy(isSaving = false) }
                    _messages.send(error.message.orEmpty())
                }
        }
    }

    private fun updateForm(transform: (CreateGroupForm) -> CreateGroupForm) {
        _uiState.update { state -> state.createForm?.let { state.copy(createForm = transform(it)) } ?: state }
    }

    private fun load() {
        viewModelScope.launch {
            val hadData = _uiState.value.groups is LoadState.Success
            groupRepository.getGroups()
                .mapCatching { groups -> groups to memberRepository.getMembers().getOrThrow() }
                .onSuccess { (groups, members) ->
                    val summaries = groups.map { group ->
                        GroupSummary(group, members.filter { member -> member.groups.any { it.groupId == group.id } })
                    }
                    val totalMembers = members.count { it.groups.isNotEmpty() }
                    _uiState.update { it.copy(groups = LoadState.Success(summaries), totalMembers = totalMembers) }
                }
                .onFailure { error ->
                    if (hadData) {
                        _messages.send(error.message.orEmpty())
                    } else {
                        _uiState.update { it.copy(groups = LoadState.Error(error.message.orEmpty())) }
                    }
                }
        }
    }
}
