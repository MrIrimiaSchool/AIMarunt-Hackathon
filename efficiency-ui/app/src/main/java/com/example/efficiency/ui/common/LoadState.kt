package com.example.efficiency.ui.common

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Success<T>(val data: T) : LoadState<T>
    data class Error(val message: String) : LoadState<Nothing>
}

object InputLimits {
    const val TASK_TITLE = 200
    const val TASK_DESCRIPTION = 4000
    const val MEMBER_NAME = 100
    const val PASSWORD_MIN = 8
    const val USERNAME_MIN = 3
    const val USERNAME_MAX = 50
    const val GROUP_NAME = 100
    const val GROUP_DESCRIPTION = 500
}
