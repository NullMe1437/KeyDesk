package com.keydesk.launcher.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import com.keydesk.launcher.domain.UriLinkValidator
import com.keydesk.launcher.domain.UriValidationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

data class AppShortcutItem(
    val packageName: String,
    val shortcutId: String,
    val userSerialNumber: Long,
    val label: String,
    val isCloneProfile: Boolean,
    val rank: Int,
    val icon: Drawable?
) {
    fun toShortcutTarget(appLabel: String): BindingTarget.AppShortcutTarget {
        return BindingTarget.AppShortcutTarget(
            packageName = packageName,
            shortcutId = shortcutId,
            userSerialNumber = userSerialNumber,
            appLabel = appLabel,
            shortcutLabel = label,
            isCloneProfile = isCloneProfile
        )
    }
}

data class InstalledAppItem(
    val packageName: String,
    val className: String,
    val userSerialNumber: Long,
    val displayLabel: String,
    val rawLabel: String,
    val isCloneProfile: Boolean,
    val icon: Drawable?,
    val shortcuts: List<AppShortcutItem> = emptyList()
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

    fun hasShortcutHostPermission(): Boolean {
        return runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)
    }

    suspend fun loadInstalledApps(): List<InstalledAppItem> = withContext(Dispatchers.IO) {
        val myHandle = Process.myUserHandle()
        val profiles = runCatching { launcherApps.profiles }
            .getOrElse { emptyList() }
            .ifEmpty {
                runCatching { userManager.userProfiles }.getOrElse { listOf(myHandle) }
            }

        val canReadShortcuts = hasShortcutHostPermission()
        val items = mutableListOf<InstalledAppItem>()
        val seenKeys = HashSet<String>()

        for (profile in profiles) {
            val serial = userManager.getSerialNumberForUser(profile)
            val isClone = profile != myHandle
            val activities = runCatching {
                launcherApps.getActivityList(null, profile)
            }.getOrElse { emptyList() }

            val shortcutsByPackage = if (canReadShortcuts) {
                loadProfileShortcutsMap(
                    profile = profile,
                    userSerial = serial,
                    isClone = isClone,
                    packageNames = activities.map { it.componentName.packageName }.distinct()
                )
            } else {
                emptyMap()
            }
            val assignedShortcutPackages = HashSet<String>()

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

                val pkgShortcuts = if (assignedShortcutPackages.add(component.packageName)) {
                    shortcutsByPackage[component.packageName].orEmpty()
                } else {
                    emptyList()
                }

                items.add(
                    InstalledAppItem(
                        packageName = component.packageName,
                        className = component.className,
                        userSerialNumber = serial,
                        displayLabel = displayLabel,
                        rawLabel = rawLabel,
                        isCloneProfile = isClone,
                        icon = icon,
                        shortcuts = pkgShortcuts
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

    private fun loadProfileShortcutsMap(
        profile: UserHandle,
        userSerial: Long,
        isClone: Boolean,
        packageNames: List<String>
    ): Map<String, List<AppShortcutItem>> {
        val queryFlags = LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC
        var rawShortcuts: List<ShortcutInfo> = runCatching {
            val query = LauncherApps.ShortcutQuery().setQueryFlags(queryFlags)
            launcherApps.getShortcuts(query, profile).orEmpty()
        }.getOrElse { emptyList() }

        // Some OEM clone profiles block wildcard queries without package filter; fall back per package
        if (isClone && rawShortcuts.isEmpty() && packageNames.isNotEmpty()) {
            val perPkg = mutableListOf<ShortcutInfo>()
            for (pkg in packageNames) {
                if (pkg == context.packageName) continue
                val list = runCatching {
                    val query = LauncherApps.ShortcutQuery()
                        .setPackage(pkg)
                        .setQueryFlags(queryFlags)
                    launcherApps.getShortcuts(query, profile).orEmpty()
                }.getOrElse { emptyList() }
                perPkg.addAll(list)
            }
            rawShortcuts = perPkg
        }

        if (rawShortcuts.isEmpty()) return emptyMap()

        val grouped = LinkedHashMap<String, MutableList<AppShortcutItem>>()
        val seenPerPkg = HashSet<String>()
        for (info in rawShortcuts) {
            if (!info.isEnabled) continue
            val pkg = info.`package`
            if (pkg == context.packageName) continue
            val dedup = "$pkg|${info.id}"
            if (!seenPerPkg.add(dedup)) continue

            val label = info.shortLabel?.toString()?.trim()?.ifEmpty { null }
                ?: info.longLabel?.toString()?.trim()?.ifEmpty { null }
                ?: info.id
            val icon = runCatching {
                launcherApps.getShortcutBadgedIconDrawable(info, 0)
            }.getOrNull()

            grouped.getOrPut(pkg) { mutableListOf() }.add(
                AppShortcutItem(
                    packageName = pkg,
                    shortcutId = info.id,
                    userSerialNumber = userSerial,
                    label = label,
                    isCloneProfile = isClone,
                    rank = info.rank,
                    icon = icon
                )
            )
        }

        return grouped.mapValues { (_, list) ->
            list.sortedWith(compareBy<AppShortcutItem> { it.rank }.thenBy { it.label })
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

    fun launchShortcut(target: BindingTarget.AppShortcutTarget): Boolean {
        if (!hasShortcutHostPermission()) return false
        val userHandle = resolveUserHandle(target.userSerialNumber)
        return try {
            launcherApps.startShortcut(target.packageName, target.shortcutId, null, null, userHandle)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    fun launchUriLink(target: BindingTarget.UriLinkTarget): Boolean {
        val validated = UriLinkValidator.validateAndNormalize(target.uri) as? UriValidationResult.Valid
            ?: return false
        val parsedUri = runCatching { Uri.parse(validated.normalizedUri) }.getOrNull() ?: return false
        val intent = Intent(Intent.ACTION_VIEW, parsedUri).apply {
            if (validated.scheme == "http" || validated.scheme == "https") {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: Throwable) {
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
