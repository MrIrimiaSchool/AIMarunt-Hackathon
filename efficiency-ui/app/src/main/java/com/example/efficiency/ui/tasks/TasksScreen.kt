package com.example.efficiency.ui.tasks

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.efficiency.R
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.TaskDto
import com.example.efficiency.data.remote.TaskStatus
import com.example.efficiency.ui.AppViewModelProvider
import com.example.efficiency.ui.common.AssigneeLabel
import com.example.efficiency.ui.common.ThemeMenuButton
import com.example.efficiency.ui.common.ErrorContent
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.common.LoadingContent
import com.example.efficiency.ui.common.MessageContent
import com.example.efficiency.ui.common.PreviewData
import com.example.efficiency.ui.common.PriorityBadge
import com.example.efficiency.ui.common.StatusChip
import com.example.efficiency.ui.common.labelRes
import com.example.efficiency.ui.theme.EfficiencyTheme

@Composable
fun TasksRoute(
    onCreateTask: () -> Unit,
    onOpenTask: (Int) -> Unit,
    viewModel: TasksViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onScreenResumed() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    TasksScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onFilterSelected = viewModel::onFilterSelected,
        onRefresh = viewModel::onRefresh,
        onRetry = viewModel::onRetry,
        onCreateTask = onCreateTask,
        onOpenTask = onOpenTask,
        onLogout = viewModel::onLogout,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    state: TasksUiState,
    snackbarHostState: SnackbarHostState,
    onFilterSelected: (TaskStatus?) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onCreateTask: () -> Unit,
    onOpenTask: (Int) -> Unit,
    onLogout: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { TasksTitle(memberName = state.memberName, memberRole = state.memberRole) },
                actions = {
                    ThemeMenuButton()
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = stringResource(R.string.cd_logout))
                    }
                },
            )
        },
        floatingActionButton = {
            if (state.canCreateTask) {
                FloatingActionButton(onClick = onCreateTask) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add_task))
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            StatusFilterRow(selected = state.filter, onSelected = onFilterSelected)
            when (val tasks = state.tasks) {
                LoadState.Loading -> LoadingContent()
                is LoadState.Error -> ErrorContent(message = tasks.message, onRetry = onRetry)
                is LoadState.Success -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    TaskList(tasks = tasks.data, onOpenTask = onOpenTask)
                }
            }
        }
    }
}

@Composable
private fun TasksTitle(memberName: String, memberRole: AccessRole?) {
    Column {
        Text(stringResource(R.string.tasks_title))
        if (memberName.isNotEmpty()) {
            Text(
                text = if (memberRole == null) {
                    memberName
                } else {
                    stringResource(R.string.session_subtitle, memberName, stringResource(memberRole.labelRes()))
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private data class StatusFilter(val status: TaskStatus?, @param:StringRes val labelRes: Int)

private val statusFilters = listOf(
    StatusFilter(null, R.string.filter_all),
    StatusFilter(TaskStatus.ToDo, R.string.filter_todo),
    StatusFilter(TaskStatus.InProgress, R.string.filter_in_progress),
    StatusFilter(TaskStatus.Done, R.string.filter_done),
)

@Composable
private fun StatusFilterRow(selected: TaskStatus?, onSelected: (TaskStatus?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        statusFilters.forEach { filter ->
            FilterChip(
                selected = filter.status == selected,
                onClick = { onSelected(filter.status) },
                label = { Text(stringResource(filter.labelRes)) },
            )
        }
    }
}

@Composable
private fun TaskList(tasks: List<TaskDto>, onOpenTask: (Int) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (tasks.isEmpty()) {
            item { MessageContent(stringResource(R.string.tasks_empty), Modifier.fillParentMaxSize()) }
        }
        items(tasks, key = { it.id }) { task ->
            TaskCard(task = task, onClick = { onOpenTask(task.id) })
        }
    }
}

@Composable
private fun TaskCard(task: TaskDto, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = task.group.name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                PriorityBadge(task.priority)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusChip(task.status)
                Spacer(Modifier.weight(1f))
                AssigneeLabel(task.assignee)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TasksScreenPreview() {
    EfficiencyTheme {
        TasksScreen(
            state = TasksUiState(
                tasks = LoadState.Success(PreviewData.tasks),
                canCreateTask = true,
                memberName = "Owner",
                memberRole = AccessRole.Owner,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onFilterSelected = {},
            onRefresh = {},
            onRetry = {},
            onCreateTask = {},
            onOpenTask = {},
            onLogout = {},
        )
    }
}
