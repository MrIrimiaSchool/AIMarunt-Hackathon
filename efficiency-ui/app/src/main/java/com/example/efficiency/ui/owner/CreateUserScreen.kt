package com.example.efficiency.ui.owner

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.efficiency.R
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.session.cappedToGroupRole
import com.example.efficiency.ui.AppViewModelProvider
import com.example.efficiency.ui.auth.AuthTextField
import com.example.efficiency.ui.auth.PasswordField
import com.example.efficiency.ui.common.ButtonProgress
import com.example.efficiency.ui.common.FieldLabel
import com.example.efficiency.ui.common.GroupChips
import com.example.efficiency.ui.common.HintText
import com.example.efficiency.ui.common.InputLimits
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.common.PreviewData
import com.example.efficiency.ui.common.RoleChips
import com.example.efficiency.ui.common.labelRes
import com.example.efficiency.ui.theme.EfficiencyTheme

@Composable
fun CreateUserRoute(
    onBack: () -> Unit,
    viewModel: CreateUserViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                CreateUserEvent.Saved -> onBack()
                is CreateUserEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    CreateUserScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        actions = CreateUserActions(
            onNameChange = viewModel::onNameChange,
            onUsernameChange = viewModel::onUsernameChange,
            onEmailChange = viewModel::onEmailChange,
            onPasswordChange = viewModel::onPasswordChange,
            onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
            onRoleChange = viewModel::onRoleChange,
            onGroupChange = viewModel::onGroupChange,
            onRetryGroups = viewModel::onRetryGroups,
            onSave = viewModel::onSave,
            onBack = onBack,
        ),
    )
}

data class CreateUserActions(
    val onNameChange: (String) -> Unit,
    val onUsernameChange: (String) -> Unit,
    val onEmailChange: (String) -> Unit,
    val onPasswordChange: (String) -> Unit,
    val onTogglePasswordVisibility: () -> Unit,
    val onRoleChange: (AccessRole) -> Unit,
    val onGroupChange: (Int) -> Unit,
    val onRetryGroups: () -> Unit,
    val onSave: () -> Unit,
    val onBack: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateUserScreen(
    state: CreateUserUiState,
    snackbarHostState: SnackbarHostState,
    actions: CreateUserActions,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.create_user_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val enabled = !state.isSaving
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
            AuthTextField(state.name, actions.onNameChange, stringResource(R.string.field_name), enabled)
            AuthTextField(state.username, actions.onUsernameChange, stringResource(R.string.field_username), enabled)
            AuthTextField(
                value = state.email,
                onValueChange = actions.onEmailChange,
                label = stringResource(R.string.field_email),
                enabled = enabled,
                keyboardType = KeyboardType.Email,
            )
            PasswordField(
                value = state.password,
                onValueChange = actions.onPasswordChange,
                isVisible = state.isPasswordVisible,
                onToggleVisibility = actions.onTogglePasswordVisibility,
                enabled = enabled,
                isError = state.isPasswordTooShort,
                supportingText = pluralStringResource(
                    R.plurals.password_too_short,
                    InputLimits.PASSWORD_MIN,
                    InputLimits.PASSWORD_MIN,
                ),
            )
            FieldLabel(stringResource(R.string.field_access_role))
            RoleChips(
                roles = AccessRole.entries.reversed(),
                selected = state.role,
                onSelected = actions.onRoleChange,
                enabled = enabled,
            )
            GroupSection(state = state, actions = actions)
            Button(onClick = actions.onSave, enabled = state.canSave, modifier = Modifier.fillMaxWidth()) {
                if (state.isSaving) ButtonProgress() else Text(stringResource(R.string.save))
            }
        }
    }
}

@Composable
private fun GroupSection(state: CreateUserUiState, actions: CreateUserActions) {
    if (!state.needsGroup) {
        HintText(stringResource(R.string.owner_all_groups))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel(stringResource(R.string.field_group))
        when (val groups = state.groups) {
            LoadState.Loading -> ButtonProgress()
            is LoadState.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(groups.message, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = actions.onRetryGroups) { Text(stringResource(R.string.retry)) }
            }
            is LoadState.Success -> if (groups.data.isEmpty()) {
                HintText(stringResource(R.string.no_groups_yet))
            } else {
                GroupChips(
                    groups = groups.data,
                    selectedId = state.groupId,
                    onSelected = actions.onGroupChange,
                    enabled = !state.isSaving,
                )
                HintText(stringResource(R.string.group_role_hint, stringResource(state.role.cappedToGroupRole().labelRes())))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CreateUserScreenPreview() {
    EfficiencyTheme {
        CreateUserScreen(
            state = CreateUserUiState(
                name = "Ioana Marin",
                username = "ioana",
                email = "ioana@example.com",
                role = AccessRole.TeamLead,
                groups = LoadState.Success(PreviewData.groups),
                groupId = PreviewData.sales.id,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            actions = CreateUserActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}),
        )
    }
}
