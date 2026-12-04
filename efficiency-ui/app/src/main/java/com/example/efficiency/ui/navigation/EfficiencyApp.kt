package com.example.efficiency.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.StateFlow
import com.example.efficiency.R
import com.example.efficiency.data.session.SessionManager
import com.example.efficiency.ui.auth.LoginRoute
import com.example.efficiency.ui.auth.RegisterRoute
import com.example.efficiency.ui.createtask.CreateTaskRoute
import com.example.efficiency.ui.notifications.NotificationsRoute
import com.example.efficiency.ui.taskdetails.TaskDetailsRoute
import com.example.efficiency.ui.tasks.TasksRoute
import com.example.efficiency.ui.team.TeamRoute

private data class TopLevelTab(
    val destination: Any,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
    val showsUnreadBadge: Boolean = false,
)

private val topLevelTabs = listOf(
    TopLevelTab(TasksDestination, R.string.nav_tasks, Icons.AutoMirrored.Filled.Assignment),
    TopLevelTab(TeamDestination, R.string.nav_team, Icons.Filled.Groups),
    TopLevelTab(NotificationsDestination, R.string.nav_notifications, Icons.Filled.Notifications, showsUnreadBadge = true),
)

@Composable
fun EfficiencyApp(
    sessionManager: SessionManager,
    unreadNotificationCount: StateFlow<Int>,
    taskToOpen: StateFlow<Int?>,
    onTaskOpened: () -> Unit,
) {
    val session by sessionManager.session.collectAsStateWithLifecycle()
    val unreadCount by unreadNotificationCount.collectAsStateWithLifecycle()
    val pendingTaskId by taskToOpen.collectAsStateWithLifecycle()
    val isLoggedIn = session != null
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = currentDestination != null &&
        topLevelTabs.any { tab -> currentDestination.hasRoute(tab.destination::class) }

    LaunchedEffect(isLoggedIn, backStackEntry != null) {
        val destination = navController.currentDestination ?: return@LaunchedEffect
        val targetGraph: Any = if (isLoggedIn) MainGraph else AuthGraph
        if (destination.hierarchy.none { it.hasRoute(targetGraph::class) }) {
            navController.navigate(targetGraph) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    // Tapping a system notification opens its task, once the user is logged in and the main screens are up.
    LaunchedEffect(pendingTaskId, isLoggedIn, currentDestination) {
        val taskId = pendingTaskId ?: return@LaunchedEffect
        if (!isLoggedIn || currentDestination?.hierarchy?.any { it.hasRoute(MainGraph::class) } != true) {
            return@LaunchedEffect
        }
        navController.navigate(TaskDetailsDestination(taskId)) { launchSingleTop = true }
        onTaskOpened()
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) AppBottomBar(navController, currentDestination, unreadCount)
        },
        contentWindowInsets = WindowInsets(0),
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AuthGraph,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            authGraph(navController)
            mainGraph(navController)
        }
    }
}

private fun NavGraphBuilder.authGraph(navController: NavHostController) {
    navigation<AuthGraph>(startDestination = LoginDestination) {
        composable<LoginDestination> {
            LoginRoute(onCreateAccount = { navController.navigate(RegisterDestination) })
        }
        composable<RegisterDestination> {
            RegisterRoute(onBack = { navController.navigateUp() })
        }
    }
}

private fun NavGraphBuilder.mainGraph(navController: NavHostController) {
    navigation<MainGraph>(startDestination = TasksDestination) {
        composable<TasksDestination> {
            TasksRoute(
                onCreateTask = { navController.navigate(CreateTaskDestination) },
                onOpenTask = { taskId -> navController.navigate(TaskDetailsDestination(taskId)) },
            )
        }
        composable<TeamDestination> {
            TeamRoute()
        }
        composable<NotificationsDestination> {
            NotificationsRoute(onOpenTask = { taskId -> navController.navigate(TaskDetailsDestination(taskId)) })
        }
        composable<CreateTaskDestination> {
            CreateTaskRoute(onBack = { navController.navigateUp() })
        }
        composable<TaskDetailsDestination> {
            TaskDetailsRoute(onBack = { navController.navigateUp() })
        }
    }
}

@Composable
private fun AppBottomBar(navController: NavHostController, currentDestination: NavDestination?, unreadCount: Int) {
    NavigationBar {
        topLevelTabs.forEach { tab ->
            val selected = currentDestination?.hierarchy?.any { it.hasRoute(tab.destination::class) } == true
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(tab.destination) {
                        popUpTo<TasksDestination> { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = {
                    if (tab.showsUnreadBadge && unreadCount > 0) {
                        BadgedBox(badge = { Badge { Text(if (unreadCount > 99) "99+" else unreadCount.toString()) } }) {
                            Icon(tab.icon, contentDescription = null)
                        }
                    } else {
                        Icon(tab.icon, contentDescription = null)
                    }
                },
                label = { Text(stringResource(tab.labelRes)) },
            )
        }
    }
}
