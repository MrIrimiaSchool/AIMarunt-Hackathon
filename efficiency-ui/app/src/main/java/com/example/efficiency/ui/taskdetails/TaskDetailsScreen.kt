package com.example.efficiency.ui.taskdetails

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
    val task = (state.task as? LoadState.Success)?.data
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (task != null) {
                        Text(
                            text = task.group.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
            )
        },
        bottomBar = {
            if (task != null) {
                ActionBar(
                    task = task,
                    isUpdating = state.isUpdating,
                    canDelegate = state.canDelegate,
                    canChangeStatus = state.canChangeStatus,
                    onAssignClick = onAssignClick,
                    onAdvanceStatus = onAdvanceStatus,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (val loaded = state.task) {
                LoadState.Loading -> LoadingContent()
                is LoadState.Error -> ErrorContent(message = loaded.message, onRetry = onRetry)
                is LoadState.Success -> TaskDetailsContent(
                    task = loaded.data,
                    people = state.people,
                    isUpdating = state.isUpdating,
                )
            }
        }
    }
}

@Composable
private fun TaskDetailsContent(task: TaskDto, people: Map<Int, MemberDto>, isUpdating: Boolean) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (isUpdating) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(text = task.title, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PriorityBadge(task.priority)
                StatusChip(task.status)
            }
            if (task.description.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(24.dp))
            StatusTrack(task.status)

            Spacer(Modifier.height(24.dp))
            FactsCard(task)

            Spacer(Modifier.height(28.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.section_chain),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                DelegationMeter(
                    used = task.delegations.size,
                    total = task.delegations.size + task.remainingDelegations,
                )
            }
            Spacer(Modifier.height(16.dp))
            DelegationTree(task = task, people = people)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FactsCard(task: TaskDto) {
    OutlinedCard(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        FactRow(Icons.Outlined.Groups, stringResource(R.string.section_group), task.group.name)
        HorizontalDivider(
            modifier = Modifier.padding(start = 52.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        FactRow(Icons.Outlined.Schedule, stringResource(R.string.section_created_at), formatCreatedAt(task.createdAt))
    }
}

@Composable
private fun FactRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ActionBar(
    task: TaskDto,
    isUpdating: Boolean,
    canDelegate: Boolean,
    canChangeStatus: Boolean,
    onAssignClick: () -> Unit,
    onAdvanceStatus: () -> Unit,
) {
    val showDelegate = canDelegate && task.status != TaskStatus.Done
    val showStatus = canChangeStatus && task.status != TaskStatus.Done
    if (task.status == TaskStatus.Done) {
        DoneBar()
        return
    }
    if (!showDelegate && !showStatus) return
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (showStatus && task.status == TaskStatus.ToDo && task.assignee == null) {
                Text(
                    text = stringResource(R.string.assign_before_start),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (showDelegate) {
                    OutlinedButton(
                        onClick = onAssignClick,
                        enabled = !isUpdating,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(if (task.assignee == null) R.string.assign else R.string.delegate))
                    }
                }
                if (showStatus) {
                    Button(
                        onClick = onAdvanceStatus,
                        enabled = !isUpdating && !(task.status == TaskStatus.ToDo && task.assignee == null),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            stringResource(
                                if (task.status == TaskStatus.ToDo) R.string.start_work else R.string.mark_done,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DoneBar() {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.task_done),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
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
