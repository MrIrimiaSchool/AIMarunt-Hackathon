package com.example.efficiency.ui.team

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.GroupDto
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.MemberType
import com.example.efficiency.data.repository.MemberRepository
import com.example.efficiency.data.session.SessionManager
import com.example.efficiency.data.session.canAddMembers
import com.example.efficiency.data.session.managedGroups
import com.example.efficiency.ui.common.DirectoryFilter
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

data class AddMemberForm(
    val groups: List<GroupDto>,
    val name: String = "",
    val type: MemberType = MemberType.Agent,
    val groupId: Int? = groups.singleOrNull()?.id,
    val role: AccessRole = AccessRole.Member,
    val isSaving: Boolean = false,
) {
    val roles: List<AccessRole>
        get() = if (type == MemberType.Agent) listOf(AccessRole.Member) else listOf(AccessRole.TeamLead, AccessRole.Member)

    val canAdd: Boolean get() = name.isNotBlank() && groupId != null && !isSaving
}

data class TeamUiState(
    val members: LoadState<List<MemberDto>> = LoadState.Loading,
    val addMemberForm: AddMemberForm? = null,
    val canAddMember: Boolean = false,
    val filter: DirectoryFilter = DirectoryFilter(),
)

class TeamViewModel(
    private val memberRepository: MemberRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TeamUiState(canAddMember = sessionManager.currentMember?.canAddMembers == true),
    )
    val uiState: StateFlow<TeamUiState> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    init {
        loadMembers()
    }

    fun onRetry() {
        _uiState.update { it.copy(members = LoadState.Loading) }
        loadMembers()
    }

    fun onQueryChange(query: String) = _uiState.update { it.copy(filter = it.filter.copy(query = query)) }

    fun onRoleFilterChange(role: AccessRole?) = _uiState.update { it.copy(filter = it.filter.copy(role = role)) }

    fun onAddMemberClick() {
        if (!_uiState.value.canAddMember) return
        val groups = sessionManager.currentMember?.managedGroups.orEmpty().map { GroupDto(it.groupId, it.groupName) }
        _uiState.update { it.copy(addMemberForm = AddMemberForm(groups = groups)) }
    }

    fun onAddMemberDismiss() {
        _uiState.update { it.copy(addMemberForm = null) }
    }

    fun onNameChange(name: String) = updateForm { it.copy(name = name.take(InputLimits.MEMBER_NAME)) }

    fun onTypeChange(type: MemberType) = updateForm { form ->
        form.copy(type = type).let { it.copy(role = if (it.role in it.roles) it.role else AccessRole.Member) }
    }

    fun onGroupChange(groupId: Int) = updateForm { it.copy(groupId = groupId) }

    fun onRoleChange(role: AccessRole) = updateForm { it.copy(role = role) }

    fun onConfirmAddMember() {
        val form = _uiState.value.addMemberForm ?: return
        val groupId = form.groupId
        if (!form.canAdd || groupId == null) return
        updateForm { it.copy(isSaving = true) }
        viewModelScope.launch {
            memberRepository.createMember(form.name.trim(), form.type, groupId, form.role)
                .onSuccess {
                    _uiState.update { it.copy(addMemberForm = null) }
                    loadMembers()
                }
                .onFailure { error ->
                    updateForm { it.copy(isSaving = false) }
                    _messages.send(error.message.orEmpty())
                }
        }
    }

    private fun updateForm(transform: (AddMemberForm) -> AddMemberForm) {
        _uiState.update { state ->
            state.addMemberForm?.let { state.copy(addMemberForm = transform(it)) } ?: state
        }
    }

    private fun loadMembers() {
        viewModelScope.launch {
            val hadData = _uiState.value.members is LoadState.Success
            memberRepository.getMembers()
                .onSuccess { members -> _uiState.update { it.copy(members = LoadState.Success(members)) } }
                .onFailure { error ->
                    val message = error.message.orEmpty()
                    if (hadData) {
                        _messages.send(message)
                    } else {
                        _uiState.update { it.copy(members = LoadState.Error(message)) }
                    }
                }
        }
    }
}
