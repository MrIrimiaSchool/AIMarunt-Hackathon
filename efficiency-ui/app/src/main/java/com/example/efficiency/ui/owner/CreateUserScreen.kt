package com.example.efficiency.ui.owner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.efficiency.R
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.remote.MemberType
import com.example.efficiency.data.session.cappedToGroupRole
import com.example.efficiency.ui.AppViewModelProvider
import com.example.efficiency.ui.auth.PasswordField
import com.example.efficiency.ui.common.ButtonProgress
import com.example.efficiency.ui.common.GroupChips
import com.example.efficiency.ui.common.HintText
import com.example.efficiency.ui.common.InputLimits
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.common.PreviewData
import com.example.efficiency.ui.common.RolePill
import com.example.efficiency.ui.common.RoundedFieldShape
import com.example.efficiency.ui.common.RoundedTextField
import com.example.efficiency.ui.common.UserAvatar
import com.example.efficiency.ui.common.labelRes
import com.example.efficiency.ui.common.roundedFieldColors
import com.example.efficiency.ui.theme.EfficiencyTheme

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
        bottomBar = { SaveBar(state = state, onSave = actions.onSave) },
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            PreviewHeader(state)

            SectionTitle(stringResource(R.string.section_account))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundedTextField(
                    value = state.name,
                    onValueChange = actions.onNameChange,
                    placeholder = stringResource(R.string.field_name),
                    leadingIcon = Icons.Outlined.Badge,
                    enabled = enabled,
                )
                RoundedTextField(
                    value = state.username,
                    onValueChange = actions.onUsernameChange,
                    placeholder = stringResource(R.string.field_username),
                    leadingIcon = Icons.Outlined.AlternateEmail,
                    enabled = enabled,
                )
                RoundedTextField(
                    value = state.email,
                    onValueChange = actions.onEmailChange,
                    placeholder = stringResource(R.string.field_email),
                    leadingIcon = Icons.Outlined.MailOutline,
                    enabled = enabled,
                    keyboardType = KeyboardType.Email,
                )
                PasswordField(
                    value = state.password,
                    onValueChange = actions.onPasswordChange,
                    isVisible = state.isPasswordVisible,
                    onToggleVisibility = actions.onTogglePasswordVisibility,
                    enabled = enabled,
                    label = null,
                    placeholder = { Text(stringResource(R.string.field_password)) },
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    isError = state.isPasswordTooShort,
                    supportingText = pluralStringResource(
                        R.plurals.password_too_short,
                        InputLimits.PASSWORD_MIN,
                        InputLimits.PASSWORD_MIN,
                    ),
                    shape = RoundedFieldShape,
                    colors = roundedFieldColors(),
                )
            }

            SectionTitle(stringResource(R.string.field_access_role))
            RoleSelector(
                selected = state.role,
                allowed = AccessRole.entries,
                enabled = enabled,
                onSelect = actions.onRoleChange,
            )

            SectionTitle(stringResource(R.string.field_group))
            GroupSection(state = state, actions = actions)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PreviewHeader(state: CreateUserUiState) {
    val preview = MemberDto(
        id = state.username.hashCode(),
        name = state.name,
        type = MemberType.Human,
        accessRole = state.role,
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(preview, size = 56.dp)
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = state.name.ifBlank { stringResource(R.string.create_user_title) },
                style = MaterialTheme.typography.titleMedium,
                color = if (state.name.isBlank()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val handle = state.username.trim()
            if (handle.isNotEmpty()) {
                Text(
                    text = "@$handle",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        RolePill(state.role)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 12.dp),
    )
}

@Composable
private fun GroupSection(state: CreateUserUiState, actions: CreateUserActions) {
    if (!state.needsGroup) {
        HintText(stringResource(R.string.owner_all_groups))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

@Composable
private fun SaveBar(state: CreateUserUiState, onSave: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.navigationBarsPadding().imePadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Button(
                onClick = onSave,
                enabled = state.canSave,
                shape = RoundedFieldShape,
                modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp),
            ) {
                if (state.isSaving) ButtonProgress() else Text(stringResource(R.string.create_user_action))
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
