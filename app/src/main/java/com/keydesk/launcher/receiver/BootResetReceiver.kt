package com.keydesk.launcher.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.keydesk.launcher.KeyDeskApp
import com.keydesk.launcher.domain.LauncherStateController

class BootResetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as? KeyDeskApp ?: return
        val repo = app.settingsRepository
        val settings = repo.settings.value
        if (LauncherStateController.shouldAutoRestoreOnBoot(context, settings)) {
            LauncherStateController.disableDesktopMode(context, repo)
        }
    }
}
