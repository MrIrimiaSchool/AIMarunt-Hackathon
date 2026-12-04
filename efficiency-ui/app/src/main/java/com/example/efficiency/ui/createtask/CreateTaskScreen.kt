package com.example.efficiency.ui.createtask

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.efficiency.data.remote.TaskPriority
import com.example.efficiency.ui.AppViewModelProvider
import com.example.efficiency.ui.common.ButtonProgress
import com.example.efficiency.ui.common.CharacterCounter
import com.example.efficiency.ui.common.ChoiceChipsRow
import com.example.efficiency.ui.common.FieldLabel
import com.example.efficiency.ui.common.GroupChips
import com.example.efficiency.ui.common.HintText
import com.example.efficiency.ui.common.InputLimits
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.common.PreviewData
import com.example.efficiency.ui.common.labelRes
import com.example.efficiency.ui.theme.EfficiencyTheme

@Composable
fun CreateTaskRoute(
    onBack: () -> Unit,
    viewModel: CreateTaskViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                CreateTaskEvent.Saved -> onBack()
                is CreateTaskEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    CreateTaskScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onTitleChange = viewModel::onTitleChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onPriorityChange = viewModel::onPriorityChange,
        onGroupChange = viewModel::onGroupChange,
        onRetryGroups = viewModel::onRetryGroups,
        onAssigneeChange = viewModel::onAssigneeChange,
        onRetryAssignees = viewModel::onRetryAssignees,
        onSave = viewModel::onSave,
        onBack = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTaskScreen(
    state: CreateTaskUiState,
    snackbarHostState: SnackbarHostState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPriorityChange: (TaskPriority) -> Unit,
    onGroupChange: (Int) -> Unit,
    onRetryGroups: () -> Unit,
    onAssigneeChange: (Int?) -> Unit,
    onRetryAssignees: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.create_task_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = state.title,
                onValueChange = onTitleChange,
                label = { Text(stringResource(R.string.field_title)) },
                supportingText = { CharacterCounter(state.title.length, InputLimits.TASK_TITLE) },
                singleLine = true,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                label = { Text(stringResource(R.string.field_description)) },
                supportingText = { CharacterCounter(state.description.length, InputLimits.TASK_DESCRIPTION) },
                minLines = 4,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
            GroupSelector(state = state, onGroupChange = onGroupChange, onRetry = onRetryGroups)
            if (state.groupId != null) {
                AssigneeSelector(state = state, onAssigneeChange = onAssigneeChange, onRetry = onRetryAssignees)
            }
            PrioritySelector(selected = state.priority, onSelected = onPriorityChange)
            Button(
                onClick = onSave,
                enabled = state.canSave,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.isSaving) ButtonProgress() else Text(stringResource(R.string.save))
            }
        }
    }
}

@Composable
private fun GroupSelector(state: CreateTaskUiState, onGroupChange: (Int) -> Unit, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel(stringResource(R.string.field_group))
        when (val groups = state.groups) {
            LoadState.Loading -> ButtonProgress()
            is LoadState.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(groups.message, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
            is LoadState.Success -> if (groups.data.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_groups_to_create),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                GroupChips(
                    groups = groups.data,
                    selectedId = state.groupId,
                    onSelected = onGroupChange,
                    enabled = !state.isSaving,
                )
            }
        }
    }
}

@Composable
private fun AssigneeSelector(state: CreateTaskUiState, onAssigneeChange: (Int?) -> Unit, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel(stringResource(R.string.field_assignee))
        when (val assignees = state.assignees) {
            LoadState.Loading -> ButtonProgress()
            is LoadState.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(assignees.message, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
            is LoadState.Success -> {
                val unassigned = stringResource(R.string.unassigned)
                ChoiceChipsRow(
                    options = listOf<MemberDto?>(null) + assignees.data,
                    selected = assignees.data.firstOrNull { it.id == state.assigneeId },
                    onSelected = { member -> onAssigneeChange(member?.id) },
                    label = { member -> member?.name ?: unassigned },
                    enabled = !state.isSaving,
                )
                if (assignees.data.isEmpty()) HintText(stringResource(R.string.delegate_none))
            }
        }
    }
}

@Composable
private fun PrioritySelector(selected: TaskPriority, onSelected: (TaskPriority) -> Unit) {
    val priorities = TaskPriority.entries
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel(stringResource(R.string.field_priority))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            priorities.forEachIndexed { index, priority ->
                SegmentedButton(
                    selected = priority == selected,
                    onClick = { onSelected(priority) },
                    shape = SegmentedButtonDefaults.itemShape(index, priorities.size),
                    label = { Text(stringResource(priority.labelRes())) },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CreateTaskScreenPreview() {
    EfficiencyTheme {
        CreateTaskScreen(
            state = CreateTaskUiState(
                title = "Raport lunar de vânzări",
                groups = LoadState.Success(PreviewData.groups),
                groupId = PreviewData.sales.id,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onTitleChange = {},
            onDescriptionChange = {},
            onPriorityChange = {},
            onGroupChange = {},
            onRetryGroups = {},
            onAssigneeChange = {},
            onRetryAssignees = {},
            onSave = {},
            onBack = {},
        )
    }
}
