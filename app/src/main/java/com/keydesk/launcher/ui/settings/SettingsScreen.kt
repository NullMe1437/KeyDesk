package com.keydesk.launcher.ui.settings

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.keydesk.launcher.R
import com.keydesk.launcher.data.AppLanguage
import com.keydesk.launcher.data.AppThemeMode
import com.keydesk.launcher.data.AudioVisualizerConfig
import com.keydesk.launcher.data.BindingTarget
import com.keydesk.launcher.data.ColorToneMode
import com.keydesk.launcher.data.DesktopTextConfig
import com.keydesk.launcher.data.FunctionBarPosition
import com.keydesk.launcher.data.InstalledAppItem
import com.keydesk.launcher.data.KeyBinding
import com.keydesk.launcher.data.KeyDeskSettings
import com.keydesk.launcher.data.KeyboardStylePreset
import com.keydesk.launcher.data.SystemActionId
import com.keydesk.launcher.data.TextOrientation
import com.keydesk.launcher.data.TriggerType
import com.keydesk.launcher.data.VisualizerBarDirection
import com.keydesk.launcher.data.VisualizerBarShape
import com.keydesk.launcher.data.VisualizerRingMode
import com.keydesk.launcher.data.VisualizerStyle
import com.keydesk.launcher.data.hasOpenSettingsBinding
import com.keydesk.launcher.domain.KeyBindingValidator
import com.keydesk.launcher.domain.UriLinkValidator
import com.keydesk.launcher.domain.UriValidationResult
import com.keydesk.launcher.shizuku.ShizukuAvailability
import com.keydesk.launcher.ui.i18n.LocalLocalizedResources
import com.keydesk.launcher.ui.i18n.localizedDisplayLabel
import com.keydesk.launcher.ui.i18n.localizedLabel
import com.keydesk.launcher.ui.i18n.localizedReason
import com.keydesk.launcher.ui.i18n.localizedTitle
import com.keydesk.launcher.ui.i18n.str
import java.util.Locale
import kotlin.math.roundToInt

private enum class SettingsTab(@StringRes val titleRes: Int) {
    CONTROL(R.string.tab_control),
    BINDINGS(R.string.tab_bindings),
    APPEARANCE(R.string.tab_appearance),
    ALL_APPS(R.string.tab_all_apps)
}

private val LocalSlidersUnlocked = compositionLocalOf { true }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: KeyDeskSettings,
    installedApps: List<InstalledAppItem>,
    appsLoading: Boolean,
    desktopEnabled: Boolean,
    isDefaultHome: Boolean,
    hasShortcutHostPermission: Boolean,
    shizukuStatus: ShizukuAvailability,
    hasRecordAudioPermission: Boolean,
    snackbarMessage: String?,
    onConsumeSnackbar: () -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onOpenDefaultHomeSettings: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onTestClearRecents: () -> Unit,
    onOpenLivePreview: () -> Unit,
    onRefreshApps: () -> Unit,
    onLaunchApp: (InstalledAppItem) -> Unit,
    onLaunchShortcut: (BindingTarget.AppShortcutTarget) -> Unit,
    onTestUriLink: (BindingTarget.UriLinkTarget) -> Unit,
    onUpsertBinding: (KeyBinding) -> Unit,
    onRemoveBinding: (String) -> Unit,
    onUpdateSettings: ((KeyDeskSettings) -> KeyDeskSettings) -> Unit,
    onApplyPreset: (KeyboardStylePreset) -> Unit,
    onExportConfigFile: () -> Unit,
    onImportConfigFile: () -> Unit,
    onExportConfigClipboard: () -> Unit,
    onImportConfigClipboard: () -> Unit,
    onImportCustomFont: () -> Unit,
    onClearCustomFont: () -> Unit,
    onToggleVisualizer: (Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onConsumeSnackbar()
        }
    }

    val tabs = SettingsTab.entries

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(str(R.string.app_name), fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (isDefaultHome) str(R.string.subtitle_default_home) else str(R.string.subtitle_minimal_launcher),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefreshApps) {
                        Icon(Icons.Filled.Refresh, contentDescription = str(R.string.cd_refresh_apps))
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    val icon = when (tab) {
                        SettingsTab.CONTROL -> Icons.Filled.Home
                        SettingsTab.BINDINGS -> Icons.Filled.Edit
                        SettingsTab.APPEARANCE -> Icons.Filled.Settings
                        SettingsTab.ALL_APPS -> Icons.AutoMirrored.Filled.List
                    }
                    val tabTitle = str(tab.titleRes)
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = tabTitle) },
                        label = { Text(tabTitle) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (tabs[selectedTab]) {
                SettingsTab.CONTROL -> ControlTab(
                    settings = settings,
                    installedApps = installedApps,
                    desktopEnabled = desktopEnabled,
                    isDefaultHome = isDefaultHome,
                    shizukuStatus = shizukuStatus,
                    onToggleDesktopMode = onToggleDesktopMode,
                    onOpenDefaultHomeSettings = onOpenDefaultHomeSettings,
                    onRequestShizukuPermission = onRequestShizukuPermission,
                    onTestClearRecents = onTestClearRecents,
                    onUpdateSettings = onUpdateSettings,
                    onExportConfigFile = onExportConfigFile,
                    onImportConfigFile = onImportConfigFile,
                    onExportConfigClipboard = onExportConfigClipboard,
                    onImportConfigClipboard = onImportConfigClipboard
                )

                SettingsTab.BINDINGS -> BindingsTab(
                    settings = settings,
                    installedApps = installedApps,
                    appsLoading = appsLoading,
                    hasShortcutHostPermission = hasShortcutHostPermission,
                    onOpenDefaultHomeSettings = onOpenDefaultHomeSettings,
                    onLaunchShortcut = onLaunchShortcut,
                    onTestUriLink = onTestUriLink,
                    onUpsertBinding = onUpsertBinding,
                    onRemoveBinding = onRemoveBinding
                )

                SettingsTab.APPEARANCE -> AppearanceTab(
                    settings = settings,
                    hasRecordAudioPermission = hasRecordAudioPermission,
                    onOpenLivePreview = onOpenLivePreview,
                    onApplyPreset = onApplyPreset,
                    onUpdateSettings = onUpdateSettings,
                    onImportCustomFont = onImportCustomFont,
                    onClearCustomFont = onClearCustomFont,
                    onToggleVisualizer = onToggleVisualizer
                )

                SettingsTab.ALL_APPS -> AllAppsTab(
                    installedApps = installedApps,
                    appsLoading = appsLoading,
                    onLaunchApp = onLaunchApp
                )
            }
        }
    }
}

