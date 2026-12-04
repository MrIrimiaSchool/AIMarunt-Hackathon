package com.example.efficiency.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.efficiency.MainActivity
import com.example.efficiency.R
import com.example.efficiency.data.remote.NotificationDto
import com.example.efficiency.data.remote.NotificationType
import java.time.OffsetDateTime

/** Shows the member's notifications in the phone's notification shade. */
class SystemNotifier(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)

    fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_TASKS_COMPLETED,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.notification_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun show(notification: NotificationDto) {
        if (!canPost()) return

        val title = context.getString(notification.titleRes())
        val text = context.getString(notification.messageRes(), notification.taskTitle, notification.actor.name)

        // The task title is confidential: on a locked screen only this neutral version is shown.
        val publicVersion = NotificationCompat.Builder(context, CHANNEL_TASKS_COMPLETED)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(context.getString(notification.hiddenTextRes()))
            .build()

        val built = NotificationCompat.Builder(context, CHANNEL_TASKS_COMPLETED)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setSubText(notification.groupName)
            .setWhen(epochMillis(notification.createdAt))
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .setContentIntent(openTaskIntent(notification))
            .setAutoCancel(true)
            .build()

        try {
            manager.notify(notification.id, built)
        } catch (_: SecurityException) {
            // The permission was revoked between the check and the call; the in-app list still has it.
        }
    }

    fun cancel(notificationId: Int) = manager.cancel(notificationId)

    fun cancelAll() = manager.cancelAll()

    private fun canPost(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun openTaskIntent(notification: NotificationDto): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_NOTIFICATION_ID, notification.id)
            .putExtra(EXTRA_TASK_ID, notification.taskId)
        return PendingIntent.getActivity(
            context,
            notification.id,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun epochMillis(isoDateTime: String): Long =
        runCatching { OffsetDateTime.parse(isoDateTime).toInstant().toEpochMilli() }
            .getOrDefault(System.currentTimeMillis())

    companion object {
        const val CHANNEL_TASKS_COMPLETED = "tasks_completed"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        const val EXTRA_TASK_ID = "task_id"
    }
}

@StringRes
fun NotificationDto.titleRes(): Int = when (type) {
    NotificationType.TaskCompleted -> R.string.notification_task_completed_title
    NotificationType.TaskAssigned -> R.string.notification_task_assigned_title
}

@StringRes
fun NotificationDto.messageRes(): Int = when (type) {
    NotificationType.TaskCompleted -> R.string.notification_task_completed
    NotificationType.TaskAssigned -> R.string.notification_task_assigned
}

@StringRes
private fun NotificationDto.hiddenTextRes(): Int = when (type) {
    NotificationType.TaskCompleted -> R.string.notification_hidden_text
    NotificationType.TaskAssigned -> R.string.notification_assigned_hidden_text
}
