package com.example.efficiency.ui.owner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.repository.AuthRepository
import com.example.efficiency.data.repository.MemberRepository
import com.example.efficiency.ui.common.DirectoryFilter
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

data class DashboardUiState(
    val members: LoadState<List<MemberDto>> = LoadState.Loading,
    val isRefreshing: Boolean = false,
    val filter: DirectoryFilter = DirectoryFilter(),
)

class DashboardViewModel(
    private val memberRepository: MemberRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    private var loadJob: Job? = null

    fun onScreenResumed() = load()

    fun onRefresh() {
        _uiState.update { it.copy(isRefreshing = true) }
        load()
    }

    fun onRetry() {
        _uiState.update { it.copy(members = LoadState.Loading) }
        load()
    }

    fun onLogout() = authRepository.logout()

    fun onQueryChange(query: String) = _uiState.update { it.copy(filter = it.filter.copy(query = query)) }

    fun onRoleFilterChange(role: AccessRole?) = _uiState.update { it.copy(filter = it.filter.copy(role = role)) }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val hadData = _uiState.value.members is LoadState.Success
            memberRepository.getMembers()
                .onSuccess { members ->
                    _uiState.update { it.copy(members = LoadState.Success(members), isRefreshing = false) }
                }
                .onFailure { error ->
                    val message = error.message.orEmpty()
                    if (hadData) {
                        _uiState.update { it.copy(isRefreshing = false) }
                        _messages.send(message)
                    } else {
                        _uiState.update { it.copy(members = LoadState.Error(message), isRefreshing = false) }
                    }
                }
        }
    }
}
