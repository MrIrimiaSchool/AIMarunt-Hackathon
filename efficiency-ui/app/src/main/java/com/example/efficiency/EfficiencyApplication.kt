package com.example.efficiency

import android.app.Application
import com.example.efficiency.di.AppContainer

class EfficiencyApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.systemNotifier.createChannel()
        container.notificationRepository.startPolling()
    }
}
