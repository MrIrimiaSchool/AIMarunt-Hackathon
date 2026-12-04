package com.example.efficiency.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Groups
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
import com.example.efficiency.R
import com.example.efficiency.data.session.SessionManager
import com.example.efficiency.ui.auth.LoginRoute
import com.example.efficiency.ui.auth.RegisterRoute
import com.example.efficiency.ui.createtask.CreateTaskRoute
import com.example.efficiency.ui.taskdetails.TaskDetailsRoute
import com.example.efficiency.ui.tasks.TasksRoute
import com.example.efficiency.ui.team.TeamRoute

private data class TopLevelTab(
    val destination: Any,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
)

private val topLevelTabs = listOf(
    TopLevelTab(TasksDestination, R.string.nav_tasks, Icons.AutoMirrored.Filled.Assignment),
    TopLevelTab(TeamDestination, R.string.nav_team, Icons.Filled.Groups),
)

@Composable
fun EfficiencyApp(sessionManager: SessionManager) {
    val session by sessionManager.session.collectAsStateWithLifecycle()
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

    Scaffold(
        bottomBar = {
            if (showBottomBar) AppBottomBar(navController, currentDestination)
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
        composable<CreateTaskDestination> {
            CreateTaskRoute(onBack = { navController.navigateUp() })
        }
        composable<TaskDetailsDestination> {
            TaskDetailsRoute(onBack = { navController.navigateUp() })
        }
    }
}

@Composable
private fun AppBottomBar(navController: NavHostController, currentDestination: NavDestination?) {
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
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.labelRes)) },
            )
        }
    }
}
