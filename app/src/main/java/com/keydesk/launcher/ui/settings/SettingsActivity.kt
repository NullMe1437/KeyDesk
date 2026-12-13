package com.keydesk.launcher.ui.settings

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.keydesk.launcher.KeyDeskApp
import com.keydesk.launcher.data.AppThemeMode
import com.keydesk.launcher.data.BindingTarget
import com.keydesk.launcher.data.CustomFontManager
import com.keydesk.launcher.data.InstalledAppItem
import com.keydesk.launcher.data.KeyFontId
import com.keydesk.launcher.data.displayLabel
import com.keydesk.launcher.domain.LauncherStateController
import com.keydesk.launcher.shizuku.ClearRecentsResult
import com.keydesk.launcher.shizuku.ShizukuAvailability
import com.keydesk.launcher.shizuku.ShizukuRecentsClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

class SettingsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as KeyDeskApp
        val settingsRepo = app.settingsRepository
        val inventoryRepo = app.appInventoryRepository

        setContent {
            val settings by settingsRepo.settings.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (settings.appThemeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }
            val colorScheme = if (darkTheme) darkColorScheme() else lightColorScheme()

            MaterialTheme(colorScheme = colorScheme) {
                val scope = rememberCoroutineScope()
                val lifecycleOwner = LocalLifecycleOwner.current

                var installedApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
                var appsLoading by remember { mutableStateOf(true) }
                var desktopEnabled by remember {
                    mutableStateOf(LauncherStateController.isDesktopModeEnabled(this))
                }
                var isDefaultHome by remember {
                    mutableStateOf(LauncherStateController.isCurrentlyDefaultHome(this))
                }
                var hasShortcutHostPermission by remember {
                    mutableStateOf(inventoryRepo.hasShortcutHostPermission())
                }
                var shizukuStatus by remember {
                    mutableStateOf(ShizukuRecentsClient.getAvailability(this))
                }
                var hasRecordAudioPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                            PackageManager.PERMISSION_GRANTED
                    )
                }
                var snackbarMessage by remember { mutableStateOf<String?>(null) }

                fun refreshSystemStates() {
                    desktopEnabled = LauncherStateController.isDesktopModeEnabled(this)
                    isDefaultHome = LauncherStateController.isCurrentlyDefaultHome(this)
                    hasShortcutHostPermission = inventoryRepo.hasShortcutHostPermission()
                    shizukuStatus = ShizukuRecentsClient.getAvailability(this)
                    hasRecordAudioPermission = ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                }

                val homeRoleLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    refreshSystemStates()
                }

                val exportFileLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    if (uri != null) {
                        runCatching {
                            val json = settingsRepo.exportToJson()
                            contentResolver.openOutputStream(uri)?.use { stream ->
                                stream.write(json.toByteArray(Charsets.UTF_8))
                            } ?: error("无法写入目标文件")
                        }.onSuccess {
                            snackbarMessage = "已导出配置文件"
                        }.onFailure { err ->
                            snackbarMessage = "导出失败：${err.message ?: "未知错误"}"
                        }
                    }
                }

                val importFileLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        runCatching {
                            val raw = contentResolver.openInputStream(uri)
                                ?.bufferedReader(Charsets.UTF_8)
                                ?.use { it.readText() }
                                ?: error("无法读取所选文件")
                            settingsRepo.importFromJson(raw).getOrThrow()
                        }.onSuccess { restored ->
                            snackbarMessage = "配置导入成功（共 ${restored.bindings.size} 条绑定）"
                        }.onFailure {
                            snackbarMessage = "配置文件格式无效，导入失败"
                        }
                    }
                }

                val importCustomFontLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                CustomFontManager.importFromUri(this@SettingsActivity, uri)
                            }
                            result.onSuccess { fileName ->
                                settingsRepo.updateSettings { current ->
                                    current.copy(
                                        customFontFileName = fileName,
                                        customFontRevision = System.currentTimeMillis(),
                                        desktopText = if (current.desktopText.enabled) {
                                            current.desktopText.copy(fontId = KeyFontId.CUSTOM_LOCAL)
                                        } else {
                                            current.desktopText
                                        }
                                    )
                                }
                                snackbarMessage = "已导入字体：$fileName"
                            }.onFailure { err ->
                                snackbarMessage = "字体导入失败：${err.message ?: "格式不支持"}"
                            }
                        }
                    }
                }

                val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasRecordAudioPermission = granted
                    if (granted) {
                        settingsRepo.updateSettings {
                            it.copy(audioVisualizer = it.audioVisualizer.copy(enabled = true))
                        }
                        snackbarMessage = "已开启实验性音乐频谱组件"
                    } else {
                        settingsRepo.updateSettings {
                            it.copy(audioVisualizer = it.audioVisualizer.copy(enabled = false))
                        }
                        snackbarMessage = "需要音频捕获（录音）权限才能捕获频谱（仅桌面亮屏运行，不录音不联网）"
                    }
                }

                LaunchedEffect(hasShortcutHostPermission) {
                    appsLoading = true
                    installedApps = inventoryRepo.loadInstalledApps()
                    appsLoading = false
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            refreshSystemStates()
                        }
                    }
                    val shizukuListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
                        runOnUiThread {
                            shizukuStatus = if (grantResult == PackageManager.PERMISSION_GRANTED) {
                                ShizukuAvailability.READY
                            } else {
                                ShizukuRecentsClient.getAvailability(this@SettingsActivity)
                            }
                        }
                    }
                    val binderReceivedListener = Shizuku.OnBinderReceivedListener {
                        runOnUiThread { refreshSystemStates() }
                    }
                    val binderDeadListener = Shizuku.OnBinderDeadListener {
                        runOnUiThread { refreshSystemStates() }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    runCatching {
                        Shizuku.addRequestPermissionResultListener(shizukuListener)
                        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
                        Shizuku.addBinderDeadListener(binderDeadListener)
                    }
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        runCatching {
                            Shizuku.removeRequestPermissionResultListener(shizukuListener)
                            Shizuku.removeBinderReceivedListener(binderReceivedListener)
                            Shizuku.removeBinderDeadListener(binderDeadListener)
                        }
                    }
                }

                SettingsScreen(
                    settings = settings,
                    installedApps = installedApps,
                    appsLoading = appsLoading,
                    desktopEnabled = desktopEnabled,
                    isDefaultHome = isDefaultHome,
                    hasShortcutHostPermission = hasShortcutHostPermission,
                    shizukuStatus = shizukuStatus,
                    hasRecordAudioPermission = hasRecordAudioPermission,
                    snackbarMessage = snackbarMessage,
                    onConsumeSnackbar = { snackbarMessage = null },
                    onToggleDesktopMode = { enable ->
                        if (enable) {
                            LauncherStateController.enableDesktopMode(this, settingsRepo)
                            refreshSystemStates()
                            if (!isDefaultHome) {
                                val intent = LauncherStateController.createHomeRoleOrSettingsIntent(this)
                                runCatching { homeRoleLauncher.launch(intent) }
                            } else {
                                snackbarMessage = "已启用 KeyDesk 桌面模式"
                            }
                        } else {
                            LauncherStateController.disableDesktopMode(this, settingsRepo)
                            refreshSystemStates()
                            snackbarMessage = "已关闭桌面模式，并恢复系统桌面选项"
                        }
                    },
                    onOpenDefaultHomeSettings = {
                        if (!desktopEnabled) {
                            LauncherStateController.enableDesktopMode(this, settingsRepo)
                            refreshSystemStates()
                        }
                        val intent = LauncherStateController.createHomeRoleOrSettingsIntent(this)
                        runCatching { homeRoleLauncher.launch(intent) }
                    },
                    onRequestShizukuPermission = {
                        val requested = ShizukuRecentsClient.requestPermission()
                        if (!requested) {
                            snackbarMessage = "Shizuku 未运行，请先打开 Shizuku 激活"
                        }
                        refreshSystemStates()
                    },
                    onTestClearRecents = {
                        scope.launch {
                            snackbarMessage = "正在测试清理后台..."
                            when (val res = ShizukuRecentsClient.clearRecentsOnDemand(
                                this@SettingsActivity,
                                settings.recentsProtectedPackages
                            )) {
                                is ClearRecentsResult.Success -> {
                                    snackbarMessage = "测试完成：清理了 ${res.removedCount} 个后台任务"
                                }

                                ClearRecentsResult.ShizukuNotRunning -> {
                                    snackbarMessage = "Shizuku 未运行"
                                }

                                ClearRecentsResult.PermissionRequired -> {
                                    snackbarMessage = "尚未授予 Shizuku 权限"
                                }

                                is ClearRecentsResult.Failed -> {
                                    snackbarMessage = "测试失败：${res.reason}"
                                }
                            }
                            refreshSystemStates()
                        }
                    },
                    onOpenLivePreview = {
                        startActivity(Intent(this, LiveAppearancePreviewActivity::class.java))
                    },
                    onRefreshApps = {
                        scope.launch {
                            appsLoading = true
                            installedApps = inventoryRepo.loadInstalledApps()
                            appsLoading = false
                        }
                    },
                    onLaunchApp = { appItem ->
                        val ok = inventoryRepo.launchApp(appItem.toAppTarget())
                        if (!ok) {
                            snackbarMessage = "未能打开 ${appItem.displayLabel}"
                        }
                    },
                    onLaunchShortcut = { target ->
                        if (!inventoryRepo.hasShortcutHostPermission()) {
                            snackbarMessage = "请先将 KeyDesk 设为默认桌面以使用快捷方式"
                        } else if (!inventoryRepo.launchShortcut(target)) {
                            snackbarMessage = "未能打开 ${target.displayLabel()}"
                        }
                    },
                    onTestUriLink = { target ->
                        if (!inventoryRepo.launchUriLink(target)) {
                            snackbarMessage = "未能打开链接，请检查对应应用是否已安装或协议是否有效"
                        }
                    },
                    onUpsertBinding = { binding ->
                        settingsRepo.upsertBinding(binding)
                        snackbarMessage = "已绑定 ${binding.keyCode.uppercase()}"
                    },
                    onRemoveBinding = { keyCode ->
                        settingsRepo.removeBinding(keyCode)
                        snackbarMessage = "已移除 ${keyCode.uppercase()}"
                    },
                    onUpdateSettings = { transform ->
                        settingsRepo.updateSettings(transform)
                    },
                    onApplyPreset = { preset ->
                        settingsRepo.applyPreset(preset)
                    },
                    onExportConfigFile = {
                        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                        exportFileLauncher.launch("KeyDesk-backup-$stamp.json")
                    },
                    onImportConfigFile = {
                        importFileLauncher.launch(
                            arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")
                        )
                    },
                    onExportConfigClipboard = {
                        val json = settingsRepo.exportToJson()
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("KeyDeskConfig", json))
                        snackbarMessage = "配置已复制到剪贴板"
                    },
                    onImportConfigClipboard = {
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val raw = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
                        if (raw.isBlank()) {
                            snackbarMessage = "剪贴板为空，请先复制配置 JSON"
                        } else {
                            settingsRepo.importFromJson(raw)
                                .onSuccess { restored ->
                                    snackbarMessage = "剪贴板导入成功（共 ${restored.bindings.size} 条绑定）"
                                }
                                .onFailure {
                                    snackbarMessage = "剪贴板配置格式无效，导入失败"
                                }
                        }
                    },
                    onImportCustomFont = {
                        importCustomFontLauncher.launch(
                            arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream", "*/*")
                        )
                    },
                    onClearCustomFont = {
                        CustomFontManager.clearCustomFont(this)
                        settingsRepo.updateSettings { current ->
                            current.copy(
                                customFontFileName = "",
                                customFontRevision = System.currentTimeMillis(),
                                appearance = if (current.appearance.keyFontId == KeyFontId.CUSTOM_LOCAL) {
                                    current.appearance.copy(keyFontId = KeyFontId.SYSTEM_SANS)
                                } else {
                                    current.appearance
                                },
                                desktopText = if (current.desktopText.fontId == KeyFontId.CUSTOM_LOCAL) {
                                    current.desktopText.copy(fontId = KeyFontId.SYSTEM_SANS)
                                } else {
                                    current.desktopText
                                }
                            )
                        }
                        snackbarMessage = "已清除自定义本地字体"
                    },
                    onToggleVisualizer = { enable ->
                        if (!enable) {
                            settingsRepo.updateSettings {
                                it.copy(audioVisualizer = it.audioVisualizer.copy(enabled = false))
                            }
                        } else if (hasRecordAudioPermission) {
                            settingsRepo.updateSettings {
                                it.copy(audioVisualizer = it.audioVisualizer.copy(enabled = true))
                            }
                        } else {
                            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                )
            }
        }
    }
}