@Composable
private fun ControlTab(
    settings: KeyDeskSettings,
    installedApps: List<InstalledAppItem>,
    desktopEnabled: Boolean,
    isDefaultHome: Boolean,
    shizukuStatus: ShizukuAvailability,
    onToggleDesktopMode: (Boolean) -> Unit,
    onOpenDefaultHomeSettings: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onTestClearRecents: () -> Unit,
    onUpdateSettings: ((KeyDeskSettings) -> KeyDeskSettings) -> Unit,
    onExportConfigFile: () -> Unit,
    onImportConfigFile: () -> Unit,
    onExportConfigClipboard: () -> Unit,
    onImportConfigClipboard: () -> Unit
) {
    var showWhitelistDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick-start guide card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            )
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(str(R.string.quickstart_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = str(R.string.quickstart_body),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // App Theme Mode (Dark / Light / System) Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(str(R.string.theme_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                FlowRowCompact {
                    FilterChip(
                        selected = settings.appThemeMode == AppThemeMode.SYSTEM,
                        onClick = { onUpdateSettings { it.copy(appThemeMode = AppThemeMode.SYSTEM) } },
                        label = { Text(str(R.string.theme_system)) }
                    )
                    FilterChip(
                        selected = settings.appThemeMode == AppThemeMode.LIGHT,
                        onClick = { onUpdateSettings { it.copy(appThemeMode = AppThemeMode.LIGHT) } },
                        label = { Text(str(R.string.theme_light)) }
                    )
                    FilterChip(
                        selected = settings.appThemeMode == AppThemeMode.DARK,
                        onClick = { onUpdateSettings { it.copy(appThemeMode = AppThemeMode.DARK) } },
                        label = { Text(str(R.string.theme_dark)) }
                    )
                }
            }
        }

        // Interface Language Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(str(R.string.lang_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                FlowRowCompact {
                    FilterChip(
                        selected = settings.appLanguage == AppLanguage.SYSTEM,
                        onClick = { onUpdateSettings { it.copy(appLanguage = AppLanguage.SYSTEM) } },
                        label = { Text(str(R.string.lang_system)) }
                    )
                    FilterChip(
                        selected = settings.appLanguage == AppLanguage.ZH_HANS,
                        onClick = { onUpdateSettings { it.copy(appLanguage = AppLanguage.ZH_HANS) } },
                        label = { Text("简体中文") }
                    )
                    FilterChip(
                        selected = settings.appLanguage == AppLanguage.ZH_HANT,
                        onClick = { onUpdateSettings { it.copy(appLanguage = AppLanguage.ZH_HANT) } },
                        label = { Text("繁體中文") }
                    )
                    FilterChip(
                        selected = settings.appLanguage == AppLanguage.EN,
                        onClick = { onUpdateSettings { it.copy(appLanguage = AppLanguage.EN) } },
                        label = { Text("English") }
                    )
                    FilterChip(
                        selected = settings.appLanguage == AppLanguage.JA,
                        onClick = { onUpdateSettings { it.copy(appLanguage = AppLanguage.JA) } },
                        label = { Text("日本語") }
                    )
                }
            }
        }

        // Master Desktop Switch Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(str(R.string.desktop_switch_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = str(R.string.desktop_switch_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = desktopEnabled,
                        onCheckedChange = onToggleDesktopMode
                    )
                }

                HorizontalDivider()

                val statusText = when {
                    isDefaultHome -> str(R.string.desktop_status_default)
                    desktopEnabled -> str(R.string.desktop_status_enabled)
                    else -> str(R.string.desktop_status_disabled)
                }
                Text(statusText, style = MaterialTheme.typography.bodySmall)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenDefaultHomeSettings) {
                        Text(if (isDefaultHome) str(R.string.btn_switch_default_home) else str(R.string.btn_set_default_home))
                    }
                }
            }
        }

        // Swipe-up App Drawer Toggle Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(str(R.string.drawer_toggle_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = str(R.string.drawer_toggle_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.swipeUpAppDrawerEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(swipeUpAppDrawerEnabled = checked) }
                    }
                )
            }
        }

        // Anti-lockout Safety Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(str(R.string.safety_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(str(R.string.reboot_restore_title), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = str(R.string.reboot_restore_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.rebootAutoRestoreEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(rebootAutoRestoreEnabled = checked) }
                        }
                    )
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(str(R.string.escape_duration_title), style = MaterialTheme.typography.bodyMedium)
                        Text(str(R.string.seconds_fmt, settings.escapeHoldSeconds), fontWeight = FontWeight.SemiBold)
                    }
                    Slider(
                        value = settings.escapeHoldSeconds.toFloat(),
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(escapeHoldSeconds = v.roundToInt().coerceIn(5, 8)) }
                        },
                        valueRange = 5f..8f,
                        steps = 2
                    )
                }

                Text(
                    text = str(R.string.safety_enter_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val hasCustomSettingsKey = settings.hasOpenSettingsBinding()
                val customSettingsBadges = remember(settings.bindings) {
                    settings.bindings
                        .filter { it.target == BindingTarget.SystemActionTarget(SystemActionId.OPEN_SETTINGS) }
                        .joinToString(" / ") { KeyBindingValidator.formatDisplayBadge(it.keyCode) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(str(R.string.long_press_enter_settings_title), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (hasCustomSettingsKey) {
                                str(R.string.long_press_enter_settings_desc_bound_fmt, customSettingsBadges)
                            } else {
                                str(R.string.long_press_enter_settings_desc_locked)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.longPressEnterOpensSettings || !hasCustomSettingsKey,
                        enabled = hasCustomSettingsKey,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(longPressEnterOpensSettings = checked) }
                        }
                    )
                }
            }
        }

        // Shizuku On-demand Recents Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(str(R.string.shizuku_card_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                val shizukuDesc = when (shizukuStatus) {
                    ShizukuAvailability.NOT_INSTALLED -> str(R.string.shizuku_not_installed)
                    ShizukuAvailability.NOT_RUNNING -> str(R.string.shizuku_not_running)
                    ShizukuAvailability.PERMISSION_REQUIRED -> str(R.string.shizuku_perm_required)
                    ShizukuAvailability.READY -> str(R.string.shizuku_ready)
                }
                Text(shizukuDesc, style = MaterialTheme.typography.bodySmall)

                FlowRowCompact {
                    if (shizukuStatus == ShizukuAvailability.PERMISSION_REQUIRED) {
                        Button(onClick = onRequestShizukuPermission) {
                            Text(str(R.string.btn_grant_shizuku))
                        }
                    }
                    OutlinedButton(onClick = onTestClearRecents) {
                        Text(str(R.string.btn_test_clear_recents))
                    }
                    OutlinedButton(onClick = { showWhitelistDialog = true }) {
                        Text(str(R.string.btn_whitelist_fmt, settings.recentsProtectedPackages.size))
                    }
                }
            }
        }

        // Config Backup Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(str(R.string.backup_card_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = str(R.string.backup_card_desc_fmt, settings.bindings.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRowCompact {
                    OutlinedButton(onClick = onExportConfigFile) {
                        Text(str(R.string.btn_export_file))
                    }
                    OutlinedButton(onClick = onImportConfigFile) {
                        Text(str(R.string.btn_import_file))
                    }
                }
                FlowRowCompact {
                    OutlinedButton(onClick = onExportConfigClipboard) {
                        Text(str(R.string.btn_export_clipboard))
                    }
                    OutlinedButton(onClick = onImportConfigClipboard) {
                        Text(str(R.string.btn_import_clipboard))
                    }
                }
            }
        }
    }

    if (showWhitelistDialog) {
        RecentsWhitelistDialog(
            installedApps = installedApps,
            protectedPackages = settings.recentsProtectedPackages,
            onDismiss = { showWhitelistDialog = false },
            onSave = { updated ->
                onUpdateSettings { it.copy(recentsProtectedPackages = updated) }
                showWhitelistDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowCompact(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        content()
    }
}

@Composable
private fun RecentsWhitelistDialog(
    installedApps: List<InstalledAppItem>,
    protectedPackages: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    var selected by remember { mutableStateOf(protectedPackages.toSet()) }
    val res = LocalLocalizedResources.current
    var search by remember { mutableStateOf("") }

    val uniqueApps = remember(installedApps) {
        installedApps.distinctBy { it.packageName }
    }
    val filtered = remember(uniqueApps, search) {
        val q = search.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) uniqueApps else uniqueApps.filter {
            it.rawLabel.lowercase(Locale.ROOT).contains(q) || it.packageName.lowercase(Locale.ROOT).contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str(R.string.whitelist_dialog_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = str(R.string.whitelist_dialog_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(str(R.string.whitelist_search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    items(filtered, key = { it.packageName }) { item ->
                        val checked = item.packageName in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (checked) selected - item.packageName else selected + item.packageName
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selected = if (isChecked) selected + item.packageName else selected - item.packageName
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(item.rawLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selected.toList().sorted()) }) {
                Text(str(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(str(R.string.common_cancel))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BindingsTab(
    settings: KeyDeskSettings,
    installedApps: List<InstalledAppItem>,
    appsLoading: Boolean,
    hasShortcutHostPermission: Boolean,
    onOpenDefaultHomeSettings: () -> Unit,
    onLaunchShortcut: (BindingTarget.AppShortcutTarget) -> Unit,
    onTestUriLink: (BindingTarget.UriLinkTarget) -> Unit,
    onUpsertBinding: (KeyBinding) -> Unit,
    onRemoveBinding: (String) -> Unit
) {
    val res = LocalLocalizedResources.current
    var search by remember { mutableStateOf("") }
    var onlyBound by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<BindingTarget?>(null) }
    var expandedAppKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showAddUriDialog by remember { mutableStateOf(false) }
    var editingUriBinding by remember { mutableStateOf<KeyBinding?>(null) }

    val clearRecentsTarget = remember {
        BindingTarget.SystemActionTarget(SystemActionId.CLEAR_RECENTS)
    }
    val openSettingsTarget = remember {
        BindingTarget.SystemActionTarget(SystemActionId.OPEN_SETTINGS)
    }

    val systemActionBindings = remember(settings.bindings) {
        settings.bindings.filter {
            val t = it.target
            t is BindingTarget.SystemActionTarget && t.actionId == SystemActionId.CLEAR_RECENTS
        }
    }
    val openSettingsBindings = remember(settings.bindings) {
        settings.bindings.filter {
            val t = it.target
            t is BindingTarget.SystemActionTarget && t.actionId == SystemActionId.OPEN_SETTINGS
        }
    }

    val uriLinkBindings = remember(settings.bindings, search) {
        val q = search.trim().lowercase(Locale.ROOT)
        settings.bindings.filter { b ->
            val t = b.target
            t is BindingTarget.UriLinkTarget && (
                q.isEmpty() ||
                    t.title.lowercase(Locale.ROOT).contains(q) ||
                    t.uri.lowercase(Locale.ROOT).contains(q) ||
                    b.keyCode.lowercase(Locale.ROOT).contains(q)
                )
        }
    }

    val filteredApps = remember(installedApps, settings.bindings, search, onlyBound) {
        val q = search.trim().lowercase(Locale.ROOT)
        installedApps.filter { app ->
            val matchesQuery = q.isEmpty() ||
                app.displayLabel.lowercase(Locale.ROOT).contains(q) ||
                app.packageName.lowercase(Locale.ROOT).contains(q) ||
                app.shortcuts.any { it.label.lowercase(Locale.ROOT).contains(q) }
            if (!matchesQuery) return@filter false
            if (!onlyBound) return@filter true
            settings.bindings.any { b ->
                when (val t = b.target) {
                    is BindingTarget.AppTarget -> app.matchesTarget(t)
                    is BindingTarget.AppShortcutTarget ->
                        t.packageName == app.packageName && t.userSerialNumber == app.userSerialNumber
                    else -> false
                }
            }
        }
    }

    val normalizedQuery = remember(search) { search.trim().lowercase(Locale.ROOT) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = str(R.string.common_clear))
                        }
                    }
                },
                placeholder = { Text(str(R.string.bindings_search_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !onlyBound,
                    onClick = { onlyBound = false },
                    label = { Text(str(R.string.bindings_filter_all_fmt, installedApps.size)) }
                )
                FilterChip(
                    selected = onlyBound,
                    onClick = { onlyBound = true },
                    label = { Text(str(R.string.bindings_filter_bound_fmt, settings.bindings.size)) }
                )
            }
        }

        if (appsLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!hasShortcutHostPermission) {
                    item(key = "shortcut_permission_hint") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = str(R.string.shortcut_perm_banner),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onOpenDefaultHomeSettings) {
                                    Text(str(R.string.common_go_settings))
                                }
                            }
                        }
                    }
                }

                // Pinned built-in Clear Recents & Open Settings actions
                if (!onlyBound || systemActionBindings.isNotEmpty()) {
                    item(key = "sys_clear_recents") {
                        PinnedSystemActionCard(
                            title = str(R.string.action_clear_recents),
                            hint = str(R.string.clear_recents_hint),
                            bindings = systemActionBindings,
                            onClick = { editingTarget = clearRecentsTarget }
                        )
                    }
                }
                if (!onlyBound || openSettingsBindings.isNotEmpty()) {
                    item(key = "sys_open_settings") {
                        PinnedSystemActionCard(
                            title = str(R.string.action_open_settings),
                            hint = str(R.string.open_settings_hint),
                            bindings = openSettingsBindings,
                            onClick = { editingTarget = openSettingsTarget }
                        )
                    }
                }

                // Experimental custom Web / URI link bindings card
                if ((!onlyBound && normalizedQuery.isEmpty()) || uriLinkBindings.isNotEmpty()) {
                    item(key = "uri_links_card") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(str(R.string.uri_card_title), fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = str(R.string.uri_card_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            editingUriBinding = null
                                            showAddUriDialog = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(str(R.string.common_add), fontSize = 12.sp)
                                    }
                                }

                                if (uriLinkBindings.isNotEmpty()) {
                                    HorizontalDivider()
                                    uriLinkBindings.forEach { binding ->
                                        val target = binding.target as? BindingTarget.UriLinkTarget ?: return@forEach
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    editingUriBinding = binding
                                                    showAddUriDialog = true
                                                }
                                                .padding(vertical = 6.dp, horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            BindingBadgeChip(binding)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = target.title.ifBlank { target.uri },
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = target.uri,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(onClick = { onTestUriLink(target) }) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = str(R.string.cd_test_uri),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                items(
                    items = filteredApps,
                    key = { "${it.packageName}|${it.className}|${it.userSerialNumber}" }
                ) { appItem ->
                    val appKey = "${appItem.packageName}|${appItem.className}|${appItem.userSerialNumber}"
                    val displayName = appItem.localizedDisplayLabel(res)
                    val appBindings = settings.bindings.filter { b ->
                        val t = b.target
                        t is BindingTarget.AppTarget && appItem.matchesTarget(t)
                    }
                    val shortcutBindings = settings.bindings.filter { b ->
                        val t = b.target
                        t is BindingTarget.AppShortcutTarget &&
                            t.packageName == appItem.packageName &&
                            t.userSerialNumber == appItem.userSerialNumber
                    }
                    val shortcutMatchedQuery = normalizedQuery.isNotEmpty() &&
                        appItem.shortcuts.any { it.label.lowercase(Locale.ROOT).contains(normalizedQuery) }
                    val isExpanded = (appKey in expandedAppKeys) ||
                        shortcutMatchedQuery ||
                        (onlyBound && shortcutBindings.isNotEmpty())

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingTarget = appItem.toAppTarget() }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconThumbnail(drawable = appItem.icon, label = displayName)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = displayName,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (appItem.isCloneProfile) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = str(R.string.clone_badge),
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = appItem.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (appBindings.isNotEmpty()) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            appBindings.forEach { b ->
                                                BindingBadgeChip(b)
                                            }
                                        }
                                    }
                                }
                            }

                            if (appItem.shortcuts.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedAppKeys = if (appKey in expandedAppKeys) {
                                                expandedAppKeys - appKey
                                            } else {
                                                expandedAppKeys + appKey
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val boundCountText = if (shortcutBindings.isNotEmpty()) {
                                        str(R.string.shortcuts_bound_suffix_fmt, shortcutBindings.size)
                                    } else {
                                        ""
                                    }
                                    Text(
                                        text = str(R.string.shortcuts_toggle_fmt, appItem.shortcuts.size, boundCountText),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (isExpanded) str(R.string.shortcuts_collapse) else str(R.string.shortcuts_expand),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                if (isExpanded) {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        appItem.shortcuts.forEach { shortcut ->
                                            val matchingBindings = shortcutBindings.filter { b ->
                                                val t = b.target as? BindingTarget.AppShortcutTarget
                                                t?.shortcutId == shortcut.shortcutId
                                            }
                                            val target = shortcut.toShortcutTarget(appItem.rawLabel)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { editingTarget = target }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ShortcutIconThumbnail(
                                                    drawable = shortcut.icon,
                                                    label = shortcut.label
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        text = shortcut.label,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (matchingBindings.isNotEmpty()) {
                                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            matchingBindings.forEach { b ->
                                                                BindingBadgeChip(b)
                                                            }
                                                        }
                                                    }
                                                }
                                                IconButton(onClick = { onLaunchShortcut(target) }) {
                                                    Icon(
                                                        imageVector = Icons.Filled.PlayArrow,
                                                        contentDescription = str(R.string.cd_test_shortcut),
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (shortcutBindings.isNotEmpty()) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                                FlowRow(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    shortcutBindings.forEach { b ->
                                        Box(modifier = Modifier.clickable { editingTarget = b.target }) {
                                            BindingBadgeChip(b)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingTarget?.let { target ->
        BindKeyDialog(
            target = target,
            allBindings = settings.bindings,
            onDismiss = { editingTarget = null },
            onSave = { binding ->
                onUpsertBinding(binding)
                editingTarget = null
            },
            onDelete = { keyCode ->
                onRemoveBinding(keyCode)
            }
        )
    }

    if (showAddUriDialog) {
        AddUriLinkBindingDialog(
            initialBinding = editingUriBinding,
            allBindings = settings.bindings,
            onTestUriLink = onTestUriLink,
            onDismiss = {
                showAddUriDialog = false
                editingUriBinding = null
            },
            onSave = { oldKeyCode, newBinding ->
                if (oldKeyCode != null && !oldKeyCode.equals(newBinding.keyCode, ignoreCase = true)) {
                    onRemoveBinding(oldKeyCode)
                }
                onUpsertBinding(newBinding)
                showAddUriDialog = false
                editingUriBinding = null
            },
            onDelete = { keyCode ->
                onRemoveBinding(keyCode)
                showAddUriDialog = false
                editingUriBinding = null
            }
        )
    }
}

@Composable
private fun BindingBadgeChip(binding: KeyBinding) {
    val badge = KeyBindingValidator.formatDisplayBadge(binding.keyCode)
    val labelText = if (binding.customShortLabel.isNotBlank()) {
        "$badge (${binding.customShortLabel})"
    } else {
        badge
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = labelText,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun BindKeyDialog(
    target: BindingTarget,
    allBindings: List<KeyBinding>,
    onDismiss: () -> Unit,
    onSave: (KeyBinding) -> Unit,
    onDelete: (String) -> Unit
) {
    val res = LocalLocalizedResources.current
    val existingForTarget = allBindings.filter { it.target == target }
    var rawCode by remember { mutableStateOf("") }
    var customShortLabel by remember { mutableStateOf("") }

    val normalized = KeyBindingValidator.normalizeAndValidate(rawCode)
    val triggerType = normalized?.let { KeyBindingValidator.classify(it) }
    val conflict = normalized?.let { code ->
        allBindings.firstOrNull { it.keyCode.equals(code, ignoreCase = true) && it.target != target }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str(R.string.bind_dialog_title_fmt, target.localizedLabel(res))) },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (existingForTarget.isNotEmpty()) {
                    Text(str(R.string.bind_dialog_existing), style = MaterialTheme.typography.labelMedium)
                    existingForTarget.forEach { b ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val desc = buildString {
                                append(KeyBindingValidator.formatDisplayBadge(b.keyCode))
                                if (b.customShortLabel.isNotBlank()) {
                                    append(res.getString(R.string.bind_dialog_label_tag_fmt, b.customShortLabel))
                                }
                            }
                            Text(desc, fontWeight = FontWeight.Medium)
                            IconButton(onClick = { onDelete(b.keyCode) }) {
                                Icon(Icons.Filled.Delete, contentDescription = str(R.string.common_remove))
                            }
                        }
                    }
                    HorizontalDivider()
                }

                OutlinedTextField(
                    value = rawCode,
                    onValueChange = { input ->
                        if (input.length <= 3) rawCode = input
                    },
                    label = { Text(str(R.string.bind_dialog_input_label)) },
                    placeholder = { Text(str(R.string.bind_dialog_input_placeholder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (target is BindingTarget.SystemActionTarget) {
                    when (target.actionId) {
                        SystemActionId.CLEAR_RECENTS -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SuggestionChip(
                                    onClick = { rawCode = "ht" },
                                    label = { Text(str(R.string.bind_dialog_suggest_ht)) }
                                )
                            }
                        }

                        SystemActionId.OPEN_SETTINGS -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SuggestionChip(
                                    onClick = { rawCode = "sz" },
                                    label = { Text(str(R.string.bind_dialog_suggest_sz)) }
                                )
                                SuggestionChip(
                                    onClick = { rawCode = "kd" },
                                    label = { Text(str(R.string.bind_dialog_suggest_kd)) }
                                )
                            }
                        }
                    }
                }

                if (triggerType != null) {
                    val modeHint = when (triggerType) {
                        TriggerType.SINGLE_ENTER -> str(R.string.trigger_hint_single)
                        TriggerType.DOUBLE_INSTANT -> str(R.string.trigger_hint_double)
                        TriggerType.FUNCTION_KEY -> str(R.string.trigger_hint_fn)
                    }
                    Text(modeHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                } else if (rawCode.isNotBlank()) {
                    Text(
                        text = str(R.string.bind_dialog_key_invalid),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (triggerType == TriggerType.FUNCTION_KEY) {
                    OutlinedTextField(
                        value = customShortLabel,
                        onValueChange = { if (it.length <= 4) customShortLabel = it },
                        label = { Text(str(R.string.fn_custom_label_title)) },
                        placeholder = { Text(str(R.string.fn_custom_label_placeholder_fmt, normalized?.uppercase().orEmpty())) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (conflict != null) {
                    Text(
                        text = str(
                            R.string.bind_dialog_conflict_fmt,
                            conflict.keyCode.uppercase(),
                            conflict.target.localizedLabel(res)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = normalized != null,
                onClick = {
                    if (normalized != null) {
                        onSave(
                            KeyBinding(
                                keyCode = normalized,
                                target = target,
                                customShortLabel = if (triggerType == TriggerType.FUNCTION_KEY) {
                                    customShortLabel.trim()
                                } else {
                                    ""
                                }
                            )
                        )
                    }
                }
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(str(R.string.btn_save_binding))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(str(R.string.common_close))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddUriLinkBindingDialog(
    initialBinding: KeyBinding?,
    allBindings: List<KeyBinding>,
    onTestUriLink: (BindingTarget.UriLinkTarget) -> Unit,
    onDismiss: () -> Unit,
    onSave: (oldKeyCode: String?, newBinding: KeyBinding) -> Unit,
    onDelete: (String) -> Unit
) {
    val res = LocalLocalizedResources.current
    val initialTarget = initialBinding?.target as? BindingTarget.UriLinkTarget
    var title by remember(initialBinding) { mutableStateOf(initialTarget?.title.orEmpty()) }
    var rawUri by remember(initialBinding) { mutableStateOf(initialTarget?.uri.orEmpty()) }
    var rawCode by remember(initialBinding) { mutableStateOf(initialBinding?.keyCode.orEmpty()) }
    var customShortLabel by remember(initialBinding) { mutableStateOf(initialBinding?.customShortLabel.orEmpty()) }

    val uriValidation = UriLinkValidator.validateAndNormalize(rawUri)
    val normalizedKey = KeyBindingValidator.normalizeAndValidate(rawCode)
    val triggerType = normalizedKey?.let { KeyBindingValidator.classify(it) }
    val conflict = normalizedKey?.let { code ->
        allBindings.firstOrNull {
            it.keyCode.equals(code, ignoreCase = true) &&
                !(initialBinding != null && it.keyCode.equals(initialBinding.keyCode, ignoreCase = true))
        }
    }
    val presetLocalizedTitles = remember(res) {
        UriLinkValidator.presets.map { it.id.localizedTitle(res) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialBinding == null) str(R.string.uri_dialog_title_add) else str(R.string.uri_dialog_title_edit)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = str(R.string.uri_dialog_templates),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UriLinkValidator.presets.forEach { preset ->
                        val presetTitle = preset.id.localizedTitle(res)
                        SuggestionChip(
                            onClick = {
                                if (title.isBlank() || title in presetLocalizedTitles) {
                                    title = presetTitle
                                }
                                rawUri = preset.uri
                            },
                            label = { Text(presetTitle, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 24) title = it },
                    label = { Text(str(R.string.uri_dialog_name_label)) },
                    placeholder = { Text(str(R.string.uri_dialog_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = rawUri,
                    onValueChange = { if (it.length <= 1024) rawUri = it },
                    label = { Text(str(R.string.uri_dialog_url_label)) },
                    placeholder = { Text(str(R.string.uri_dialog_url_hint)) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                when (uriValidation) {
                    is UriValidationResult.Valid -> {
                        OutlinedButton(
                            onClick = {
                                onTestUriLink(
                                    BindingTarget.UriLinkTarget(
                                        title = title.trim().take(24),
                                        uri = uriValidation.normalizedUri
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(str(R.string.uri_dialog_test_fmt, uriValidation.scheme))
                        }
                    }

                    is UriValidationResult.Invalid -> {
                        if (rawUri.isNotBlank()) {
                            Text(
                                text = uriValidation.localizedReason(res),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = rawCode,
                    onValueChange = { input -> if (input.length <= 3) rawCode = input },
                    label = { Text(str(R.string.bind_dialog_input_label)) },
                    placeholder = { Text(str(R.string.uri_dialog_key_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (triggerType != null) {
                    val modeHint = when (triggerType) {
                        TriggerType.SINGLE_ENTER -> str(R.string.trigger_hint_single)
                        TriggerType.DOUBLE_INSTANT -> str(R.string.trigger_hint_double)
                        TriggerType.FUNCTION_KEY -> str(R.string.trigger_hint_fn)
                    }
                    Text(modeHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                } else if (rawCode.isNotBlank()) {
                    Text(
                        text = str(R.string.bind_dialog_key_invalid),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (triggerType == TriggerType.FUNCTION_KEY) {
                    OutlinedTextField(
                        value = customShortLabel,
                        onValueChange = { if (it.length <= 4) customShortLabel = it },
                        label = { Text(str(R.string.fn_custom_label_title)) },
                        placeholder = { Text(str(R.string.uri_dialog_fn_placeholder_fmt, normalizedKey?.uppercase().orEmpty())) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (conflict != null) {
                    Text(
                        text = str(
                            R.string.bind_dialog_conflict_fmt,
                            conflict.keyCode.uppercase(),
                            conflict.target.localizedLabel(res)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Text(
                    text = str(R.string.uri_dialog_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                enabled = uriValidation is UriValidationResult.Valid && normalizedKey != null,
                onClick = {
                    val valid = uriValidation as? UriValidationResult.Valid ?: return@Button
                    val key = normalizedKey ?: return@Button
                    val cleanTitle = title.trim().take(24).ifBlank { valid.normalizedUri.take(24) }
                    onSave(
                        initialBinding?.keyCode,
                        KeyBinding(
                            keyCode = key,
                            target = BindingTarget.UriLinkTarget(
                                title = cleanTitle,
                                uri = valid.normalizedUri
                            ),
                            customShortLabel = if (triggerType == TriggerType.FUNCTION_KEY) {
                                customShortLabel.trim()
                            } else {
                                ""
                            }
                        )
                    )
                }
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(str(R.string.btn_save_binding))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialBinding != null) {
                    TextButton(onClick = { onDelete(initialBinding.keyCode) }) {
                        Text(str(R.string.common_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(str(R.string.common_cancel))
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceTab(
    settings: KeyDeskSettings,
    hasRecordAudioPermission: Boolean,
    onOpenLivePreview: () -> Unit,
    onApplyPreset: (KeyboardStylePreset) -> Unit,
    onUpdateSettings: ((KeyDeskSettings) -> KeyDeskSettings) -> Unit,
    onImportCustomFont: () -> Unit,
    onClearCustomFont: () -> Unit,
    onToggleVisualizer: (Boolean) -> Unit
) {
    val appearance = settings.appearance
    var slidersUnlocked by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = str(R.string.appearance_slider_lock_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (slidersUnlocked) {
                            str(R.string.appearance_slider_unlocked_desc)
                        } else {
                            str(R.string.appearance_slider_locked_desc)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (slidersUnlocked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Switch(
                    checked = slidersUnlocked,
                    onCheckedChange = { slidersUnlocked = it }
                )
            }
        }
        HorizontalDivider()

        CompositionLocalProvider(LocalSlidersUnlocked provides slidersUnlocked) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
        Button(
            onClick = onOpenLivePreview,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(str(R.string.btn_open_live_preview))
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(str(R.string.card_kb_material_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = appearance.stylePreset == KeyboardStylePreset.SMOKED_BORDER,
                        onClick = { onApplyPreset(KeyboardStylePreset.SMOKED_BORDER) },
                        label = { Text(str(R.string.preset_smoked_rec)) }
                    )
                    FilterChip(
                        selected = appearance.stylePreset == KeyboardStylePreset.FRAMELESS_SHADOW,
                        onClick = { onApplyPreset(KeyboardStylePreset.FRAMELESS_SHADOW) },
                        label = { Text(str(R.string.preset_frameless)) }
                    )
                    FilterChip(
                        selected = appearance.stylePreset == KeyboardStylePreset.WIREFRAME,
                        onClick = { onApplyPreset(KeyboardStylePreset.WIREFRAME) },
                        label = { Text(str(R.string.preset_wireframe)) }
                    )
                }

                SettingSlider(
                    str(R.string.slider_key_bg_alpha),
                    appearance.keyBgAlpha,
                    0f..0.65f,
                    str(R.string.pct_fmt, (appearance.keyBgAlpha * 100).roundToInt())
                ) { v ->
                    onUpdateSettings { it.copy(appearance = it.appearance.copy(keyBgAlpha = v)) }
                }
                SettingSlider(
                    str(R.string.slider_border_alpha),
                    appearance.keyBorderAlpha,
                    0f..0.75f,
                    str(R.string.pct_fmt, (appearance.keyBorderAlpha * 100).roundToInt())
                ) { v ->
                    onUpdateSettings { it.copy(appearance = it.appearance.copy(keyBorderAlpha = v)) }
                }
                SettingSlider(
                    str(R.string.slider_char_alpha),
                    appearance.keyTextAlpha,
                    0.15f..1f,
                    str(R.string.pct_fmt, (appearance.keyTextAlpha * 100).roundToInt())
                ) { v ->
                    onUpdateSettings { it.copy(appearance = it.appearance.copy(keyTextAlpha = v)) }
                }
                SettingSlider(
                    str(R.string.slider_char_scale),
                    appearance.keyFontScale,
                    0.70f..1.40f,
                    str(R.string.pct_fmt, (appearance.keyFontScale * 100).roundToInt())
                ) { v ->
                    onUpdateSettings { it.copy(appearance = it.appearance.copy(keyFontScale = v)) }
                }
                SettingSlider(
                    str(R.string.slider_kb_width),
                    appearance.widthFraction,
                    0.60f..1f,
                    str(R.string.pct_fmt, (appearance.widthFraction * 100).roundToInt())
                ) { v ->
                    onUpdateSettings { it.copy(appearance = it.appearance.copy(widthFraction = v)) }
                }
                SettingSlider(
                    str(R.string.slider_key_height),
                    appearance.keyHeightDp,
                    32f..64f,
                    str(R.string.dp_fmt, appearance.keyHeightDp.roundToInt())
                ) { v ->
                    onUpdateSettings { it.copy(appearance = it.appearance.copy(keyHeightDp = v)) }
                }
                Text(str(R.string.label_kb_fonts), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                FontFamilyPicker(
                    selected = appearance.keyFontId,
                    onSelect = { fontId ->
                        onUpdateSettings { it.copy(appearance = it.appearance.copy(keyFontId = fontId)) }
                    },
                    customFontFileName = settings.customFontFileName,
                    customFontRevision = settings.customFontRevision
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onImportCustomFont) {
                        Text(str(R.string.btn_import_custom_font))
                    }
                    if (settings.customFontFileName.isNotBlank()) {
                        TextButton(onClick = onClearCustomFont) {
                            Text(str(R.string.btn_clear_custom_font_fmt, settings.customFontFileName))
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(str(R.string.card_fn_bar_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(str(R.string.switch_fn_bar_enable))
                    Switch(
                        checked = appearance.showFunctionBar,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(appearance = it.appearance.copy(showFunctionBar = checked)) }
                        }
                    )
                }
                if (appearance.showFunctionBar) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = appearance.functionBarPosition == FunctionBarPosition.TOP,
                            onClick = {
                                onUpdateSettings { it.copy(appearance = it.appearance.copy(functionBarPosition = FunctionBarPosition.TOP)) }
                            },
                            label = { Text(str(R.string.pos_top)) }
                        )
                        FilterChip(
                            selected = appearance.functionBarPosition == FunctionBarPosition.BOTTOM,
                            onClick = {
                                onUpdateSettings { it.copy(appearance = it.appearance.copy(functionBarPosition = FunctionBarPosition.BOTTOM)) }
                            },
                            label = { Text(str(R.string.pos_bottom)) }
                        )
                        FilterChip(
                            selected = appearance.functionBarPosition == FunctionBarPosition.LEFT,
                            onClick = {
                                onUpdateSettings { it.copy(appearance = it.appearance.copy(functionBarPosition = FunctionBarPosition.LEFT)) }
                            },
                            label = { Text(str(R.string.pos_left)) }
                        )
                        FilterChip(
                            selected = appearance.functionBarPosition == FunctionBarPosition.RIGHT,
                            onClick = {
                                onUpdateSettings { it.copy(appearance = it.appearance.copy(functionBarPosition = FunctionBarPosition.RIGHT)) }
                            },
                            label = { Text(str(R.string.pos_right)) }
                        )
                        FilterChip(
                            selected = appearance.functionBarPosition == FunctionBarPosition.SPLIT_SIDES,
                            onClick = {
                                onUpdateSettings { it.copy(appearance = it.appearance.copy(functionBarPosition = FunctionBarPosition.SPLIT_SIDES)) }
                            },
                            label = { Text(str(R.string.pos_split_sides)) }
                        )
                    }
                    if (appearance.functionBarPosition == FunctionBarPosition.SPLIT_SIDES) {
                        Text(
                            text = str(R.string.hint_split_sides),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SettingSlider(
                        title = str(R.string.slider_fn_count),
                        value = appearance.functionKeyCount.toFloat(),
                        range = 1f..10f,
                        displayValue = "F1 ~ F${appearance.functionKeyCount}"
                    ) { v ->
                        onUpdateSettings {
                            it.copy(appearance = it.appearance.copy(functionKeyCount = v.roundToInt().coerceIn(1, 10)))
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(str(R.string.card_interaction_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                Text(str(R.string.label_color_tone), style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = appearance.colorToneMode == ColorToneMode.AUTO_WALLPAPER,
                        onClick = {
                            onUpdateSettings { it.copy(appearance = it.appearance.copy(colorToneMode = ColorToneMode.AUTO_WALLPAPER)) }
                        },
                        label = { Text(str(R.string.tone_auto_wallpaper)) }
                    )
                    FilterChip(
                        selected = appearance.colorToneMode == ColorToneMode.LIGHT_TEXT,
                        onClick = {
                            onUpdateSettings { it.copy(appearance = it.appearance.copy(colorToneMode = ColorToneMode.LIGHT_TEXT)) }
                        },
                        label = { Text(str(R.string.tone_light_text)) }
                    )
                    FilterChip(
                        selected = appearance.colorToneMode == ColorToneMode.DARK_TEXT,
                        onClick = {
                            onUpdateSettings { it.copy(appearance = it.appearance.copy(colorToneMode = ColorToneMode.DARK_TEXT)) }
                        },
                        label = { Text(str(R.string.tone_dark_text)) }
                    )
                }

                KeyboardColorControls(
                    config = appearance,
                    onUpdate = { transform ->
                        onUpdateSettings { it.copy(appearance = transform(it.appearance)) }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(str(R.string.switch_idle_dim))
                    Switch(
                        checked = appearance.idleDimmingEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(appearance = it.appearance.copy(idleDimmingEnabled = checked)) }
                        }
                    )
                }
                if (appearance.idleDimmingEnabled) {
                    SettingSlider(
                        str(R.string.slider_idle_alpha),
                        appearance.idleAlpha,
                        0.05f..0.80f,
                        str(R.string.pct_fmt, (appearance.idleAlpha * 100).roundToInt())
                    ) { v ->
                        onUpdateSettings { it.copy(appearance = it.appearance.copy(idleAlpha = v)) }
                    }
                    SettingSlider(
                        str(R.string.slider_idle_delay),
                        appearance.idleDelaySeconds.toFloat(),
                        2f..10f,
                        str(R.string.seconds_fmt, appearance.idleDelaySeconds)
                    ) { v ->
                        onUpdateSettings { it.copy(appearance = it.appearance.copy(idleDelaySeconds = v.roundToInt().coerceIn(2, 10))) }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(str(R.string.switch_buffer_pill))
                    Switch(
                        checked = appearance.showBufferIndicator,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(appearance = it.appearance.copy(showBufferIndicator = checked)) }
                        }
                    )
                }

                SettingSlider(
                    title = str(R.string.slider_buffer_timeout),
                    value = settings.bufferTimeoutMs / 1000f,
                    range = 1.5f..8.0f,
                    displayValue = str(R.string.float_seconds_fmt, settings.bufferTimeoutMs / 1000f)
                ) { v ->
                    onUpdateSettings { it.copy(bufferTimeoutMs = (v * 1000L).toLong().coerceIn(1500L, 8000L)) }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(str(R.string.switch_haptic))
                    Switch(
                        checked = appearance.hapticFeedbackEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(appearance = it.appearance.copy(hapticFeedbackEnabled = checked)) }
                        }
                    )
                }
            }
        }

        // Optional Desktop Text Box Card
        DesktopTextSettingsCard(
            textConfig = settings.desktopText,
            customFontFileName = settings.customFontFileName,
            customFontRevision = settings.customFontRevision,
            onOpenLivePreview = onOpenLivePreview,
            onImportCustomFont = onImportCustomFont,
            onClearCustomFont = onClearCustomFont,
            onUpdateDesktopText = { transform ->
                onUpdateSettings { it.copy(desktopText = transform(it.desktopText)) }
            }
        )

        // Experimental Audio Visualizer Card
        AudioVisualizerSettingsCard(
            config = settings.audioVisualizer,
            hasRecordAudioPermission = hasRecordAudioPermission,
            onToggleEnabled = onToggleVisualizer,
            onOpenLivePreview = onOpenLivePreview,
            onUpdate = { transform ->
                onUpdateSettings { it.copy(audioVisualizer = transform(it.audioVisualizer)) }
            }
        )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesktopTextSettingsCard(
    textConfig: DesktopTextConfig,
    customFontFileName: String,
    customFontRevision: Long,
    onOpenLivePreview: () -> Unit,
    onImportCustomFont: () -> Unit,
    onClearCustomFont: () -> Unit,
    onUpdateDesktopText: ((DesktopTextConfig) -> DesktopTextConfig) -> Unit
) {
    var hexInput by remember(textConfig.customColorHex) { mutableStateOf(textConfig.customColorHex) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(str(R.string.card_text_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = str(R.string.card_text_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = textConfig.enabled,
                    onCheckedChange = { checked ->
                        onUpdateDesktopText { it.copy(enabled = checked) }
                    }
                )
            }

            if (textConfig.enabled) {
                OutlinedTextField(
                    value = textConfig.text,
                    onValueChange = { txt -> onUpdateDesktopText { it.copy(text = txt.take(120)) } },
                    label = { Text(str(R.string.text_input_label)) },
                    placeholder = { Text(str(R.string.text_input_placeholder)) },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(str(R.string.text_orientation_label), style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = textConfig.orientation == TextOrientation.HORIZONTAL,
                        onClick = { onUpdateDesktopText { it.copy(orientation = TextOrientation.HORIZONTAL) } },
                        label = { Text(str(R.string.orient_horizontal)) }
                    )
                    FilterChip(
                        selected = textConfig.orientation == TextOrientation.VERTICAL_RTL,
                        onClick = { onUpdateDesktopText { it.copy(orientation = TextOrientation.VERTICAL_RTL) } },
                        label = { Text(str(R.string.orient_vertical_rtl)) }
                    )
                    FilterChip(
                        selected = textConfig.orientation == TextOrientation.VERTICAL_LTR,
                        onClick = { onUpdateDesktopText { it.copy(orientation = TextOrientation.VERTICAL_LTR) } },
                        label = { Text(str(R.string.orient_vertical_ltr)) }
                    )
                }

                Text(str(R.string.text_font_label), style = MaterialTheme.typography.bodyMedium)
                FontFamilyPicker(
                    selected = textConfig.fontId,
                    onSelect = { fontId -> onUpdateDesktopText { it.copy(fontId = fontId) } },
                    customFontFileName = customFontFileName,
                    customFontRevision = customFontRevision
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onImportCustomFont) {
                        Text(str(R.string.btn_import_custom_font))
                    }
                    if (customFontFileName.isNotBlank()) {
                        TextButton(onClick = onClearCustomFont) {
                            Text(str(R.string.btn_clear_custom_font_fmt, customFontFileName))
                        }
                    }
                }
                Text(
                    text = str(R.string.text_custom_font_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SettingSlider(
                    str(R.string.slider_text_size),
                    textConfig.fontSizeSp,
                    10f..48f,
                    str(R.string.sp_fmt, textConfig.fontSizeSp.roundToInt())
                ) { v ->
                    onUpdateDesktopText { it.copy(fontSizeSp = v) }
                }
                SettingSlider(
                    title = str(R.string.slider_text_bold),
                    value = textConfig.boldStrength,
                    range = 0f..3.0f,
                    displayValue = if (textConfig.boldStrength < 0.05f) {
                        str(R.string.bold_default_weight)
                    } else {
                        String.format(Locale.US, "+%.1f", textConfig.boldStrength)
                    }
                ) { v ->
                    onUpdateDesktopText { it.copy(boldStrength = if (v < 0.08f) 0f else v) }
                }
                SettingSlider(
                    str(R.string.slider_text_alpha),
                    textConfig.textAlpha,
                    0.15f..1f,
                    str(R.string.pct_fmt, (textConfig.textAlpha * 100).roundToInt())
                ) { v ->
                    onUpdateDesktopText { it.copy(textAlpha = v) }
                }
                SettingSlider(
                    str(R.string.slider_letter_spacing),
                    textConfig.letterSpacingSp,
                    0f..10f,
                    str(R.string.sp_fmt, textConfig.letterSpacingSp.roundToInt())
                ) { v ->
                    onUpdateDesktopText { it.copy(letterSpacingSp = v) }
                }

                Text(str(R.string.text_color_label), style = MaterialTheme.typography.bodyMedium)
                FilterChip(
                    selected = textConfig.customColorHex.isBlank(),
                    onClick = { onUpdateDesktopText { it.copy(customColorHex = "") } },
                    label = { Text(str(R.string.color_follow_wallpaper)) }
                )
                ColorSwatchRow(
                    selectedHex = textConfig.customColorHex,
                    onSelectHex = { hex -> onUpdateDesktopText { it.copy(customColorHex = hex) } }
                )
                HexInputRow(
                    value = hexInput,
                    placeholder = str(R.string.color_custom_hex_placeholder),
                    onValueChange = { hexInput = it },
                    onApply = { hex -> onUpdateDesktopText { it.copy(customColorHex = hex) } }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(str(R.string.switch_text_idle_dim))
                    Switch(
                        checked = textConfig.followIdleDimming,
                        onCheckedChange = { checked ->
                            onUpdateDesktopText { it.copy(followIdleDimming = checked) }
                        }
                    )
                }

                OutlinedButton(
                    onClick = onOpenLivePreview,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(str(R.string.btn_go_preview_drag))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AudioVisualizerSettingsCard(
    config: AudioVisualizerConfig,
    hasRecordAudioPermission: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenLivePreview: () -> Unit,
    onUpdate: ((AudioVisualizerConfig) -> AudioVisualizerConfig) -> Unit
) {
    var hexInput by remember(config.customColorHex) { mutableStateOf(config.customColorHex) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(str(R.string.card_viz_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = str(R.string.card_viz_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = onToggleEnabled
                )
            }

            if (config.enabled) {
                Text(
                    text = if (hasRecordAudioPermission) {
                        str(R.string.viz_perm_granted)
                    } else {
                        str(R.string.viz_perm_missing)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hasRecordAudioPermission) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )

                Text(str(R.string.viz_style_label), style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = config.style == VisualizerStyle.BARS,
                        onClick = { onUpdate { it.copy(style = VisualizerStyle.BARS) } },
                        label = { Text(str(R.string.viz_style_bars)) }
                    )
                    FilterChip(
                        selected = config.style == VisualizerStyle.RING,
                        onClick = { onUpdate { it.copy(style = VisualizerStyle.RING) } },
                        label = { Text(str(R.string.viz_style_ring)) }
                    )
                }

                Text(str(R.string.viz_shape_label), style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = config.barShape == VisualizerBarShape.SQUARE,
                        onClick = { onUpdate { it.copy(barShape = VisualizerBarShape.SQUARE) } },
                        label = { Text(str(R.string.viz_shape_square)) }
                    )
                    FilterChip(
                        selected = config.barShape == VisualizerBarShape.ROUNDED,
                        onClick = { onUpdate { it.copy(barShape = VisualizerBarShape.ROUNDED) } },
                        label = { Text(str(R.string.viz_shape_rounded)) }
                    )
                }

                if (config.style == VisualizerStyle.BARS) {
                    Text(str(R.string.viz_direction_label), style = MaterialTheme.typography.bodyMedium)
                    val directionOptions = listOf(
                        VisualizerBarDirection.UP to R.string.viz_dir_up,
                        VisualizerBarDirection.DOWN to R.string.viz_dir_down,
                        VisualizerBarDirection.VERTICAL_CENTER to R.string.viz_dir_vertical_center,
                        VisualizerBarDirection.LEFT to R.string.viz_dir_left,
                        VisualizerBarDirection.RIGHT to R.string.viz_dir_right,
                        VisualizerBarDirection.HORIZONTAL_CENTER to R.string.viz_dir_horizontal_center
                    )
                    FlowRowCompact {
                        directionOptions.forEach { (dir, labelRes) ->
                            FilterChip(
                                selected = config.barDirection == dir,
                                onClick = { onUpdate { it.copy(barDirection = dir) } },
                                label = { Text(str(labelRes)) }
                            )
                        }
                    }
                } else {
                    Text(str(R.string.viz_ring_mode_label), style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = config.ringMode == VisualizerRingMode.CENTERED,
                            onClick = { onUpdate { it.copy(ringMode = VisualizerRingMode.CENTERED) } },
                            label = { Text(str(R.string.viz_ring_centered)) }
                        )
                        FilterChip(
                            selected = config.ringMode == VisualizerRingMode.OUTWARD,
                            onClick = { onUpdate { it.copy(ringMode = VisualizerRingMode.OUTWARD) } },
                            label = { Text(str(R.string.viz_ring_outward)) }
                        )
                    }
                }

                SettingSlider(
                    str(R.string.slider_viz_bars),
                    config.barCount.toFloat(),
                    12f..64f,
                    str(R.string.viz_bars_fmt, config.barCount)
                ) { v ->
                    onUpdate { it.copy(barCount = v.roundToInt().coerceIn(12, 64)) }
                }
                if (config.style == VisualizerStyle.BARS) {
                    val isColumn = config.barDirection.isColumnLayout
                    SettingSlider(
                        str(if (isColumn) R.string.slider_viz_span else R.string.slider_viz_width),
                        config.widthFraction,
                        0.30f..1f,
                        str(R.string.pct_fmt, (config.widthFraction * 100).roundToInt())
                    ) { v ->
                        onUpdate { it.copy(widthFraction = v) }
                    }
                    SettingSlider(
                        title = str(if (isColumn) R.string.slider_viz_amplitude else R.string.slider_viz_height),
                        value = config.heightDp,
                        range = 36f..220f,
                        displayValue = str(R.string.dp_fmt, config.heightDp.roundToInt())
                    ) { v ->
                        onUpdate { it.copy(heightDp = v) }
                    }
                } else {
                    SettingSlider(
                        title = str(R.string.slider_viz_ring_inner),
                        value = config.ringInnerRadiusDp * 2f,
                        range = 48f..240f,
                        displayValue = str(R.string.dp_fmt, (config.ringInnerRadiusDp * 2f).roundToInt())
                    ) { v ->
                        onUpdate { it.copy(ringInnerRadiusDp = (v / 2f).coerceIn(24f, 120f)) }
                    }
                    SettingSlider(
                        title = str(R.string.slider_viz_ring_length),
                        value = config.ringBarLengthDp,
                        range = 12f..100f,
                        displayValue = str(R.string.dp_fmt, config.ringBarLengthDp.roundToInt())
                    ) { v ->
                        onUpdate { it.copy(ringBarLengthDp = v.coerceIn(12f, 100f)) }
                    }
                }
                SettingSlider(
                    str(R.string.slider_viz_sensitivity),
                    config.sensitivity,
                    0.4f..2.5f,
                    str(R.string.pct_fmt, (config.sensitivity * 100).roundToInt())
                ) { v ->
                    onUpdate { it.copy(sensitivity = v) }
                }
                SettingSlider(
                    str(R.string.slider_alpha_short),
                    config.alpha,
                    0.15f..1f,
                    str(R.string.pct_fmt, (config.alpha * 100).roundToInt())
                ) { v ->
                    onUpdate { it.copy(alpha = v) }
                }

                Text(str(R.string.viz_color_label), style = MaterialTheme.typography.bodyMedium)
                FilterChip(
                    selected = config.customColorHex.isBlank(),
                    onClick = { onUpdate { it.copy(customColorHex = "") } },
                    label = { Text(str(R.string.viz_color_auto)) }
                )
                ColorSwatchRow(
                    selectedHex = config.customColorHex,
                    onSelectHex = { hex -> onUpdate { it.copy(customColorHex = hex) } }
                )
                HexInputRow(
                    value = hexInput,
                    placeholder = str(R.string.color_fn_hex_placeholder),
                    onValueChange = { hexInput = it },
                    onApply = { hex -> onUpdate { it.copy(customColorHex = hex) } }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(str(R.string.switch_viz_symmetric))
                    Switch(
                        checked = config.symmetric,
                        onCheckedChange = { checked -> onUpdate { it.copy(symmetric = checked) } }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(str(R.string.switch_viz_hide_silent))
                    Switch(
                        checked = config.hideWhenSilent,
                        onCheckedChange = { checked -> onUpdate { it.copy(hideWhenSilent = checked) } }
                    )
                }

                OutlinedButton(
                    onClick = onOpenLivePreview,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(str(R.string.btn_go_preview_drag))
                }
            }
        }
    }
}

@Composable
private fun AllAppsTab(
    installedApps: List<InstalledAppItem>,
    appsLoading: Boolean,
    onLaunchApp: (InstalledAppItem) -> Unit
) {
    val res = LocalLocalizedResources.current
    var search by remember { mutableStateOf("") }
    val filtered = remember(installedApps, search) {
        val q = search.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) installedApps else installedApps.filter {
            it.displayLabel.lowercase(Locale.ROOT).contains(q) ||
                it.packageName.lowercase(Locale.ROOT).contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { search = "" }) {
                        Icon(Icons.Filled.Clear, contentDescription = str(R.string.common_clear))
                    }
                }
            },
            placeholder = { Text(str(R.string.all_apps_search_hint)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        if (appsLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(
                    items = filtered,
                    key = { "all_${it.packageName}|${it.className}|${it.userSerialNumber}" }
                ) { appItem ->
                    val displayName = appItem.localizedDisplayLabel(res)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLaunchApp(appItem) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconThumbnail(drawable = appItem.icon, label = displayName)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = appItem.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = str(R.string.common_open),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PinnedSystemActionCard(
    title: String,
    hint: String,
    bindings: List<KeyBinding>,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = str(R.string.tap_to_configure),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (bindings.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    bindings.forEach { b ->
                        BindingBadgeChip(b)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    displayValue: String,
    enabled: Boolean = LocalSlidersUnlocked.current,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(displayValue, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            enabled = enabled,
            valueRange = range
        )
    }
}

@Composable
private fun AppIconThumbnail(drawable: Drawable?, label: String) {
    val bitmap = remember(drawable) {
        drawable?.let {
            runCatching { it.toBitmap(96, 96).asImageBitmap() }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = label,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label.take(1).uppercase(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun ShortcutIconThumbnail(drawable: Drawable?, label: String) {
    val bitmap = remember(drawable) {
        drawable?.let {
            runCatching { it.toBitmap(64, 64).asImageBitmap() }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = label,
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(6.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label.take(1).uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}
