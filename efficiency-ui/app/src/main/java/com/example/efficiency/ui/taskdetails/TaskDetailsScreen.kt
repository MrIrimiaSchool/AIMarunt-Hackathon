package com.example.efficiency.ui.taskdetails

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.efficiency.R
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.TaskDto
import com.example.efficiency.data.remote.TaskStatus
import com.example.efficiency.data.session.groupRole
import com.example.efficiency.ui.AppViewModelProvider
import com.example.efficiency.ui.common.AssigneeLabel
import com.example.efficiency.ui.common.ErrorContent
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.common.LoadingContent
import com.example.efficiency.ui.common.MemberListItem
import com.example.efficiency.ui.common.MessageContent
import com.example.efficiency.ui.common.PreviewData
import com.example.efficiency.ui.common.PriorityBadge
import com.example.efficiency.ui.common.StatusChip
import com.example.efficiency.ui.common.formatCreatedAt
import com.example.efficiency.ui.common.groupedMembers
import com.example.efficiency.ui.common.labelRes
import com.example.efficiency.ui.theme.EfficiencyTheme

@Composable
fun TaskDetailsRoute(
    onBack: () -> Unit,
    viewModel: TaskDetailsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    TaskDetailsScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onRetry = viewModel::onRetry,
        onAssignClick = viewModel::onAssignClick,
        onAdvanceStatus = viewModel::onAdvanceStatus,
    )

    if (state.isAssigneeSheetVisible) {
        val currentAssigneeId = (state.task as? LoadState.Success)?.data?.assignee?.id
        AssigneeSheet(
            members = state.candidates,
            groupId = (state.task as? LoadState.Success)?.data?.group?.id,
            currentAssigneeId = currentAssigneeId,
            onMemberSelected = viewModel::onMemberSelected,
            onRetry = viewModel::onRetryMembers,
            onDismiss = viewModel::onAssigneeSheetDismissed,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailsScreen(
    state: TaskDetailsUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAssignClick: () -> Unit,
    onAdvanceStatus: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.task_details_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (val task = state.task) {
                LoadState.Loading -> LoadingContent()
                is LoadState.Error -> ErrorContent(message = task.message, onRetry = onRetry)
                is LoadState.Success -> TaskDetailsContent(
                    task = task.data,
                    isUpdating = state.isUpdating,
                    canDelegate = state.canDelegate,
                    canChangeStatus = state.canChangeStatus,
                    onAssignClick = onAssignClick,
                    onAdvanceStatus = onAdvanceStatus,
                )
            }
        }
    }
}

@Composable
private fun TaskDetailsContent(
    task: TaskDto,
    isUpdating: Boolean,
    canDelegate: Boolean,
    canChangeStatus: Boolean,
    onAssignClick: () -> Unit,
    onAdvanceStatus: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (isUpdating) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(text = task.title, style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PriorityBadge(task.priority)
                StatusChip(task.status)
            }
            if (task.description.isNotBlank()) {
                DetailSection(title = stringResource(R.string.section_description)) {
                    Text(task.description, style = MaterialTheme.typography.bodyLarge)
                }
            }
            DetailSection(title = stringResource(R.string.section_group)) {
                Text(task.group.name, style = MaterialTheme.typography.bodyLarge)
            }
            DetailSection(title = stringResource(R.string.section_created_by)) {
                AssigneeLabel(task.createdBy)
            }
            DetailSection(title = stringResource(R.string.section_created_at)) {
                Text(formatCreatedAt(task.createdAt), style = MaterialTheme.typography.bodyLarge)
            }
            AssigneeSection(task = task, isUpdating = isUpdating, canDelegate = canDelegate, onAssignClick = onAssignClick)
            DelegationsSection(task)
            StatusAction(
                task = task,
                isUpdating = isUpdating,
                canChangeStatus = canChangeStatus,
                onAdvanceStatus = onAdvanceStatus,
            )
        }
    }
}

@Composable
private fun DetailSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun AssigneeSection(
    task: TaskDto,
    isUpdating: Boolean,
    canDelegate: Boolean,
    onAssignClick: () -> Unit,
) {
    DetailSection(title = stringResource(R.string.section_assignee)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AssigneeLabel(task.assignee, Modifier.weight(1f))
            if (canDelegate && task.status != TaskStatus.Done) {
                OutlinedButton(onClick = onAssignClick, enabled = !isUpdating) {
                    Text(stringResource(if (task.assignee == null) R.string.assign else R.string.delegate))
                }
            }
        }
    }
}

@Composable
private fun DelegationsSection(task: TaskDto) {
    DetailSection(title = stringResource(R.string.section_delegations)) {
        task.delegations.forEach { delegation ->
            Text(
                text = stringResource(R.string.delegation_step, delegation.step, delegation.from.name, delegation.to.name),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Text(
            text = stringResource(R.string.delegations_remaining, task.remainingDelegations),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StatusAction(
    task: TaskDto,
    isUpdating: Boolean,
    canChangeStatus: Boolean,
    onAdvanceStatus: () -> Unit,
) {
    if (!canChangeStatus && task.status != TaskStatus.Done) return
    when (task.status) {
        TaskStatus.ToDo -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onAdvanceStatus,
                enabled = task.assignee != null && !isUpdating,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.start_work))
            }
            if (task.assignee == null) {
                Text(
                    text = stringResource(R.string.assign_before_start),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        TaskStatus.InProgress -> Button(
            onClick = onAdvanceStatus,
            enabled = !isUpdating,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.mark_done))
        }

        TaskStatus.Done -> Text(
            text = stringResource(R.string.task_done),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssigneeSheet(
    members: LoadState<List<MemberDto>>,
    groupId: Int?,
    currentAssigneeId: Int?,
    onMemberSelected: (MemberDto) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.choose_assignee),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp)) {
            when (members) {
                LoadState.Loading -> LoadingContent(Modifier.heightIn(max = 200.dp))
                is LoadState.Error -> ErrorContent(members.message, onRetry, Modifier.heightIn(max = 240.dp))
                is LoadState.Success -> if (members.data.isEmpty()) {
                    MessageContent(stringResource(R.string.delegate_none), Modifier.heightIn(max = 200.dp))
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                        groupedMembers(members.data) { member ->
                            MemberListItem(
                                member = member,
                                isSelected = member.id == currentAssigneeId,
                                supportingText = groupId
                                    ?.let { id -> member.groupRole(id) }
                                    ?.let { stringResource(it.labelRes()) },
                                modifier = Modifier.clickable { onMemberSelected(member) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TaskDetailsScreenPreview() {
    EfficiencyTheme {
        TaskDetailsScreen(
            state = TaskDetailsUiState(
                task = LoadState.Success(PreviewData.tasks.first()),
                canDelegate = true,
                canChangeStatus = true,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onRetry = {},
            onAssignClick = {},
            onAdvanceStatus = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TaskDetailsUnassignedPreview() {
    EfficiencyTheme {
        TaskDetailsScreen(
            state = TaskDetailsUiState(
                task = LoadState.Success(PreviewData.tasks.last()),
                canChangeStatus = true,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onRetry = {},
            onAssignClick = {},
            onAdvanceStatus = {},
        )
    }
}
