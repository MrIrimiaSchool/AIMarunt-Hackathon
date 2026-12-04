package com.example.efficiency.ui.owner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.efficiency.R
import com.example.efficiency.ui.AppViewModelProvider
import com.example.efficiency.ui.common.ButtonProgress
import com.example.efficiency.ui.common.CharacterCounter
import com.example.efficiency.ui.common.EmptyResults
import com.example.efficiency.ui.common.ErrorContent
import com.example.efficiency.ui.common.GroupAvatar
import com.example.efficiency.ui.common.InputLimits
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.common.LoadingContent
import com.example.efficiency.ui.common.MessageContent
import com.example.efficiency.ui.common.Pill
import com.example.efficiency.ui.common.PreviewData
import com.example.efficiency.ui.common.RowDivider
import com.example.efficiency.ui.common.SearchField
import com.example.efficiency.ui.theme.EfficiencyTheme

@Composable
fun GroupsRoute(
    onOpenGroup: (Int) -> Unit,
    viewModel: GroupsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onScreenResumed() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    GroupsScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onRetry = viewModel::onRetry,
        onCreateClick = viewModel::onCreateClick,
        onQueryChange = viewModel::onQueryChange,
        onOpenGroup = onOpenGroup,
    )

    state.createForm?.let { form ->
        CreateGroupDialog(
            form = form,
            onNameChange = viewModel::onNameChange,
            onDescriptionChange = viewModel::onDescriptionChange,
            onConfirm = viewModel::onConfirmCreate,
            onDismiss = viewModel::onCreateDismiss,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupsScreen(
    state: GroupsUiState,
    snackbarHostState: SnackbarHostState,
    onRetry: () -> Unit,
    onCreateClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenGroup: (Int) -> Unit,
) {
    val groups = (state.groups as? LoadState.Success)?.data
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.groups_title), style = MaterialTheme.typography.titleLarge)
                        if (groups != null) {
                            Text(
                                text = stringResource(
                                    R.string.member_role_line,
                                    pluralStringResource(R.plurals.groups_count, groups.size, groups.size),
                                    pluralStringResource(R.plurals.members_count, state.totalMembers, state.totalMembers),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateClick,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.create_group_title)) },
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (val loaded = state.groups) {
                LoadState.Loading -> LoadingContent()
                is LoadState.Error -> ErrorContent(message = loaded.message, onRetry = onRetry)
                is LoadState.Success -> if (loaded.data.isEmpty()) {
                    MessageContent(stringResource(R.string.no_groups_yet))
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        SearchField(
                            query = state.query,
                            onQueryChange = onQueryChange,
                            placeholder = stringResource(R.string.search_groups),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                        GroupList(groups = state.visibleGroups, onOpenGroup = onOpenGroup)
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupList(groups: List<GroupSummary>, onOpenGroup: (Int) -> Unit) {
    if (groups.isEmpty()) {
        EmptyResults(stringResource(R.string.no_matching_groups), Modifier.fillMaxSize())
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
    ) {
        items(groups, key = { it.group.id }) { summary ->
            GroupRow(summary = summary, onClick = { onOpenGroup(summary.group.id) })
            RowDivider()
        }
    }
}

@Composable
private fun GroupRow(summary: GroupSummary, onClick: () -> Unit) {
    val group = summary.group
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { GroupAvatar(group) },
        supportingContent = if (group.description.isNotBlank()) {
            { Text(group.description, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        } else {
            null
        },
        trailingContent = {
            Pill(
                text = pluralStringResource(R.plurals.members_count, summary.memberCount, summary.memberCount),
                container = MaterialTheme.colorScheme.surfaceVariant,
                content = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        Text(group.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CreateGroupDialog(
    form: CreateGroupForm,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.create_group_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.field_name)) },
                    supportingText = { CharacterCounter(form.name.length, InputLimits.GROUP_NAME) },
                    singleLine = true,
                    enabled = !form.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.description,
                    onValueChange = onDescriptionChange,
                    label = { Text(stringResource(R.string.field_description)) },
                    supportingText = { CharacterCounter(form.description.length, InputLimits.GROUP_DESCRIPTION) },
                    minLines = 2,
                    enabled = !form.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = form.canSave) {
                if (form.isSaving) ButtonProgress() else Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun GroupsScreenPreview() {
    EfficiencyTheme {
        GroupsScreen(
            state = GroupsUiState(
                groups = LoadState.Success(PreviewData.groups.map { GroupSummary(it, 3) }),
                totalMembers = 4,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onRetry = {},
            onCreateClick = {},
            onQueryChange = {},
            onOpenGroup = {},
        )
    }
}
