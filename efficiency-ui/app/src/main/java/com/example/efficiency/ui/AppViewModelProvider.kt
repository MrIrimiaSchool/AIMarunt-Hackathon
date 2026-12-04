package com.example.efficiency.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.efficiency.EfficiencyApplication
import com.example.efficiency.di.AppContainer
import com.example.efficiency.ui.auth.LoginViewModel
import com.example.efficiency.ui.createtask.CreateTaskViewModel
import com.example.efficiency.ui.notifications.NotificationsViewModel
import com.example.efficiency.ui.owner.CreateUserViewModel
import com.example.efficiency.ui.owner.DashboardViewModel
import com.example.efficiency.ui.owner.GroupDetailsViewModel
import com.example.efficiency.ui.owner.GroupsViewModel
import com.example.efficiency.ui.owner.UserDetailsViewModel
import com.example.efficiency.ui.taskdetails.TaskDetailsViewModel
import com.example.efficiency.ui.tasks.TasksViewModel
import com.example.efficiency.ui.team.TeamViewModel

object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { LoginViewModel(appContainer().authRepository) }
        initializer {
            val container = appContainer()
            TasksViewModel(container.taskRepository, container.authRepository, container.sessionManager)
        }
        initializer {
            val container = appContainer()
            CreateTaskViewModel(container.taskRepository, container.groupRepository, container.sessionManager)
        }
        initializer {
            val container = appContainer()
            TaskDetailsViewModel(
                savedStateHandle = createSavedStateHandle(),
                taskRepository = container.taskRepository,
                groupRepository = container.groupRepository,
                memberRepository = container.memberRepository,
                sessionManager = container.sessionManager,
            )
        }
        initializer {
            val container = appContainer()
            TeamViewModel(container.memberRepository, container.sessionManager)
        }
        initializer { NotificationsViewModel(appContainer().notificationRepository) }
        initializer { DashboardViewModel(appContainer().memberRepository, appContainer().authRepository) }
        initializer {
            val container = appContainer()
            CreateUserViewModel(container.memberRepository, container.groupRepository)
        }
        initializer {
            val container = appContainer()
            UserDetailsViewModel(
                savedStateHandle = createSavedStateHandle(),
                memberRepository = container.memberRepository,
                groupRepository = container.groupRepository,
                sessionManager = container.sessionManager,
            )
        }
        initializer { GroupsViewModel(appContainer().groupRepository, appContainer().memberRepository) }
        initializer {
            GroupDetailsViewModel(
                createSavedStateHandle(),
                appContainer().groupRepository,
                appContainer().taskRepository,
            )
        }
    }
}

private fun CreationExtras.appContainer(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as EfficiencyApplication).container
