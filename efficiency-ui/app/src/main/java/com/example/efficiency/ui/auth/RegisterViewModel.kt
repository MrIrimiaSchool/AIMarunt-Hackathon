package com.example.efficiency.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.efficiency.data.repository.AuthRepository
import com.example.efficiency.ui.common.InputLimits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val name: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
) {
    val isPasswordTooShort: Boolean get() = password.isNotEmpty() && password.length < InputLimits.PASSWORD_MIN

    val canSubmit: Boolean
        get() = name.isNotBlank() && username.isNotBlank() && email.isNotBlank() &&
            password.length >= InputLimits.PASSWORD_MIN && !isLoading
}

class RegisterViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNameChange(name: String) = updateField { it.copy(name = name.take(InputLimits.MEMBER_NAME)) }

    fun onUsernameChange(username: String) = updateField { it.copy(username = username) }

    fun onEmailChange(email: String) = updateField { it.copy(email = email) }

    fun onPasswordChange(password: String) = updateField { it.copy(password = password) }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onRegister() {
        val state = _uiState.value
        if (!state.canSubmit) return
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            authRepository.register(
                name = state.name.trim(),
                username = state.username.trim(),
                email = state.email.trim(),
                password = state.password,
            )
                .onSuccess { _uiState.update { it.copy(isLoading = false) } }
                .onFailure { error -> _uiState.update { it.copy(isLoading = false, error = error.message) } }
        }
    }

    private fun updateField(transform: (RegisterUiState) -> RegisterUiState) {
        _uiState.update { transform(it).copy(error = null) }
    }
}
