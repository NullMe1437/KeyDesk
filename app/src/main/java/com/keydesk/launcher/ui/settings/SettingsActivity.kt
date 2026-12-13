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
import com.keydesk.launcher.R
import com.keydesk.launcher.data.AppThemeMode
import com.keydesk.launcher.data.CustomFontManager
import com.keydesk.launcher.data.FontImportException
import com.keydesk.launcher.data.InstalledAppItem
import com.keydesk.launcher.data.KeyFontId
import com.keydesk.launcher.domain.LauncherStateController
import com.keydesk.launcher.shizuku.ClearRecentsResult
import com.keydesk.launcher.shizuku.ShizukuAvailability
import com.keydesk.launcher.shizuku.ShizukuRecentsClient
import com.keydesk.launcher.ui.i18n.LocalLocalizedResources
import com.keydesk.launcher.ui.i18n.ProvideLocalizedResources
import com.keydesk.launcher.ui.i18n.localizedDisplayLabel
import com.keydesk.launcher.ui.i18n.localizedLabel
import com.keydesk.launcher.ui.i18n.localizedMessage
import com.keydesk.launcher.ui.i18n.localizedReason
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
                ProvideLocalizedResources(settings.appLanguage) {
                    val res = LocalLocalizedResources.current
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
                                } ?: error(res.getString(R.string.snack_target_file_unwritable))
                            }.onSuccess {
                                snackbarMessage = res.getString(R.string.snack_export_success)
                            }.onFailure { err ->
                                snackbarMessage = res.getString(
                                    R.string.snack_export_failed_fmt,
                                    err.message ?: res.getString(R.string.unknown_error)
                                )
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
                                    ?: error(res.getString(R.string.snack_target_file_unreadable))
                                settingsRepo.importFromJson(raw).getOrThrow()
                            }.onSuccess { restored ->
                                snackbarMessage = res.getString(
                                    R.string.snack_import_success_fmt,
                                    restored.bindings.size
                                )
                            }.onFailure {
                                snackbarMessage = res.getString(R.string.snack_import_invalid)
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
                                    snackbarMessage = res.getString(R.string.snack_font_imported_fmt, fileName)
                                }.onFailure { err ->
                                    val detail = if (err is FontImportException) {
                                        err.code.localizedMessage(res)
                                    } else {
                                        err.message ?: res.getString(R.string.unknown_error)
                                    }
                                    snackbarMessage = res.getString(R.string.snack_font_import_failed_fmt, detail)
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
                            snackbarMessage = res.getString(R.string.snack_visualizer_enabled)
                        } else {
                            settingsRepo.updateSettings {
                                it.copy(audioVisualizer = it.audioVisualizer.copy(enabled = false))
                            }
                            snackbarMessage = res.getString(R.string.snack_visualizer_perm_needed)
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
                                    snackbarMessage = res.getString(R.string.snack_desktop_enabled)
                                }
                            } else {
                                LauncherStateController.disableDesktopMode(this, settingsRepo)
                                refreshSystemStates()
                                snackbarMessage = res.getString(R.string.snack_desktop_disabled)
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
                                snackbarMessage = res.getString(R.string.snack_shizuku_open_first)
                            }
                            refreshSystemStates()
                        },
                        onTestClearRecents = {
                            scope.launch {
                                snackbarMessage = res.getString(R.string.snack_testing_clear_recents)
                                when (val resClear = ShizukuRecentsClient.clearRecentsOnDemand(
                                    this@SettingsActivity,
                                    settings.recentsProtectedPackages
                                )) {
                                    is ClearRecentsResult.Success -> {
                                        snackbarMessage = res.getString(
                                            R.string.snack_test_clear_success_fmt,
                                            resClear.removedCount
                                        )
                                    }

                                    ClearRecentsResult.ShizukuNotRunning -> {
                                        snackbarMessage = res.getString(R.string.snack_test_shizuku_not_running)
                                    }

                                    ClearRecentsResult.PermissionRequired -> {
                                        snackbarMessage = res.getString(R.string.snack_test_shizuku_no_perm)
                                    }

                                    is ClearRecentsResult.Failed -> {
                                        snackbarMessage = res.getString(
                                            R.string.snack_test_clear_failed_fmt,
                                            resClear.localizedReason(res)
                                        )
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
                                snackbarMessage = res.getString(
                                    R.string.home_launch_failed_fmt,
                                    appItem.localizedDisplayLabel(res)
                                )
                            }
                        },
                        onLaunchShortcut = { target ->
                            if (!inventoryRepo.hasShortcutHostPermission()) {
                                snackbarMessage = res.getString(R.string.home_shortcut_need_default)
                            } else if (!inventoryRepo.launchShortcut(target)) {
                                snackbarMessage = res.getString(
                                    R.string.home_launch_failed_fmt,
                                    target.localizedLabel(res)
                                )
                            }
                        },
                        onTestUriLink = { target ->
                            if (!inventoryRepo.launchUriLink(target)) {
                                snackbarMessage = res.getString(R.string.snack_uri_open_failed)
                            }
                        },
                        onUpsertBinding = { binding ->
                            settingsRepo.upsertBinding(binding)
                            snackbarMessage = res.getString(
                                R.string.snack_binding_saved_fmt,
                                binding.keyCode.uppercase()
                            )
                        },
                        onRemoveBinding = { keyCode ->
                            settingsRepo.removeBinding(keyCode)
                            snackbarMessage = res.getString(
                                R.string.snack_binding_removed_fmt,
                                keyCode.uppercase()
                            )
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
                            snackbarMessage = res.getString(R.string.snack_clipboard_copied)
                        },
                        onImportConfigClipboard = {
                            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val raw = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
                            if (raw.isBlank()) {
                                snackbarMessage = res.getString(R.string.snack_clipboard_empty)
                            } else {
                                settingsRepo.importFromJson(raw)
                                    .onSuccess { restored ->
                                        snackbarMessage = res.getString(
                                            R.string.snack_clipboard_import_ok_fmt,
                                            restored.bindings.size
                                        )
                                    }
                                    .onFailure {
                                        snackbarMessage = res.getString(R.string.snack_clipboard_import_invalid)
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
                            snackbarMessage = res.getString(R.string.snack_custom_font_cleared)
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
}
