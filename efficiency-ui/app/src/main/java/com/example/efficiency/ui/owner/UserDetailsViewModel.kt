package com.example.efficiency.ui.owner

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.GroupDto
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.MemberType
import com.example.efficiency.data.repository.GroupRepository
import com.example.efficiency.data.repository.MemberRepository
import com.example.efficiency.data.session.SessionManager
import com.example.efficiency.data.session.cappedToGroupRole
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.navigation.UserDetailsDestination
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UserDetailsUiState(
    val member: LoadState<MemberDto> = LoadState.Loading,
    val allGroups: List<GroupDto> = emptyList(),
    val isSelf: Boolean = false,
    val isUpdating: Boolean = false,
    val isGroupPickerVisible: Boolean = false,
) {
    val accessRoles: List<AccessRole>
        get() = when ((member as? LoadState.Success)?.data?.type) {
            MemberType.Agent -> listOf(AccessRole.Member)
            else -> AccessRole.entries.reversed()
        }

    fun groupRolesFor(member: MemberDto): List<AccessRole> =
        AccessRole.entries.reversed().filter { it <= member.accessRole.cappedToGroupRole() }

    fun groupsToJoin(member: MemberDto): List<GroupDto> =
        allGroups.filter { group -> member.groups.none { it.groupId == group.id } }
}

class UserDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    private val memberRepository: MemberRepository,
    private val groupRepository: GroupRepository,
    sessionManager: SessionManager,
) : ViewModel() {

    private val memberId = savedStateHandle.toRoute<UserDetailsDestination>().memberId

    private val _uiState = MutableStateFlow(
        UserDetailsUiState(isSelf = sessionManager.currentMember?.id == memberId),
    )
    val uiState: StateFlow<UserDetailsUiState> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    init {
        load()
    }

    fun onRetry() {
        _uiState.update { it.copy(member = LoadState.Loading) }
        load()
    }

    fun onAccessRoleChange(role: AccessRole) {
        val member = currentMember() ?: return
        if (_uiState.value.isSelf || member.accessRole == role) return
        runUpdate { memberRepository.setAccessRole(memberId, role) }
    }

    fun onGroupRoleChange(groupId: Int, role: AccessRole) {
        val member = currentMember() ?: return
        if (member.groups.any { it.groupId == groupId && it.role == role }) return
        runUpdate { groupRepository.setMemberRole(groupId, memberId, role) }
    }

    fun onRemoveFromGroup(groupId: Int) {
        currentMember() ?: return
        runUpdate {
            groupRepository.removeMember(groupId, memberId).mapCatching { memberRepository.getMember(memberId).getOrThrow() }
        }
    }

    fun onAddToGroupClick() = _uiState.update { it.copy(isGroupPickerVisible = true) }

    fun onGroupPickerDismiss() = _uiState.update { it.copy(isGroupPickerVisible = false) }

    fun onAddToGroup(groupId: Int) {
        val member = currentMember() ?: return
        _uiState.update { it.copy(isGroupPickerVisible = false) }
        runUpdate { groupRepository.setMemberRole(groupId, memberId, member.accessRole.cappedToGroupRole()) }
    }

    private fun currentMember(): MemberDto? =
        (_uiState.value.member as? LoadState.Success)?.data?.takeIf { !_uiState.value.isUpdating }

    private fun runUpdate(action: suspend () -> Result<MemberDto>) {
        _uiState.update { it.copy(isUpdating = true) }
        viewModelScope.launch {
            action()
                .onSuccess { member -> _uiState.update { it.copy(member = LoadState.Success(member)) } }
                .onFailure { error -> _messages.send(error.message.orEmpty()) }
            _uiState.update { it.copy(isUpdating = false) }
        }
    }

    private fun load() {
        viewModelScope.launch {
            groupRepository.getGroups().onSuccess { groups -> _uiState.update { it.copy(allGroups = groups) } }
            memberRepository.getMember(memberId)
                .onSuccess { member -> _uiState.update { it.copy(member = LoadState.Success(member)) } }
                .onFailure { error -> _uiState.update { it.copy(member = LoadState.Error(error.message.orEmpty())) } }
        }
    }
}
