package com.example.efficiency.ui.owner

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.efficiency.R
import com.example.efficiency.data.remote.AccessRole
import com.example.efficiency.ui.AppViewModelProvider
import com.example.efficiency.ui.common.ErrorContent
import com.example.efficiency.ui.common.ThemeMenuButton
import com.example.efficiency.ui.common.LoadState
import com.example.efficiency.ui.common.LoadingContent
import com.example.efficiency.ui.common.PreviewData
import com.example.efficiency.ui.common.UserDirectory
import com.example.efficiency.ui.common.directorySummary
import com.example.efficiency.ui.theme.EfficiencyTheme

@Composable
fun DashboardRoute(
    onCreateUser: () -> Unit,
    onOpenUser: (Int) -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onScreenResumed() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    DashboardScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onRefresh = viewModel::onRefresh,
        onRetry = viewModel::onRetry,
        onLogout = viewModel::onLogout,
        onQueryChange = viewModel::onQueryChange,
        onRoleFilterChange = viewModel::onRoleFilterChange,
        onCreateUser = onCreateUser,
        onOpenUser = onOpenUser,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onLogout: () -> Unit,
    onQueryChange: (String) -> Unit,
    onRoleFilterChange: (AccessRole?) -> Unit,
    onCreateUser: () -> Unit,
    onOpenUser: (Int) -> Unit,
) {
    val members = (state.members as? LoadState.Success)?.data
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.dashboard_title), style = MaterialTheme.typography.titleLarge)
                        if (members != null) {
                            Text(
                                text = directorySummary(members),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    ThemeMenuButton()
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = stringResource(R.string.cd_logout))
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateUser,
                icon = { Icon(Icons.Outlined.PersonAdd, contentDescription = null) },
                text = { Text(stringResource(R.string.create_user_title)) },
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (val loaded = state.members) {
                LoadState.Loading -> LoadingContent()
                is LoadState.Error -> ErrorContent(message = loaded.message, onRetry = onRetry)
                is LoadState.Success -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    UserDirectory(
                        members = loaded.data,
                        filter = state.filter,
                        onQueryChange = onQueryChange,
                        onRoleFilterChange = onRoleFilterChange,
                        onUserClick = { onOpenUser(it.id) },
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardScreenPreview() {
    EfficiencyTheme {
        DashboardScreen(
            state = DashboardUiState(members = LoadState.Success(PreviewData.members)),
            snackbarHostState = remember { SnackbarHostState() },
            onRefresh = {},
            onRetry = {},
            onLogout = {},
            onQueryChange = {},
            onRoleFilterChange = {},
            onCreateUser = {},
            onOpenUser = {},
        )
    }
}
