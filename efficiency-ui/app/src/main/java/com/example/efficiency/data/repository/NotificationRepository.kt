package com.example.efficiency.data.repository

import android.util.Log
import com.example.efficiency.data.remote.EfficiencyApi
import com.example.efficiency.data.remote.ErrorMessageMapper
import com.example.efficiency.data.remote.NotificationDto
import com.example.efficiency.data.session.SessionManager
import com.example.efficiency.notifications.SystemNotifier
import com.google.gson.JsonObject
import com.microsoft.signalr.HubConnectionBuilder
import io.reactivex.rxjava3.core.Single
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private const val TAG = "Notifications"

/**
 * The logged-in member's notifications. While someone is logged in the app keeps a SignalR connection to
 * the backend, which pushes each notification the moment it is created; the app shows it as a system
 * notification. If the connection drops it reconnects, and after every (re)connect it loads the unread
 * notifications so nothing created while offline is missed.
 */
class NotificationRepository(
    private val api: EfficiencyApi,
    private val errors: ErrorMessageMapper,
    private val sessionManager: SessionManager,
    private val systemNotifier: SystemNotifier,
    private val json: Json,
    private val hubUrl: String,
    private val scope: CoroutineScope,
) {

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    /** Notifications already shown in the shade during this login, so none is shown twice. */
    private val shownIds = mutableSetOf<Int>()

    /** What the connection reports; handled one at a time, in order, by a single coroutine. */
    private sealed interface HubEvent {
        data object Connected : HubEvent
        data class Pushed(val payload: String) : HubEvent
    }

    fun start() {
        scope.launch {
            sessionManager.session
                .map { it?.accessToken }
                .distinctUntilChanged()
                .collectLatest { token ->
                    // A new login (or logout) starts from a clean slate, and the previous member's
                    // notifications must not stay visible on the phone for the next one.
                    _unreadCount.value = 0
                    shownIds.clear()
                    systemNotifier.cancelAll()
                    if (token != null) stayConnected(token)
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

    /** Keeps one connection open for this login until logout (which cancels this coroutine). */
    private suspend fun stayConnected(token: String) = coroutineScope {
        // Created per login: events from an old connection can never reach the next member's session.
        val events = Channel<HubEvent>(Channel.UNLIMITED)
        launch { for (event in events) handle(event) }

        var retryDelay = MIN_RETRY_DELAY
        while (true) {
            val connection = HubConnectionBuilder.create(hubUrl)
                // Sent as "Authorization: Bearer ..." on the negotiate request and the WebSocket upgrade.
                .withAccessTokenProvider(Single.just(token))
                .build()
            val closed = CompletableDeferred<Unit>()
            connection.onClosed { closed.complete(Unit) }
            connection.on(
                NOTIFICATION_RECEIVED,
                { payload: JsonObject -> events.trySend(HubEvent.Pushed(payload.toString())) },
                JsonObject::class.java,
            )

            try {
                runInterruptible(Dispatchers.IO) { connection.start().blockingAwait() }
                retryDelay = MIN_RETRY_DELAY
                events.trySend(HubEvent.Connected)
                closed.await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Notification connection failed; retrying in $retryDelay", e)
            } finally {
                withContext(NonCancellable + Dispatchers.IO) {
                    runCatching { connection.stop().blockingAwait() }
                }
            }

            delay(retryDelay)
            retryDelay = (retryDelay * 2).coerceAtMost(MAX_RETRY_DELAY)
        }
    }

    private suspend fun handle(event: HubEvent) {
        when (event) {
            // Catch up on anything created while the app was not connected.
            HubEvent.Connected -> errors.safeApiCall { api.getNotifications(unreadOnly = true) }
                .onSuccess { unread -> unread.sortedBy { it.id }.forEach(::showOnce) }
            is HubEvent.Pushed -> runCatching { json.decodeFromString<NotificationDto>(event.payload) }
                .onSuccess(::showOnce)
                .onFailure { Log.w(TAG, "Unreadable notification from the server", it) }
        }
        refreshUnreadCount()
    }

    private fun showOnce(notification: NotificationDto) {
        if (!notification.isRead && shownIds.add(notification.id)) systemNotifier.show(notification)
    }

    private suspend fun refreshUnreadCount() {
        errors.safeApiCall { api.getUnreadNotificationCount() }
            .onSuccess { _unreadCount.value = it.count }
    }

    private companion object {
        /** Client method the backend calls (NotificationsHub.NotificationReceived). */
        const val NOTIFICATION_RECEIVED = "NotificationReceived"
        val MIN_RETRY_DELAY: Duration = 2.seconds
        val MAX_RETRY_DELAY: Duration = 60.seconds
    }
}
