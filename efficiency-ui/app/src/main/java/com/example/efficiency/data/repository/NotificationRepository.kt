package com.example.efficiency.data.repository

import com.example.efficiency.data.remote.EfficiencyApi
import com.example.efficiency.data.remote.ErrorMessageMapper
import com.example.efficiency.data.remote.NotificationDto
import com.example.efficiency.data.session.SessionManager
import com.example.efficiency.notifications.SystemNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * The logged-in member's notifications. While someone is logged in it asks the backend every
 * [POLL_INTERVAL] how many notifications are unread; when that number goes up it loads the unread
 * ones and shows each new one as a system notification.
 */
class NotificationRepository(
    private val api: EfficiencyApi,
    private val errors: ErrorMessageMapper,
    private val sessionManager: SessionManager,
    private val systemNotifier: SystemNotifier,
    private val scope: CoroutineScope,
) {

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    /** Notifications already shown in the shade during this login, so none is shown twice. */
    private val shownIds = mutableSetOf<Int>()

    fun startPolling() {
        scope.launch {
            sessionManager.session
                .map { it?.member?.id }
                .distinctUntilChanged()
                .collectLatest { memberId ->
                    // A new login (or logout) starts from a clean slate, and the previous member's
                    // notifications must not stay visible on the phone for the next one.
                    _unreadCount.value = 0
                    shownIds.clear()
                    systemNotifier.cancelAll()
                    if (memberId == null) return@collectLatest
                    while (true) {
                        poll()
                        delay(POLL_INTERVAL)
                    }
                }
        }
    }

    suspend fun getNotifications(): Result<List<NotificationDto>> =
        errors.safeApiCall { api.getNotifications() }

    suspend fun markAsRead(notificationId: Int): Result<NotificationDto> =
        errors.safeApiCall { api.markNotificationAsRead(notificationId) }
            .onSuccess {
                systemNotifier.cancel(notificationId)
                refreshUnreadCount()
            }

    suspend fun markAllAsRead(): Result<Unit> =
        errors.safeApiCall { api.markAllNotificationsAsRead() }
            .onSuccess {
                systemNotifier.cancelAll()
                _unreadCount.value = 0
            }

    private suspend fun refreshUnreadCount() {
        errors.safeApiCall { api.getUnreadNotificationCount() }
            .onSuccess { _unreadCount.value = it.count }
    }

    private suspend fun poll() {
        // A failed poll (server down, expired token) is simply retried on the next tick.
        val count = errors.safeApiCall { api.getUnreadNotificationCount() }.getOrNull()?.count ?: return
        val previous = _unreadCount.value
        _unreadCount.value = count
        if (count > previous) showNewOnes()
    }

    private suspend fun showNewOnes() {
        val unread = errors.safeApiCall { api.getNotifications(unreadOnly = true) }.getOrNull() ?: return
        unread
            .filter { shownIds.add(it.id) }
            .sortedBy { it.id }
            .forEach(systemNotifier::show)
    }

    private companion object {
        val POLL_INTERVAL = 15.seconds
    }
}
