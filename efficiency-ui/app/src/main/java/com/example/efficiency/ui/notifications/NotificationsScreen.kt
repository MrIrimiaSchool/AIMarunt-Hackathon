package com.example.efficiency.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.efficiency.R
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.MemberType
import com.example.efficiency.data.remote.NotificationDto
import com.example.efficiency.data.remote.NotificationType
import com.example.efficiency.notifications.messageRes
import com.example.efficiency.ui.AppViewModelProvider
import com.example.efficiency.ui.common.ErrorContent
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.common.LoadingContent
import com.example.efficiency.ui.common.MessageContent
import com.example.efficiency.ui.common.formatCreatedAt
import com.example.efficiency.ui.theme.EfficiencyTheme

@Composable
fun NotificationsRoute(
    onOpenTask: (Int) -> Unit,
    viewModel: NotificationsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onScreenResumed() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    NotificationsScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onRefresh = viewModel::onRefresh,
        onRetry = viewModel::onRetry,
        onMarkAllAsRead = viewModel::onMarkAllAsRead,
        onNotificationClick = { notification ->
            viewModel.onNotificationClick(notification)
            onOpenTask(notification.taskId)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    state: NotificationsUiState,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onMarkAllAsRead: () -> Unit,
    onNotificationClick: (NotificationDto) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notifications_title)) },
                actions = {
                    if (state.hasUnread) {
                        IconButton(onClick = onMarkAllAsRead) {
                            Icon(Icons.Filled.DoneAll, contentDescription = stringResource(R.string.cd_mark_all_read))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (val notifications = state.notifications) {
                LoadState.Loading -> LoadingContent()
                is LoadState.Error -> ErrorContent(message = notifications.message, onRetry = onRetry)
                is LoadState.Success -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    NotificationList(notifications = notifications.data, onNotificationClick = onNotificationClick)
                }
            }
        }
    }
}

@Composable
private fun NotificationList(notifications: List<NotificationDto>, onNotificationClick: (NotificationDto) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (notifications.isEmpty()) {
            item { MessageContent(stringResource(R.string.notifications_empty), Modifier.fillParentMaxSize()) }
        }
        items(notifications, key = { it.id }) { notification ->
            NotificationCard(notification = notification, onClick = { onNotificationClick(notification) })
        }
    }
}

@Composable
private fun NotificationCard(notification: NotificationDto, onClick: () -> Unit) {
    val unreadDescription = stringResource(R.string.cd_unread)
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { if (!notification.isRead) contentDescription = unreadDescription },
        colors = if (notification.isRead) {
            CardDefaults.cardColors()
        } else {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        },
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = if (notification.type == NotificationType.TaskAssigned) Icons.Filled.AssignmentInd else Icons.Filled.TaskAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(notification.messageRes(), notification.taskTitle, notification.actor.name),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (notification.isRead) FontWeight.Normal else FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(
                        R.string.notification_meta,
                        notification.groupName,
                        formatCreatedAt(notification.createdAt),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!notification.isRead) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(10.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationsScreenPreview() {
    val actor = MemberDto(id = 2, name = "Radu Pop", type = MemberType.Human)
    EfficiencyTheme {
        NotificationsScreen(
            state = NotificationsUiState(
                notifications = LoadState.Success(
                    listOf(
                        NotificationDto(2, taskId = 7, taskTitle = "Analiză plăți client", groupName = "Vânzări",
                            actor = actor, createdAt = "2026-12-04T18:30:00Z", isRead = false),
                        NotificationDto(1, taskId = 3, taskTitle = "Raport lunar", groupName = "Vânzări",
                            actor = actor, createdAt = "2026-12-03T09:15:00Z", isRead = true),
                    ),
                ),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onRefresh = {},
            onRetry = {},
            onMarkAllAsRead = {},
            onNotificationClick = {},
        )
    }
}
