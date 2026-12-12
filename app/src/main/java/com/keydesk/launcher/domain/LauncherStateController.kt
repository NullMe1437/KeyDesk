package com.keydesk.launcher.domain

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import com.keydesk.launcher.data.KeyDeskSettings
import com.keydesk.launcher.data.SettingsRepository
import com.keydesk.launcher.ui.home.HomeActivity

object LauncherStateController {
    private fun homeComponent(context: Context): ComponentName {
        return ComponentName(context, HomeActivity::class.java)
    }

    fun isDesktopModeEnabled(context: Context): Boolean {
        val state = context.packageManager.getComponentEnabledSetting(homeComponent(context))
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }

    fun isCurrentlyDefaultHome(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun getCurrentBootCount(context: Context): Int {
        return runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
        }.getOrDefault(-1)
    }

    fun enableDesktopMode(context: Context, repo: SettingsRepository) {
        val bootCount = getCurrentBootCount(context)
        repo.updateSettings { it.copy(lastEnabledBootCount = bootCount) }
        context.packageManager.setComponentEnabledSetting(
            homeComponent(context),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
    }

    fun disableDesktopMode(context: Context, repo: SettingsRepository) {
        context.packageManager.setComponentEnabledSetting(
            homeComponent(context),
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
        repo.updateSettings { it.copy(lastEnabledBootCount = -1) }
    }

    fun shouldAutoRestoreOnBoot(context: Context, settings: KeyDeskSettings): Boolean {
        if (!settings.rebootAutoRestoreEnabled) return false
        if (settings.lastEnabledBootCount == -1) return false
        val currentBootCount = getCurrentBootCount(context)
        if (currentBootCount == -1) return false
        return currentBootCount != settings.lastEnabledBootCount
    }

    fun createHomeRoleOrSettingsIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun returnToSystemHome(context: Context) {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        runCatching { context.startActivity(homeIntent) }
    }
}
