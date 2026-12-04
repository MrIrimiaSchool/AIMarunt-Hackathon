package com.example.efficiency.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.efficiency.EfficiencyApplication
import com.example.efficiency.di.AppContainer
import com.example.efficiency.ui.auth.LoginViewModel
import com.example.efficiency.ui.auth.RegisterViewModel
import com.example.efficiency.ui.createtask.CreateTaskViewModel
import com.example.efficiency.ui.notifications.NotificationsViewModel
import com.example.efficiency.ui.taskdetails.TaskDetailsViewModel
import com.example.efficiency.ui.tasks.TasksViewModel
import com.example.efficiency.ui.team.TeamViewModel

object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { LoginViewModel(appContainer().authRepository) }
        initializer { RegisterViewModel(appContainer().authRepository) }
        initializer {
            val container = appContainer()
            TasksViewModel(container.taskRepository, container.authRepository, container.sessionManager)
        }
        initializer { CreateTaskViewModel(appContainer().taskRepository) }
        initializer {
            val container = appContainer()
            TaskDetailsViewModel(
                savedStateHandle = createSavedStateHandle(),
                taskRepository = container.taskRepository,
                memberRepository = container.memberRepository,
                sessionManager = container.sessionManager,
            )
        }
        initializer {
            val container = appContainer()
            TeamViewModel(container.memberRepository, container.sessionManager)
        }
        initializer { NotificationsViewModel(appContainer().notificationRepository) }
    }
}

private fun CreationExtras.appContainer(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as EfficiencyApplication).container
