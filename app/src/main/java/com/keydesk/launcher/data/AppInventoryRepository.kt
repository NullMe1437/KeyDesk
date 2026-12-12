package com.keydesk.launcher.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

data class InstalledAppItem(
    val packageName: String,
    val className: String,
    val userSerialNumber: Long,
    val displayLabel: String,
    val rawLabel: String,
    val isCloneProfile: Boolean,
    val icon: Drawable?
) {
    fun toAppTarget(): BindingTarget.AppTarget {
        return BindingTarget.AppTarget(
            packageName = packageName,
            className = className,
            userSerialNumber = userSerialNumber,
            cachedLabel = displayLabel,
            isCloneProfile = isCloneProfile
        )
    }

    fun matchesTarget(target: BindingTarget.AppTarget): Boolean {
        return packageName == target.packageName && userSerialNumber == target.userSerialNumber
    }
}

class AppInventoryRepository(private val context: Context) {
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager

    suspend fun loadInstalledApps(): List<InstalledAppItem> = withContext(Dispatchers.IO) {
        val myHandle = Process.myUserHandle()
        val profiles = runCatching { launcherApps.profiles }
            .getOrElse { emptyList() }
            .ifEmpty {
                runCatching { userManager.userProfiles }.getOrElse { listOf(myHandle) }
            }

        val items = mutableListOf<InstalledAppItem>()
        val seenKeys = HashSet<String>()

        for (profile in profiles) {
            val serial = userManager.getSerialNumberForUser(profile)
            val isClone = profile != myHandle
            val activities = runCatching {
                launcherApps.getActivityList(null, profile)
            }.getOrElse { emptyList() }

            for (info in activities) {
                val component = info.componentName
                if (component.packageName == context.packageName) continue

                val dedupKey = "${component.packageName}|${component.className}|$serial"
                if (!seenKeys.add(dedupKey)) continue

                val rawLabel = info.label?.toString()?.trim().orEmpty().ifEmpty { component.packageName }
                val displayLabel = if (isClone && !rawLabel.contains("分身") && !rawLabel.contains("双开")) {
                    "$rawLabel (分身)"
                } else {
                    rawLabel
                }

                val icon = runCatching {
                    info.getBadgedIcon(0)
                }.getOrNull()

                items.add(
                    InstalledAppItem(
                        packageName = component.packageName,
                        className = component.className,
                        userSerialNumber = serial,
                        displayLabel = displayLabel,
                        rawLabel = rawLabel,
                        isCloneProfile = isClone,
                        icon = icon
                    )
                )
            }
        }

        val collator = Collator.getInstance(Locale.CHINA)
        items.sortedWith { a, b ->
            val labelCmp = collator.compare(a.rawLabel, b.rawLabel)
            if (labelCmp != 0) {
                labelCmp
            } else {
                a.isCloneProfile.compareTo(b.isCloneProfile)
            }
        }
    }

    fun launchApp(target: BindingTarget.AppTarget): Boolean {
        val userHandle = resolveUserHandle(target.userSerialNumber)
        val primaryComponent = ComponentName(target.packageName, target.className)

        val launchedPrimary = tryLaunchActivity(primaryComponent, userHandle)
        if (launchedPrimary) return true

        // Fallback if app updated and renamed its launcher entry Activity
        val fallbackActivity: LauncherActivityInfo? = runCatching {
            launcherApps.getActivityList(target.packageName, userHandle).firstOrNull()
        }.getOrNull()

        return if (fallbackActivity != null) {
            tryLaunchActivity(fallbackActivity.componentName, userHandle)
        } else {
            false
        }
    }

    private fun tryLaunchActivity(component: ComponentName, userHandle: UserHandle): Boolean {
        return try {
            launcherApps.startMainActivity(component, userHandle, null, null)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    private fun resolveUserHandle(serialNumber: Long): UserHandle {
        val direct = userManager.getUserForSerialNumber(serialNumber)
        if (direct != null) return direct

        val profiles = runCatching { launcherApps.profiles }.getOrElse { emptyList() }
        for (profile in profiles) {
            if (userManager.getSerialNumberForUser(profile) == serialNumber) {
                return profile
            }
        }
        return Process.myUserHandle()
    }
}
