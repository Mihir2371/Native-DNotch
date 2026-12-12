package com.example

import android.app.Application
import com.example.data.IslandStateStore
import com.example.data.SettingsRepository
import com.example.system.SystemHardwareController
import com.example.system.SystemMonitors

class NotchAuraApp : Application() {

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var islandStateStore: IslandStateStore
        private set

    lateinit var hardwareController: SystemHardwareController
        private set

    lateinit var systemMonitors: SystemMonitors
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(applicationContext)
        islandStateStore = IslandStateStore(applicationContext)
        hardwareController = SystemHardwareController(applicationContext, islandStateStore)
        systemMonitors = SystemMonitors(applicationContext, settingsRepository, islandStateStore)
        islandStateStore.actionDelegate = hardwareController
        systemMonitors.start()
    }
}
