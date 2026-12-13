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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.keydesk.launcher.data.VisualizerStyle
import com.keydesk.launcher.data.displayLabel
import com.keydesk.launcher.data.displayTitle
import com.keydesk.launcher.domain.KeyBindingValidator
import com.keydesk.launcher.domain.UriLinkValidator
import com.keydesk.launcher.domain.UriValidationResult
import com.keydesk.launcher.shizuku.ShizukuAvailability
import java.util.Locale
import kotlin.math.roundToInt

private enum class SettingsTab(val title: String) {
    CONTROL("总控"),
    BINDINGS("键位表"),
    APPEARANCE("外观"),
    ALL_APPS("全部应用")
}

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
                        Text("KeyDesk", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (isDefaultHome) "当前已是默认桌面" else "极简键盘桌面",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefreshApps) {
                        Icon(Icons.Filled.Refresh, contentDescription = "刷新应用列表")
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
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = tab.title) },
                        label = { Text(tab.title) }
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
                Text("快速上手", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "1. 先在「键位表」绑定常用应用（如微信 v1/v2、清后台 ht）\n2. 在「外观」实时预览并调整透明度与键盘位置\n3. 打开下方「桌面模式总开关」并设为默认桌面即可使用",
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
                Text("界面主题（黑夜模式）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                FlowRowCompact {
                    FilterChip(
                        selected = settings.appThemeMode == AppThemeMode.SYSTEM,
                        onClick = { onUpdateSettings { it.copy(appThemeMode = AppThemeMode.SYSTEM) } },
                        label = { Text("跟随系统") }
                    )
                    FilterChip(
                        selected = settings.appThemeMode == AppThemeMode.LIGHT,
                        onClick = { onUpdateSettings { it.copy(appThemeMode = AppThemeMode.LIGHT) } },
                        label = { Text("浅色模式") }
                    )
                    FilterChip(
                        selected = settings.appThemeMode == AppThemeMode.DARK,
                        onClick = { onUpdateSettings { it.copy(appThemeMode = AppThemeMode.DARK) } },
                        label = { Text("深色模式") }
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
                        Text("桌面模式总开关", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "关闭后会立即停用 KeyDesk 桌面入口并切回原桌面",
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
                    isDefaultHome -> "状态：已设为系统默认主屏幕"
                    desktopEnabled -> "状态：已启用桌面入口，请在系统设置中设为主屏幕"
                    else -> "状态：未启用桌面模式（当前使用系统原桌面）"
                }
                Text(statusText, style = MaterialTheme.typography.bodySmall)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenDefaultHomeSettings) {
                        Text(if (isDefaultHome) "切换默认桌面" else "设为默认桌面")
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
                    Text("桌面空白处上滑打开应用抽屉", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "仅在键盘以外的空白壁纸区域上滑触发，自动避开底部全面屏手势区；抽屉内自带搜索框",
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
                Text("防卡死与恢复机制", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("重启手机后自动恢复原桌面", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "检测到手机重启后自动停用桌面模式，防止意外卡死",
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
                        Text("紧急退出（长按退格键）时长", style = MaterialTheme.typography.bodyMedium)
                        Text("${settings.escapeHoldSeconds} 秒", fontWeight = FontWeight.SemiBold)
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
                    text = "提示：长按回车键 0.6 秒可随时打开本设置页。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Shizuku On-demand Recents Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Shizuku 按需清后台", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                val shizukuDesc = when (shizukuStatus) {
                    ShizukuAvailability.NOT_INSTALLED -> "状态：未检测到 Shizuku（仅影响“一键清后台”动作，不影响桌面和开应用）"
                    ShizukuAvailability.NOT_RUNNING -> "状态：未收到 Shizuku 连接（若 Shizuku 已激活，请先彻底关闭并重开 KeyDesk，或在开发者选项中开启「禁止权限监控」）"
                    ShizukuAvailability.PERMISSION_REQUIRED -> "状态：Shizuku 已运行，尚未向 KeyDesk 授权"
                    ShizukuAvailability.READY -> "状态：已就绪（按需执行，平时 0 常驻后台）"
                }
                Text(shizukuDesc, style = MaterialTheme.typography.bodySmall)

                FlowRowCompact {
                    if (shizukuStatus == ShizukuAvailability.PERMISSION_REQUIRED) {
                        Button(onClick = onRequestShizukuPermission) {
                            Text("授权 Shizuku")
                        }
                    }
                    OutlinedButton(onClick = onTestClearRecents) {
                        Text("立即测试清后台")
                    }
                    OutlinedButton(onClick = { showWhitelistDialog = true }) {
                        Text("保护白名单 (${settings.recentsProtectedPackages.size})")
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
                Text("键位与外观备份", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "当前已保存 ${settings.bindings.size} 条快捷键绑定；支持文件备份（无需存储权限）与剪贴板快速迁移",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRowCompact {
                    OutlinedButton(onClick = onExportConfigFile) {
                        Text("导出文件 (.json)")
                    }
                    OutlinedButton(onClick = onImportConfigFile) {
                        Text("导入文件 (.json)")
                    }
                }
                FlowRowCompact {
                    OutlinedButton(onClick = onExportConfigClipboard) {
                        Text("复制到剪贴板")
                    }
                    OutlinedButton(onClick = onImportConfigClipboard) {
                        Text("从剪贴板导入")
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
        title = { Text("清后台保护白名单") },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "KeyDesk、Shizuku、HomeSnap 与系统桌面始终受保护；勾选的应用也会在清后台时跳过。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("搜索应用") },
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
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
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
    var search by remember { mutableStateOf("") }
    var onlyBound by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<BindingTarget?>(null) }
    var expandedAppKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showAddUriDialog by remember { mutableStateOf(false) }
    var editingUriBinding by remember { mutableStateOf<KeyBinding?>(null) }

    val clearRecentsTarget = remember {
        BindingTarget.SystemActionTarget(SystemActionId.CLEAR_RECENTS)
    }

    val systemActionBindings = remember(settings.bindings) {
        settings.bindings.filter {
            val t = it.target
            t is BindingTarget.SystemActionTarget && t.actionId == SystemActionId.CLEAR_RECENTS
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
                            Icon(Icons.Filled.Clear, contentDescription = "清空")
                        }
                    }
                },
                placeholder = { Text("搜索应用名、包名或快捷方式（如 微信 / 扫一扫）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !onlyBound,
                    onClick = { onlyBound = false },
                    label = { Text("全部 (${installedApps.size})") }
                )
                FilterChip(
                    selected = onlyBound,
                    onClick = { onlyBound = true },
                    label = { Text("已绑定 (${settings.bindings.size})") }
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
                                    text = "将 KeyDesk 设为默认桌面后，即可展开绑定微信/支付宝/TIM 等应用的「扫一扫 / 付款码」长按快捷方式。",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onOpenDefaultHomeSettings) {
                                    Text("去设置")
                                }
                            }
                        }
                    }
                }

                // Pinned built-in Clear Recents action
                if (!onlyBound || systemActionBindings.isNotEmpty()) {
                    item(key = "sys_clear_recents") {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingTarget = clearRecentsTarget },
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
                                        Text(
                                            text = SystemActionId.CLEAR_RECENTS.displayTitle(),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "内置系统动作 · 推荐绑定 ht",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "点击设置",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (systemActionBindings.isNotEmpty()) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        systemActionBindings.forEach { b ->
                                            BindingBadgeChip(b)
                                        }
                                    }
                                }
                            }
                        }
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
                                        Text("网页 / 协议链接（实验性）", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "绑定常用网址（https://...）或应用协议（如支付宝扫一扫）；支持即时测试",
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
                                        Text("新增", fontSize = 12.sp)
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
                                                    contentDescription = "测试打开",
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
                                AppIconThumbnail(drawable = appItem.icon, label = appItem.displayLabel)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = appItem.displayLabel,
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
                                                    text = "分身",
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
                                        " · 已绑 ${shortcutBindings.size}"
                                    } else {
                                        ""
                                    }
                                    Text(
                                        text = "长按快捷方式 (${appItem.shortcuts.size})$boundCountText",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (isExpanded) "收起 ▴" else "展开 ▾",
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
                                            val target = shortcut.toShortcutTarget(appItem.displayLabel)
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
                                                        contentDescription = "测试快捷方式",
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
        title = { Text("设置快捷键 · ${target.displayLabel()}") },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (existingForTarget.isNotEmpty()) {
                    Text("已绑定快捷键（点击垃圾桶移除）：", style = MaterialTheme.typography.labelMedium)
                    existingForTarget.forEach { b ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val desc = buildString {
                                append(KeyBindingValidator.formatDisplayBadge(b.keyCode))
                                if (b.customShortLabel.isNotBlank()) append(" · 标签「${b.customShortLabel}」")
                            }
                            Text(desc, fontWeight = FontWeight.Medium)
                            IconButton(onClick = { onDelete(b.keyCode) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "移除")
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
                    label = { Text("输入快捷键") },
                    placeholder = { Text("单键(w)、双键(v1/v2/ht) 或 f1~f10") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (target is BindingTarget.SystemActionTarget && target.actionId == SystemActionId.CLEAR_RECENTS) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SuggestionChip(
                            onClick = { rawCode = "ht" },
                            label = { Text("快捷填入 ht") }
                        )
                    }
                }

                if (triggerType != null) {
                    val modeHint = when (triggerType) {
                        TriggerType.SINGLE_ENTER -> "识别为：单键 + 回车触发"
                        TriggerType.DOUBLE_INSTANT -> "识别为：双键直接触发（无需回车）"
                        TriggerType.FUNCTION_KEY -> "识别为：F 功能单键直达"
                    }
                    Text(modeHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                } else if (rawCode.isNotBlank()) {
                    Text(
                        text = "请输入 1~2 位字母/数字（a-z, 0-9），或 f1~f10",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (triggerType == TriggerType.FUNCTION_KEY) {
                    OutlinedTextField(
                        value = customShortLabel,
                        onValueChange = { if (it.length <= 4) customShortLabel = it },
                        label = { Text("可选：自定义短标签（1~2字）") },
                        placeholder = { Text("如：微1、相机；留空显示 ${normalized?.uppercase()}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (conflict != null) {
                    Text(
                        text = "注意：${conflict.keyCode.uppercase()} 当前已绑定「${conflict.target.displayLabel()}」，保存后将覆盖原绑定。",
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
                Text("保存绑定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialBinding == null) "新增网页 / 协议链接" else "编辑网页 / 协议链接") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "常用模板（点击填入）：",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UriLinkValidator.presets.forEach { preset ->
                        SuggestionChip(
                            onClick = {
                                if (title.isBlank() || UriLinkValidator.presets.any { it.title == title }) {
                                    title = preset.title
                                }
                                rawUri = preset.uri
                            },
                            label = { Text(preset.title, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 24) title = it },
                    label = { Text("名称") },
                    placeholder = { Text("例如：支付宝扫一扫 / B站") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = rawUri,
                    onValueChange = { if (it.length <= 1024) rawUri = it },
                    label = { Text("链接或协议") },
                    placeholder = { Text("https://... 或 alipayqr://...") },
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
                            Text("测试打开 (${uriValidation.scheme})")
                        }
                    }

                    is UriValidationResult.Invalid -> {
                        if (rawUri.isNotBlank()) {
                            Text(
                                text = uriValidation.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = rawCode,
                    onValueChange = { input -> if (input.length <= 3) rawCode = input },
                    label = { Text("快捷键") },
                    placeholder = { Text("例如 s0、b1 或 f1~f10") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (triggerType != null) {
                    val modeHint = when (triggerType) {
                        TriggerType.SINGLE_ENTER -> "识别为：单键 + 回车触发"
                        TriggerType.DOUBLE_INSTANT -> "识别为：双键直接触发（无需回车）"
                        TriggerType.FUNCTION_KEY -> "识别为：F 功能单键直达"
                    }
                    Text(modeHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                } else if (rawCode.isNotBlank()) {
                    Text(
                        text = "请输入 1~2 位字母/数字（a-z, 0-9），或 f1~f10",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (triggerType == TriggerType.FUNCTION_KEY) {
                    OutlinedTextField(
                        value = customShortLabel,
                        onValueChange = { if (it.length <= 4) customShortLabel = it },
                        label = { Text("可选：自定义短标签（1~2字）") },
                        placeholder = { Text("如：扫码；留空显示 ${normalizedKey?.uppercase()}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (conflict != null) {
                    Text(
                        text = "注意：${conflict.keyCode.uppercase()} 当前已绑定「${conflict.target.displayLabel()}」，保存后将覆盖原绑定。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Text(
                    text = "实验性提示：自定义协议依赖目标应用是否开放入口及系统路由支持，并非所有分身或冷门协议都能直达。",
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
                Text("保存绑定")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialBinding != null) {
                    TextButton(onClick = { onDelete(initialBinding.keyCode) }) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("取消")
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onOpenLivePreview,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("在真实动态壁纸上实时预览与拖拽调节")
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("键盘材质与边框风格", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = appearance.stylePreset == KeyboardStylePreset.SMOKED_BORDER,
                        onClick = { onApplyPreset(KeyboardStylePreset.SMOKED_BORDER) },
                        label = { Text("烟熏微框（推荐）") }
                    )
                    FilterChip(
                        selected = appearance.stylePreset == KeyboardStylePreset.FRAMELESS_SHADOW,
                        onClick = { onApplyPreset(KeyboardStylePreset.FRAMELESS_SHADOW) },
                        label = { Text("无框微影") }
                    )
                    FilterChip(
                        selected = appearance.stylePreset == KeyboardStylePreset.WIREFRAME,
                        onClick = { onApplyPreset(KeyboardStylePreset.WIREFRAME) },
                        label = { Text("极细线框") }
                    )
                }

                SettingSlider("按键底色透明度", appearance.keyBgAlpha, 0f..0.65f, "${(appearance.keyBgAlpha * 100).roundToInt()}%") { v ->
                    onUpdateSettings { it.copy(appearance = it.appearance.copy(keyBgAlpha = v)) }
                }
                SettingSlider("边框透明度", appearance.keyBorderAlpha, 0f..0.75f, "${(appearance.keyBorderAlpha * 100).roundToInt()}%") { v ->
                    onUpdateSettings { it.copy(appearance = it.appearance.copy(keyBorderAlpha = v)) }
                }
                SettingSlider("字符透明度", appearance.keyTextAlpha, 0.15f..1f, "${(appearance.keyTextAlpha * 100).roundToInt()}%") { v ->
                    onUpdateSettings { it.copy(appearance = it.appearance.copy(keyTextAlpha = v)) }
                }
                SettingSlider("字符大小缩放", appearance.keyFontScale, 0.70f..1.40f, "${(appearance.keyFontScale * 100).roundToInt()}%") { v ->
                    onUpdateSettings { it.copy(appearance = it.appearance.copy(keyFontScale = v)) }
                }
                SettingSlider("键盘宽度", appearance.widthFraction, 0.60f..1f, "${(appearance.widthFraction * 100).roundToInt()}%") { v ->
                    onUpdateSettings { it.copy(appearance = it.appearance.copy(widthFraction = v)) }
                }
                SettingSlider("按键高度", appearance.keyHeightDp, 32f..64f, "${appearance.keyHeightDp.roundToInt()} dp") { v ->
                    onUpdateSettings { it.copy(appearance = it.appearance.copy(keyHeightDp = v)) }
                }
                Text("键盘字体（含开源花体）", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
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
                        Text("导入本地字体 (.ttf / .otf)")
                    }
                    if (settings.customFontFileName.isNotBlank()) {
                        TextButton(onClick = onClearCustomFont) {
                            Text("清除「${settings.customFontFileName}」")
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
                Text("F1–Fn 单键快捷栏", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("启用 F1–Fn 快捷行/列")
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
                            label = { Text("顶部") }
                        )
                        FilterChip(
                            selected = appearance.functionBarPosition == FunctionBarPosition.BOTTOM,
                            onClick = {
                                onUpdateSettings { it.copy(appearance = it.appearance.copy(functionBarPosition = FunctionBarPosition.BOTTOM)) }
                            },
                            label = { Text("底部") }
                        )
                        FilterChip(
                            selected = appearance.functionBarPosition == FunctionBarPosition.LEFT,
                            onClick = {
                                onUpdateSettings { it.copy(appearance = it.appearance.copy(functionBarPosition = FunctionBarPosition.LEFT)) }
                            },
                            label = { Text("左侧") }
                        )
                        FilterChip(
                            selected = appearance.functionBarPosition == FunctionBarPosition.RIGHT,
                            onClick = {
                                onUpdateSettings { it.copy(appearance = it.appearance.copy(functionBarPosition = FunctionBarPosition.RIGHT)) }
                            },
                            label = { Text("右侧") }
                        )
                        FilterChip(
                            selected = appearance.functionBarPosition == FunctionBarPosition.SPLIT_SIDES,
                            onClick = {
                                onUpdateSettings { it.copy(appearance = it.appearance.copy(functionBarPosition = FunctionBarPosition.SPLIT_SIDES)) }
                            },
                            label = { Text("左右平分") }
                        )
                    }
                    if (appearance.functionBarPosition == FunctionBarPosition.SPLIT_SIDES) {
                        Text(
                            text = "提示：左右平分时单键较窄，建议将键盘宽度调至 95%～100%。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SettingSlider(
                        title = "F 键数量 (Fn)",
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
                Text("交互与壁纸适配", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                Text("明暗配色模式", style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = appearance.colorToneMode == ColorToneMode.AUTO_WALLPAPER,
                        onClick = {
                            onUpdateSettings { it.copy(appearance = it.appearance.copy(colorToneMode = ColorToneMode.AUTO_WALLPAPER)) }
                        },
                        label = { Text("自动适配壁纸") }
                    )
                    FilterChip(
                        selected = appearance.colorToneMode == ColorToneMode.LIGHT_TEXT,
                        onClick = {
                            onUpdateSettings { it.copy(appearance = it.appearance.copy(colorToneMode = ColorToneMode.LIGHT_TEXT)) }
                        },
                        label = { Text("浅字暗影") }
                    )
                    FilterChip(
                        selected = appearance.colorToneMode == ColorToneMode.DARK_TEXT,
                        onClick = {
                            onUpdateSettings { it.copy(appearance = it.appearance.copy(colorToneMode = ColorToneMode.DARK_TEXT)) }
                        },
                        label = { Text("深字亮影") }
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
                    Text("无操作待机自动淡化")
                    Switch(
                        checked = appearance.idleDimmingEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(appearance = it.appearance.copy(idleDimmingEnabled = checked)) }
                        }
                    )
                }
                if (appearance.idleDimmingEnabled) {
                    SettingSlider("待机淡化透明度", appearance.idleAlpha, 0.05f..0.80f, "${(appearance.idleAlpha * 100).roundToInt()}%") { v ->
                        onUpdateSettings { it.copy(appearance = it.appearance.copy(idleAlpha = v)) }
                    }
                    SettingSlider("进入待机延迟", appearance.idleDelaySeconds.toFloat(), 2f..10f, "${appearance.idleDelaySeconds} 秒") { v ->
                        onUpdateSettings { it.copy(appearance = it.appearance.copy(idleDelaySeconds = v.roundToInt().coerceIn(2, 10))) }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("显示首字符缓冲提示")
                    Switch(
                        checked = appearance.showBufferIndicator,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(appearance = it.appearance.copy(showBufferIndicator = checked)) }
                        }
                    )
                }

                SettingSlider(
                    title = "首字符自动清空超时",
                    value = settings.bufferTimeoutMs / 1000f,
                    range = 1.5f..8.0f,
                    displayValue = String.format(Locale.US, "%.1f 秒", settings.bufferTimeoutMs / 1000f)
                ) { v ->
                    onUpdateSettings { it.copy(bufferTimeoutMs = (v * 1000L).toLong().coerceIn(1500L, 8000L)) }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("按键触感震动反馈")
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
                    Text("桌面文本框（可选）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "在壁纸上展示自定义座右铭或装饰文字，支持横排与竖排",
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
                    label = { Text("展示文本（换行可分列显示）") },
                    placeholder = { Text("例如：清风徐来") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("排列方向", style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = textConfig.orientation == TextOrientation.HORIZONTAL,
                        onClick = { onUpdateDesktopText { it.copy(orientation = TextOrientation.HORIZONTAL) } },
                        label = { Text("横向") }
                    )
                    FilterChip(
                        selected = textConfig.orientation == TextOrientation.VERTICAL_RTL,
                        onClick = { onUpdateDesktopText { it.copy(orientation = TextOrientation.VERTICAL_RTL) } },
                        label = { Text("竖排 (右→左)") }
                    )
                    FilterChip(
                        selected = textConfig.orientation == TextOrientation.VERTICAL_LTR,
                        onClick = { onUpdateDesktopText { it.copy(orientation = TextOrientation.VERTICAL_LTR) } },
                        label = { Text("竖排 (左→右)") }
                    )
                }

                Text("文本字体", style = MaterialTheme.typography.bodyMedium)
                FontFamilyPicker(
                    selected = textConfig.fontId,
                    onSelect = { fontId -> onUpdateDesktopText { it.copy(fontId = fontId) } },
                    customFontFileName = customFontFileName,
                    customFontRevision = customFontRevision
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onImportCustomFont) {
                        Text("导入本地字体 (.ttf / .otf)")
                    }
                    if (customFontFileName.isNotBlank()) {
                        TextButton(onClick = onClearCustomFont) {
                            Text("清除「$customFontFileName」")
                        }
                    }
                }
                Text(
                    text = "导入的本地中文字体同样可在上方「键盘字体」中选用，无需存储权限。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SettingSlider("文本字号", textConfig.fontSizeSp, 10f..48f, "${textConfig.fontSizeSp.roundToInt()} sp") { v ->
                    onUpdateDesktopText { it.copy(fontSizeSp = v) }
                }
                SettingSlider(
                    title = "字体加粗（适配细字体）",
                    value = textConfig.boldStrength,
                    range = 0f..3.0f,
                    displayValue = if (textConfig.boldStrength < 0.05f) {
                        "原字重"
                    } else {
                        String.format(Locale.US, "+%.1f", textConfig.boldStrength)
                    }
                ) { v ->
                    onUpdateDesktopText { it.copy(boldStrength = if (v < 0.08f) 0f else v) }
                }
                SettingSlider("文本透明度", textConfig.textAlpha, 0.15f..1f, "${(textConfig.textAlpha * 100).roundToInt()}%") { v ->
                    onUpdateDesktopText { it.copy(textAlpha = v) }
                }
                SettingSlider("字符间距", textConfig.letterSpacingSp, 0f..10f, "${textConfig.letterSpacingSp.roundToInt()} sp") { v ->
                    onUpdateDesktopText { it.copy(letterSpacingSp = v) }
                }

                Text("文本颜色", style = MaterialTheme.typography.bodyMedium)
                FilterChip(
                    selected = textConfig.customColorHex.isBlank(),
                    onClick = { onUpdateDesktopText { it.copy(customColorHex = "") } },
                    label = { Text("跟随壁纸明暗") }
                )
                ColorSwatchRow(
                    selectedHex = textConfig.customColorHex,
                    onSelectHex = { hex -> onUpdateDesktopText { it.copy(customColorHex = hex) } }
                )
                HexInputRow(
                    value = hexInput,
                    placeholder = "自定义色码，如 #FFFFFF",
                    onValueChange = { hexInput = it },
                    onApply = { hex -> onUpdateDesktopText { it.copy(customColorHex = hex) } }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("随键盘待机一起淡化")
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
                    Text("去真实壁纸预览页拖拽定位")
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
                    Text("桌面音乐频谱（实验性）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "需音频捕获（录音）权限；仅在桌面亮屏前台运行，切走或息屏立刻释放（0 后台耗电，0 联网）。受系统或蓝牙编码限制，不保证所有机型生效。",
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
                        "权限状态：已授权音频捕获（仅桌面可见时运行）"
                    } else {
                        "权限状态：尚未授予录音权限，开启后需授权方可读取频谱"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hasRecordAudioPermission) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )

                Text("频谱形态", style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = config.style == VisualizerStyle.BARS,
                        onClick = { onUpdate { it.copy(style = VisualizerStyle.BARS) } },
                        label = { Text("律动音频条") }
                    )
                    FilterChip(
                        selected = config.style == VisualizerStyle.RING,
                        onClick = { onUpdate { it.copy(style = VisualizerStyle.RING) } },
                        label = { Text("环形音圈") }
                    )
                }

                SettingSlider("频谱条数", config.barCount.toFloat(), 12f..64f, "${config.barCount} 条") { v ->
                    onUpdate { it.copy(barCount = v.roundToInt().coerceIn(12, 64)) }
                }
                if (config.style == VisualizerStyle.BARS) {
                    SettingSlider("频谱宽度", config.widthFraction, 0.30f..1f, "${(config.widthFraction * 100).roundToInt()}%") { v ->
                        onUpdate { it.copy(widthFraction = v) }
                    }
                    SettingSlider(
                        title = "频谱高度",
                        value = config.heightDp,
                        range = 36f..220f,
                        displayValue = "${config.heightDp.roundToInt()} dp"
                    ) { v ->
                        onUpdate { it.copy(heightDp = v) }
                    }
                } else {
                    SettingSlider(
                        title = "音圈内径",
                        value = config.ringInnerRadiusDp * 2f,
                        range = 48f..240f,
                        displayValue = "${(config.ringInnerRadiusDp * 2f).roundToInt()} dp"
                    ) { v ->
                        onUpdate { it.copy(ringInnerRadiusDp = (v / 2f).coerceIn(24f, 120f)) }
                    }
                    SettingSlider(
                        title = "外条最大长度",
                        value = config.ringBarLengthDp,
                        range = 12f..100f,
                        displayValue = "${config.ringBarLengthDp.roundToInt()} dp"
                    ) { v ->
                        onUpdate { it.copy(ringBarLengthDp = v.coerceIn(12f, 100f)) }
                    }
                }
                SettingSlider("跳动灵敏度", config.sensitivity, 0.4f..2.5f, "${(config.sensitivity * 100).roundToInt()}%") { v ->
                    onUpdate { it.copy(sensitivity = v) }
                }
                SettingSlider("透明度", config.alpha, 0.15f..1f, "${(config.alpha * 100).roundToInt()}%") { v ->
                    onUpdate { it.copy(alpha = v) }
                }

                Text("频谱颜色", style = MaterialTheme.typography.bodyMedium)
                FilterChip(
                    selected = config.customColorHex.isBlank(),
                    onClick = { onUpdate { it.copy(customColorHex = "") } },
                    label = { Text("自动主题色") }
                )
                ColorSwatchRow(
                    selectedHex = config.customColorHex,
                    onSelectHex = { hex -> onUpdate { it.copy(customColorHex = hex) } }
                )
                HexInputRow(
                    value = hexInput,
                    placeholder = "自定义色码，如 #6EE7B7",
                    onValueChange = { hexInput = it },
                    onApply = { hex -> onUpdate { it.copy(customColorHex = hex) } }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("对称镜像律动")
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
                    Text("无音乐时自动隐藏")
                    Switch(
                        checked = config.hideWhenSilent,
                        onCheckedChange = { checked -> onUpdate { it.copy(hideWhenSilent = checked) } }
                    )
                }

                OutlinedButton(
                    onClick = onOpenLivePreview,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("去真实壁纸预览页拖拽定位")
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
                        Icon(Icons.Filled.Clear, contentDescription = "清空")
                    }
                }
            },
            placeholder = { Text("搜索并打开未绑定快捷键的应用") },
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLaunchApp(appItem) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconThumbnail(drawable = appItem.icon, label = appItem.displayLabel)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = appItem.displayLabel,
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
                            contentDescription = "打开",
                            tint = MaterialTheme.colorScheme.primary
                        )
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
