package com.example.efficiency.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.efficiency.EfficiencyApplication
import com.example.efficiency.di.AppContainer
import com.example.efficiency.ui.createtask.CreateTaskViewModel
import com.example.efficiency.ui.taskdetails.TaskDetailsViewModel
import com.example.efficiency.ui.tasks.TasksViewModel
import com.example.efficiency.ui.team.TeamViewModel

object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { TasksViewModel(appContainer().taskRepository) }
        initializer { CreateTaskViewModel(appContainer().taskRepository) }
        initializer {
            TaskDetailsViewModel(
                savedStateHandle = createSavedStateHandle(),
                taskRepository = appContainer().taskRepository,
                memberRepository = appContainer().memberRepository,
            )
        }
        initializer { TeamViewModel(appContainer().memberRepository) }
    }
}

private fun CreationExtras.appContainer(): AppContainer =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as EfficiencyApplication).container
