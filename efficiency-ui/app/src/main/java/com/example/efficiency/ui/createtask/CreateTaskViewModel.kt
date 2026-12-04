package com.example.efficiency.ui.createtask

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.efficiency.data.remote.TaskPriority
import com.example.efficiency.data.repository.TaskRepository
import com.example.efficiency.ui.common.InputLimits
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
    val isSaving: Boolean = false,
) {
    val canSave: Boolean get() = title.isNotBlank() && !isSaving
}

sealed interface CreateTaskEvent {
    data object Saved : CreateTaskEvent
    data class ShowMessage(val message: String) : CreateTaskEvent
}

class CreateTaskViewModel(
    private val taskRepository: TaskRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateTaskUiState())
    val uiState: StateFlow<CreateTaskUiState> = _uiState.asStateFlow()

    private val _events = Channel<CreateTaskEvent>(Channel.BUFFERED)
    val events: Flow<CreateTaskEvent> = _events.receiveAsFlow()

    fun onTitleChange(title: String) {
        _uiState.update { it.copy(title = title.take(InputLimits.TASK_TITLE)) }
    }

    fun onDescriptionChange(description: String) {
        _uiState.update { it.copy(description = description.take(InputLimits.TASK_DESCRIPTION)) }
    }

    fun onPriorityChange(priority: TaskPriority) {
        _uiState.update { it.copy(priority = priority) }
    }

    fun onSave() {
        val state = _uiState.value
        if (!state.canSave) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            taskRepository.createTask(
                title = state.title.trim(),
                description = state.description.trim().ifBlank { null },
                priority = state.priority,
            )
                .onSuccess { _events.send(CreateTaskEvent.Saved) }
                .onFailure { error ->
                    _uiState.update { it.copy(isSaving = false) }
                    _events.send(CreateTaskEvent.ShowMessage(error.message.orEmpty()))
                }
        }
    }
}
