package com.example.efficiency.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.efficiency.data.remote.NotificationDto
import com.example.efficiency.data.repository.NotificationRepository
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

data class NotificationsUiState(
    val notifications: LoadState<List<NotificationDto>> = LoadState.Loading,
    val isRefreshing: Boolean = false,
) {
    val hasUnread: Boolean
        get() = (notifications as? LoadState.Success)?.data?.any { !it.isRead } == true
}

class NotificationsViewModel(
    private val notificationRepository: NotificationRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        // While the screen is open, a notification found by the background polling shows up here too.
        viewModelScope.launch {
            var lastCount = notificationRepository.unreadCount.value
            notificationRepository.unreadCount.collect { count ->
                if (count > lastCount) load()
                lastCount = count
            }
        }
    }

    fun onScreenResumed() = load()

    fun onRefresh() {
        _uiState.update { it.copy(isRefreshing = true) }
        load()
    }

    fun onRetry() {
        _uiState.update { it.copy(notifications = LoadState.Loading) }
        load()
    }

    /** Marks the notification as read; the screen then opens its task. */
    fun onNotificationClick(notification: NotificationDto) {
        if (notification.isRead) return
        replace(notification.copy(isRead = true))
        viewModelScope.launch {
            notificationRepository.markAsRead(notification.id)
                .onFailure { error ->
                    replace(notification)
                    _messages.send(error.message.orEmpty())
                }
        }
    }

    fun onMarkAllAsRead() {
        viewModelScope.launch {
            notificationRepository.markAllAsRead()
                .onSuccess { load() }
                .onFailure { error -> _messages.send(error.message.orEmpty()) }
        }
    }

    private fun replace(notification: NotificationDto) {
        _uiState.update { state ->
            val current = state.notifications as? LoadState.Success ?: return@update state
            state.copy(
                notifications = LoadState.Success(
                    current.data.map { if (it.id == notification.id) notification else it },
                ),
            )
        }
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val hadData = _uiState.value.notifications is LoadState.Success
            notificationRepository.getNotifications()
                .onSuccess { list ->
                    _uiState.update { it.copy(notifications = LoadState.Success(list), isRefreshing = false) }
                }
                .onFailure { error ->
                    val message = error.message.orEmpty()
                    if (hadData) {
                        _uiState.update { it.copy(isRefreshing = false) }
                        _messages.send(message)
                    } else {
                        _uiState.update { it.copy(notifications = LoadState.Error(message), isRefreshing = false) }
                    }
                }
        }
    }
}
