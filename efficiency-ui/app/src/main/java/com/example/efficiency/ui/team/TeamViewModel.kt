package com.example.efficiency.ui.team

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.MemberType
import com.example.efficiency.data.repository.MemberRepository
import com.example.efficiency.data.session.Permissions
import com.example.efficiency.data.session.SessionManager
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
    val name: String = "",
    val type: MemberType = MemberType.Human,
    val isSaving: Boolean = false,
) {
    val canAdd: Boolean get() = name.isNotBlank() && !isSaving
}

data class TeamUiState(
    val members: LoadState<List<MemberDto>> = LoadState.Loading,
    val addMemberForm: AddMemberForm? = null,
    val canAddMember: Boolean = false,
)

class TeamViewModel(
    private val memberRepository: MemberRepository,
    sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TeamUiState(canAddMember = sessionManager.can(Permissions.MEMBERS_WRITE)),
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

    fun onAddMemberClick() {
        if (!_uiState.value.canAddMember) return
        _uiState.update { it.copy(addMemberForm = AddMemberForm()) }
    }

    fun onAddMemberDismiss() {
        _uiState.update { it.copy(addMemberForm = null) }
    }

    fun onNameChange(name: String) = updateForm { it.copy(name = name.take(InputLimits.MEMBER_NAME)) }

    fun onTypeChange(type: MemberType) = updateForm { it.copy(type = type) }

    fun onConfirmAddMember() {
        val form = _uiState.value.addMemberForm ?: return
        if (!form.canAdd) return
        updateForm { it.copy(isSaving = true) }
        viewModelScope.launch {
            memberRepository.createMember(form.name.trim(), form.type)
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
