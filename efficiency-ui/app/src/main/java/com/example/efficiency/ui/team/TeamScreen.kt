package com.example.efficiency.ui.team

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.efficiency.R
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.MemberType
import com.example.efficiency.ui.AppViewModelProvider
import com.example.efficiency.ui.common.ButtonProgress
import com.example.efficiency.ui.common.CharacterCounter
import com.example.efficiency.ui.common.ErrorContent
import com.example.efficiency.ui.common.InputLimits
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.common.LoadingContent
import com.example.efficiency.ui.common.MemberListItem
import com.example.efficiency.ui.common.MemberTypeSelector
import com.example.efficiency.ui.common.MessageContent
import com.example.efficiency.ui.common.PreviewData
import com.example.efficiency.ui.common.groupedMembers
import com.example.efficiency.ui.theme.EfficiencyTheme

@Composable
fun TeamRoute(
    viewModel: TeamViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    TeamScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onRetry = viewModel::onRetry,
        onAddMemberClick = viewModel::onAddMemberClick,
    )

    state.addMemberForm?.let { form ->
        AddMemberDialog(
            form = form,
            onNameChange = viewModel::onNameChange,
            onTypeChange = viewModel::onTypeChange,
            onConfirm = viewModel::onConfirmAddMember,
            onDismiss = viewModel::onAddMemberDismiss,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamScreen(
    state: TeamUiState,
    snackbarHostState: SnackbarHostState,
    onRetry: () -> Unit,
    onAddMemberClick: () -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.team_title)) }) },
        floatingActionButton = {
            if (state.canAddMember) {
                FloatingActionButton(onClick = onAddMemberClick) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add_member))
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (val members = state.members) {
                LoadState.Loading -> LoadingContent()
                is LoadState.Error -> ErrorContent(message = members.message, onRetry = onRetry)
                is LoadState.Success -> MemberList(members.data)
            }
        }
    }
}

@Composable
private fun MemberList(members: List<MemberDto>) {
    if (members.isEmpty()) {
        MessageContent(stringResource(R.string.team_empty))
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp),
    ) {
        groupedMembers(members) { member -> MemberListItem(member) }
    }
}

@Composable
private fun AddMemberDialog(
    form: AddMemberForm,
    onNameChange: (String) -> Unit,
    onTypeChange: (MemberType) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_member_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.field_name)) },
                    supportingText = { CharacterCounter(form.name.length, InputLimits.MEMBER_NAME) },
                    singleLine = true,
                    enabled = !form.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.field_member_type), style = MaterialTheme.typography.labelLarge)
                MemberTypeSelector(selected = form.type, onSelected = onTypeChange)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = form.canAdd) {
                if (form.isSaving) ButtonProgress() else Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun TeamScreenPreview() {
    EfficiencyTheme {
        TeamScreen(
            state = TeamUiState(members = LoadState.Success(PreviewData.members), canAddMember = true),
            snackbarHostState = remember { SnackbarHostState() },
            onRetry = {},
            onAddMemberClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AddMemberDialogPreview() {
    EfficiencyTheme {
        AddMemberDialog(
            form = AddMemberForm(name = "Ana Popescu"),
            onNameChange = {},
            onTypeChange = {},
            onConfirm = {},
            onDismiss = {},
        )
    }
}
