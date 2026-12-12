package com.keydesk.launcher

import android.app.Application
import com.keydesk.launcher.data.AppInventoryRepository
import com.keydesk.launcher.data.SettingsRepository

class KeyDeskApp : Application() {
    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(applicationContext)
    }

    val appInventoryRepository: AppInventoryRepository by lazy {
        AppInventoryRepository(applicationContext)
    }
}
