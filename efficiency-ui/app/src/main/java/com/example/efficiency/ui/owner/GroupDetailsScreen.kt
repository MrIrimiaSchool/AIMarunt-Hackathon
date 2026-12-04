package com.example.efficiency.ui.owner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.efficiency.R
import com.example.efficiency.data.remote.MemberDto
import com.example.efficiency.data.session.groupRole
import com.example.efficiency.ui.AppViewModelProvider
import com.example.efficiency.ui.common.ErrorContent
import com.example.efficiency.ui.common.isAi
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.common.LoadingContent
import com.example.efficiency.ui.common.MessageContent
import com.example.efficiency.ui.common.PreviewData
import com.example.efficiency.ui.common.RowDivider
import com.example.efficiency.ui.common.UserRow
import com.example.efficiency.ui.theme.EfficiencyTheme

@Composable
fun GroupDetailsRoute(
    onBack: () -> Unit,
    onOpenUser: (Int) -> Unit,
    viewModel: GroupDetailsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onScreenResumed() }
    GroupDetailsScreen(
        state = state,
        groupId = viewModel.groupId,
        onBack = onBack,
        onRetry = viewModel::onRetry,
        onOpenUser = onOpenUser,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailsScreen(
    state: GroupDetailsUiState,
    groupId: Int,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenUser: (Int) -> Unit,
) {
    val details = (state.details as? LoadState.Success)?.data
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(details?.group?.name ?: stringResource(R.string.groups_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (val loaded = state.details) {
                LoadState.Loading -> LoadingContent()
                is LoadState.Error -> ErrorContent(message = loaded.message, onRetry = onRetry)
                is LoadState.Success -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    item(key = "overview") { GroupOverview(loaded.data) }
                    if (loaded.data.members.isEmpty()) {
                        item { MessageContent(stringResource(R.string.group_members_empty)) }
                    }
                    roleSections(loaded.data.members, roleOf = { it.groupRole(groupId) }) { member ->
                        UserRow(
                            member = member,
                            onClick = { onOpenUser(member.id) },
                            supportingText = memberLine(member, groupId),
                            showRole = false,
                        )
                        RowDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupOverview(details: GroupDetails) {
    val agents = details.members.count { it.isAi }
    val people = details.members.size - agents
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (details.group.description.isNotBlank()) {
            Text(
                text = details.group.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
        }
        GroupStats(
            listOf(
                GroupStat(people.toString(), stringResource(R.string.stat_people)),
                GroupStat(agents.toString(), stringResource(R.string.stat_agents)),
                GroupStat(details.activeTasks?.toString() ?: "–", stringResource(R.string.stat_active_tasks)),
            ),
        )
    }
}

@Composable
private fun memberLine(member: MemberDto, groupId: Int): String {
    val identity = when {
        member.isAi -> stringResource(R.string.member_agent)
        !member.username.isNullOrBlank() -> "@" + member.username
        else -> member.email
    }
    val otherGroups = member.groups.filter { it.groupId != groupId }.joinToString(", ") { it.groupName }
    val also = otherGroups.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.also_in, it) }
    return listOfNotNull(identity?.takeIf { it.isNotBlank() }, also).joinToString(" · ")
}

@Preview(showBackground = true)
@Composable
private fun GroupDetailsScreenPreview() {
    EfficiencyTheme {
        GroupDetailsScreen(
            state = GroupDetailsUiState(
                details = LoadState.Success(GroupDetails(PreviewData.sales, PreviewData.members.drop(1), 3)),
            ),
            groupId = PreviewData.sales.id,
            onBack = {},
            onRetry = {},
            onOpenUser = {},
        )
    }
}
