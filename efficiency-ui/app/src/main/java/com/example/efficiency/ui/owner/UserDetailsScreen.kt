package com.example.efficiency.ui.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.efficiency.R
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.data.remote.GroupDto
import com.example.efficiency.data.remote.GroupRoleDto
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.session.isOwner
import com.example.efficiency.ui.AppViewModelProvider
import com.example.efficiency.ui.common.ErrorContent
import com.example.efficiency.ui.common.HintText
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.common.LoadingContent
import com.example.efficiency.ui.common.PreviewData
import com.example.efficiency.ui.common.UserAvatar
import com.example.efficiency.ui.common.colors
import com.example.efficiency.ui.common.descriptionRes
import com.example.efficiency.ui.common.labelRes
import com.example.efficiency.ui.theme.EfficiencyTheme

data class UserDetailsActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onAccessRoleChange: (AccessRole) -> Unit,
    val onGroupRoleChange: (Int, AccessRole) -> Unit,
    val onRemoveFromGroup: (Int) -> Unit,
    val onAddToGroupClick: () -> Unit,
)

@Composable
fun UserDetailsRoute(
    onBack: () -> Unit,
    viewModel: UserDetailsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    UserDetailsScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        actions = UserDetailsActions(
            onBack = onBack,
            onRetry = viewModel::onRetry,
            onAccessRoleChange = viewModel::onAccessRoleChange,
            onGroupRoleChange = viewModel::onGroupRoleChange,
            onRemoveFromGroup = viewModel::onRemoveFromGroup,
            onAddToGroupClick = viewModel::onAddToGroupClick,
        ),
    )

    val member = (state.member as? LoadState.Success)?.data
    if (state.isGroupPickerVisible && member != null) {
        GroupPickerDialog(
            groups = state.groupsToJoin(member),
            onGroupSelected = viewModel::onAddToGroup,
            onDismiss = viewModel::onGroupPickerDismiss,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDetailsScreen(
    state: UserDetailsUiState,
    snackbarHostState: SnackbarHostState,
    actions: UserDetailsActions,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (val member = state.member) {
                LoadState.Loading -> LoadingContent()
                is LoadState.Error -> ErrorContent(message = member.message, onRetry = actions.onRetry)
                is LoadState.Success -> UserDetailsContent(state = state, member = member.data, actions = actions)
            }
        }
    }
}

@Composable
private fun UserDetailsContent(state: UserDetailsUiState, member: MemberDto, actions: UserDetailsActions) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (state.isUpdating) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            UserHeader(member)

            Spacer(Modifier.height(24.dp))
            SectionLabel(stringResource(R.string.field_access_role))
            RoleSelector(
                selected = member.accessRole,
                allowed = state.accessRoles,
                enabled = !state.isUpdating && !state.isSelf,
                onSelect = actions.onAccessRoleChange,
            )
            if (state.isSelf) {
                HintText(stringResource(R.string.cannot_change_own_role), Modifier.padding(top = 8.dp))
            }

            Spacer(Modifier.height(24.dp))
            SectionLabel(stringResource(R.string.section_groups))
            if (member.isOwner) {
                InfoBanner(stringResource(R.string.owner_all_groups))
            } else {
                GroupChips(state = state, member = member, actions = actions)
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun UserHeader(member: MemberDto) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        UserAvatar(member, size = 72.dp)
        Spacer(Modifier.height(12.dp))
        Text(member.name, style = MaterialTheme.typography.headlineSmall)
        val meta = listOfNotNull(member.username?.let { "@$it" }, member.email).filter { it.isNotBlank() }
        if (meta.isNotEmpty()) {
            Text(
                text = meta.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun RoleSelector(
    selected: AccessRole,
    allowed: List<AccessRole>,
    enabled: Boolean,
    onSelect: (AccessRole) -> Unit,
) {
    OutlinedCard(shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.selectableGroup()) {
            AccessRole.entries.reversed().forEachIndexed { index, role ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                RoleOption(
                    role = role,
                    selected = role == selected,
                    enabled = enabled && role in allowed,
                    onSelect = { onSelect(role) },
                )
            }
        }
    }
}

@Composable
private fun RoleOption(role: AccessRole, selected: Boolean, enabled: Boolean, onSelect: () -> Unit) {
    val colors = role.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) colors.container else Color.Transparent)
            .selectable(selected = selected, enabled = enabled, onClick = onSelect, role = Role.RadioButton)
            .alpha(if (enabled || selected) 1f else 0.5f)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            colors = RadioButtonDefaults.colors(selectedColor = colors.content, disabledSelectedColor = colors.content),
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = stringResource(role.labelRes()),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                color = if (selected) colors.content else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(role.descriptionRes()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GroupChips(state: UserDetailsUiState, member: MemberDto, actions: UserDetailsActions) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        member.groups.forEach { membership ->
            MembershipChip(
                membership = membership,
                roles = state.groupRolesFor(member),
                enabled = !state.isUpdating,
                onRoleChange = { role -> actions.onGroupRoleChange(membership.groupId, role) },
                onRemove = { actions.onRemoveFromGroup(membership.groupId) },
            )
        }
        AssistChip(
            onClick = actions.onAddToGroupClick,
            enabled = !state.isUpdating,
            label = { Text(stringResource(R.string.add_to_group)) },
            leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null, Modifier.size(18.dp)) },
            shape = RoundedCornerShape(50),
        )
    }
    if (member.groups.isEmpty()) {
        HintText(stringResource(R.string.user_no_groups), Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun MembershipChip(
    membership: GroupRoleDto,
    roles: List<AccessRole>,
    enabled: Boolean,
    onRoleChange: (AccessRole) -> Unit,
    onRemove: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        InputChip(
            selected = false,
            onClick = { menuOpen = true },
            enabled = enabled,
            label = {
                Text(
                    stringResource(
                        R.string.member_role_line,
                        membership.groupName,
                        stringResource(membership.role.labelRes()),
                    ),
                )
            },
            trailingIcon = {
                IconButton(onClick = onRemove, enabled = enabled, modifier = Modifier.size(18.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_remove_from_named_group, membership.groupName),
                    )
                }
            },
            shape = RoundedCornerShape(50),
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            roles.forEach { role ->
                DropdownMenuItem(
                    text = { Text(stringResource(role.labelRes())) },
                    onClick = {
                        menuOpen = false
                        onRoleChange(role)
                    },
                )
            }
        }
    }
}

@Composable
private fun GroupPickerDialog(groups: List<GroupDto>, onGroupSelected: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_to_group)) },
        text = {
            if (groups.isEmpty()) {
                Text(stringResource(R.string.already_in_all_groups))
            } else {
                Column {
                    groups.forEach { group ->
                        ListItem(
                            modifier = Modifier.selectable(selected = false, onClick = { onGroupSelected(group.id) }),
                        ) {
                            Text(group.name)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun InfoBanner(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Preview(showBackground = true)
@Composable
private fun UserDetailsScreenPreview() {
    EfficiencyTheme {
        UserDetailsScreen(
            state = UserDetailsUiState(member = LoadState.Success(PreviewData.ana), allGroups = PreviewData.groups),
            snackbarHostState = remember { SnackbarHostState() },
            actions = UserDetailsActions({}, {}, {}, { _, _ -> }, {}, {}),
        )
    }
}
