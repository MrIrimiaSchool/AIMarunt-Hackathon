package com.example.efficiency

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.efficiency.notifications.SystemNotifier
import com.example.efficiency.ui.navigation.EfficiencyApp
import com.example.efficiency.ui.theme.EfficiencyTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val permissionsRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}

    /** Task to open because the user tapped its system notification; cleared once it is shown. */
    private val taskToOpen = MutableStateFlow<Int?>(null)

    private val container get() = (application as EfficiencyApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestMissingPermissions()
        handleNotificationTap(intent)
        setContent {
            EfficiencyTheme {
                EfficiencyApp(
                    sessionManager = container.sessionManager,
                    unreadNotificationCount = container.notificationRepository.unreadCount,
                    taskToOpen = taskToOpen,
                    onTaskOpened = { taskToOpen.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationTap(intent)
    }

    private fun handleNotificationTap(intent: Intent?) {
        val taskId = intent?.getIntExtra(SystemNotifier.EXTRA_TASK_ID, -1)?.takeIf { it > 0 } ?: return
        val notificationId = intent.getIntExtra(SystemNotifier.EXTRA_NOTIFICATION_ID, -1)
        intent.removeExtra(SystemNotifier.EXTRA_TASK_ID) // so a screen rotation doesn't open it again
        taskToOpen.value = taskId
        if (notificationId > 0) {
            lifecycleScope.launch { container.notificationRepository.markAsRead(notificationId) }
        }
    }

    private fun requestMissingPermissions() {
        val wanted = buildList {
            // Android 17+ blocks connections to the backend on the local network (10.0.2.2) without this.
            if (Build.VERSION.SDK_INT >= 37) add(Manifest.permission.ACCESS_LOCAL_NETWORK)
            // Android 13+ only shows notifications (task completed) if the user allows it.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }

        if (wanted.isNotEmpty()) permissionsRequest.launch(wanted.toTypedArray())
    }
}
