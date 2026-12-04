package com.example.efficiency.ui.owner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.CreateUserRequest
import com.example.efficiency.data.remote.GroupDto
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

data class CreateUserUiState(
    val name: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val role: AccessRole = AccessRole.Member,
    val groups: LoadState<List<GroupDto>> = LoadState.Loading,
    val groupId: Int? = null,
    val isSaving: Boolean = false,
) {
    val needsGroup: Boolean get() = role != AccessRole.Owner

    val isPasswordTooShort: Boolean get() = password.isNotEmpty() && password.length < InputLimits.PASSWORD_MIN

    val canSave: Boolean
        get() = name.isNotBlank() && username.trim().length >= InputLimits.USERNAME_MIN && email.isNotBlank() &&
            password.length >= InputLimits.PASSWORD_MIN && (!needsGroup || groupId != null) && !isSaving
}

sealed interface CreateUserEvent {
    data object Saved : CreateUserEvent
    data class ShowMessage(val message: String) : CreateUserEvent
}

class CreateUserViewModel(
    private val memberRepository: MemberRepository,
    private val groupRepository: GroupRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateUserUiState())
    val uiState: StateFlow<CreateUserUiState> = _uiState.asStateFlow()

    private val _events = Channel<CreateUserEvent>(Channel.BUFFERED)
    val events: Flow<CreateUserEvent> = _events.receiveAsFlow()

    init {
        loadGroups()
    }

    fun onRetryGroups() = loadGroups()

    fun onNameChange(name: String) = _uiState.update { it.copy(name = name.take(InputLimits.MEMBER_NAME)) }

    fun onUsernameChange(username: String) = _uiState.update { it.copy(username = username.take(InputLimits.USERNAME_MAX)) }

    fun onEmailChange(email: String) = _uiState.update { it.copy(email = email) }

    fun onPasswordChange(password: String) = _uiState.update { it.copy(password = password) }

    fun onTogglePasswordVisibility() = _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }

    fun onRoleChange(role: AccessRole) = _uiState.update { it.copy(role = role) }

    fun onGroupChange(groupId: Int) = _uiState.update { it.copy(groupId = groupId) }

    fun onSave() {
        val state = _uiState.value
        if (!state.canSave) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val request = CreateUserRequest(
                name = state.name.trim(),
                username = state.username.trim(),
                email = state.email.trim(),
                password = state.password,
                role = state.role,
                groupId = state.groupId.takeIf { state.needsGroup },
            )
            memberRepository.createUser(request)
                .onSuccess { _events.send(CreateUserEvent.Saved) }
                .onFailure { error ->
                    _uiState.update { it.copy(isSaving = false) }
                    _events.send(CreateUserEvent.ShowMessage(error.message.orEmpty()))
                }
        }
    }

    private fun loadGroups() {
        _uiState.update { it.copy(groups = LoadState.Loading) }
        viewModelScope.launch {
            groupRepository.getGroups()
                .onSuccess { groups ->
                    _uiState.update { state ->
                        state.copy(groups = LoadState.Success(groups), groupId = state.groupId ?: groups.singleOrNull()?.id)
                    }
                }
                .onFailure { error -> _uiState.update { it.copy(groups = LoadState.Error(error.message.orEmpty())) } }
        }
    }
}
