package com.keydesk.launcher.ui.home

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.keydesk.launcher.KeyDeskApp
import com.keydesk.launcher.R
import com.keydesk.launcher.data.BindingTarget
import com.keydesk.launcher.data.InstalledAppItem
import com.keydesk.launcher.data.SystemActionId
import com.keydesk.launcher.data.hasOpenSettingsBinding
import com.keydesk.launcher.domain.KeyDispatchResult
import com.keydesk.launcher.domain.KeyEventInput
import com.keydesk.launcher.domain.KeyInputEngine
import com.keydesk.launcher.domain.LauncherStateController
import com.keydesk.launcher.shizuku.ClearRecentsResult
import com.keydesk.launcher.shizuku.ShizukuRecentsClient
import com.keydesk.launcher.ui.i18n.LocalLocalizedResources
import com.keydesk.launcher.ui.i18n.ProvideLocalizedResources
import com.keydesk.launcher.ui.i18n.localizedDisplayLabel
import com.keydesk.launcher.ui.i18n.localizedLabel
import com.keydesk.launcher.ui.i18n.localizedReason
import com.keydesk.launcher.ui.keyboard.KeyDeskKeyboard
import com.keydesk.launcher.ui.settings.SettingsActivity
import com.keydesk.launcher.ui.theme.rememberWallpaperPalette
import com.keydesk.launcher.ui.visualizer.AudioVisualizerWidget
import com.keydesk.launcher.ui.visualizer.rememberAudioVisualizerLevels
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

class HomeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as KeyDeskApp
        val settingsRepo = app.settingsRepository
        val initialSettings = settingsRepo.settings.value

        // Anti-lockout safety check on boot before rendering any UI
        if (LauncherStateController.shouldAutoRestoreOnBoot(this, initialSettings)) {
            LauncherStateController.disableDesktopMode(this, settingsRepo)
            LauncherStateController.returnToSystemHome(this)
            finish()
            return
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        val inventoryRepo = app.appInventoryRepository

        setContent {
            val settings by settingsRepo.settings.collectAsState()
            ProvideLocalizedResources(settings.appLanguage) {
                val res = LocalLocalizedResources.current
                val palette = rememberWallpaperPalette(settings.appearance)
                val engine = remember { KeyInputEngine(settings.bindings) }
                val scope = rememberCoroutineScope()
                val view = LocalView.current

                var bufferedChar by remember { mutableStateOf<Char?>(null) }
                var statusMessage by remember { mutableStateOf<String?>(null) }
                var statusTriggerId by remember { mutableLongStateOf(0L) }
                var drawerVisible by remember { mutableStateOf(false) }
                var drawerApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
                var drawerLoading by remember { mutableStateOf(false) }
                var keyboardIdleAlpha by remember { mutableFloatStateOf(1f) }
                val visualizerLevels by rememberAudioVisualizerLevels(
                    enabled = settings.audioVisualizer.enabled,
                    style = settings.audioVisualizer.style,
                    barCount = settings.audioVisualizer.barCount,
                    sensitivity = settings.audioVisualizer.sensitivity,
                    symmetric = settings.audioVisualizer.symmetric,
                    previewDemoFallback = false
                )

                fun showStatus(msg: String) {
                    statusMessage = msg
                    statusTriggerId = System.currentTimeMillis()
                }

                fun refreshDrawerApps() {
                    scope.launch {
                        drawerLoading = true
                        drawerApps = inventoryRepo.loadInstalledApps()
                        drawerLoading = false
                    }
                }

                LaunchedEffect(drawerVisible) {
                    if (drawerVisible && drawerApps.isEmpty()) {
                        refreshDrawerApps()
                    }
                }

                LaunchedEffect(settings.bindings) {
                    engine.updateBindings(settings.bindings)
                }

                LaunchedEffect(settings.swipeUpAppDrawerEnabled) {
                    if (!settings.swipeUpAppDrawerEnabled) {
                        drawerVisible = false
                    }
                }

                LaunchedEffect(bufferedChar, settings.bufferTimeoutMs) {
                    if (bufferedChar != null) {
                        delay(settings.bufferTimeoutMs)
                        engine.onEvent(KeyEventInput.Timeout)
                        bufferedChar = engine.bufferedChar
                    }
                }

                LaunchedEffect(statusTriggerId) {
                    if (statusTriggerId > 0L) {
                        delay(2000L)
                        statusMessage = null
                    }
                }

                BackHandler(enabled = true) {
                    if (drawerVisible) {
                        drawerVisible = false
                    } else if (bufferedChar != null) {
                        engine.onEvent(KeyEventInput.Backspace)
                        bufferedChar = engine.bufferedChar
                    }
                }

                fun handleInput(input: KeyEventInput) {
                    when (val result = engine.onEvent(input)) {
                        is KeyDispatchResult.Buffered -> {
                            bufferedChar = result.char
                        }

                        is KeyDispatchResult.Cleared, KeyDispatchResult.NoOp -> {
                            bufferedChar = engine.bufferedChar
                        }

                        is KeyDispatchResult.Unbound -> {
                            bufferedChar = null
                            if (settings.appearance.hapticFeedbackEnabled) {
                                val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    HapticFeedbackConstants.REJECT
                                } else {
                                    HapticFeedbackConstants.LONG_PRESS
                                }
                                view.performHapticFeedback(code)
                            }
                            showStatus(res.getString(R.string.home_unbound_fmt, result.attemptedCode.uppercase()))
                        }

                        is KeyDispatchResult.Trigger -> {
                            bufferedChar = null
                            when (val target = result.target) {
                                is BindingTarget.AppTarget -> {
                                    val ok = inventoryRepo.launchApp(target)
                                    if (!ok) {
                                        showStatus(res.getString(R.string.home_launch_failed_fmt, target.localizedLabel(res)))
                                    }
                                }

                                is BindingTarget.SystemActionTarget -> {
                                    when (target.actionId) {
                                        SystemActionId.CLEAR_RECENTS -> {
                                            scope.launch {
                                                showStatus(res.getString(R.string.home_clearing_recents))
                                                when (val resClear = ShizukuRecentsClient.clearRecentsOnDemand(
                                                    this@HomeActivity,
                                                    settings.recentsProtectedPackages
                                                )) {
                                                    is ClearRecentsResult.Success -> {
                                                        if (resClear.removedCount > 0) {
                                                            showStatus(
                                                                res.getString(
                                                                    R.string.home_cleared_recents_fmt,
                                                                    resClear.removedCount
                                                                )
                                                            )
                                                        } else {
                                                            showStatus(res.getString(R.string.home_no_recents_to_clear))
                                                        }
                                                    }

                                                    ClearRecentsResult.ShizukuNotRunning -> {
                                                        showStatus(res.getString(R.string.home_shizuku_not_running_short))
                                                    }

                                                    ClearRecentsResult.PermissionRequired -> {
                                                        showStatus(res.getString(R.string.home_shizuku_perm_required))
                                                    }

                                                    is ClearRecentsResult.Failed -> {
                                                        showStatus(
                                                            res.getString(
                                                                R.string.home_clear_failed_fmt,
                                                                resClear.localizedReason(res)
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        SystemActionId.OPEN_SETTINGS -> {
                                            bufferedChar = null
                                            engine.reset()
                                            startActivity(Intent(this@HomeActivity, SettingsActivity::class.java))
                                        }
                                    }
                                }

                                is BindingTarget.AppShortcutTarget -> {
                                    if (!inventoryRepo.hasShortcutHostPermission()) {
                                        showStatus(res.getString(R.string.home_shortcut_need_default))
                                    } else {
                                        val ok = inventoryRepo.launchShortcut(target)
                                        if (!ok) {
                                            showStatus(res.getString(R.string.home_launch_failed_fmt, target.localizedLabel(res)))
                                        }
                                    }
                                }

                                is BindingTarget.UriLinkTarget -> {
                                    val ok = inventoryRepo.launchUriLink(target)
                                    if (!ok) {
                                        showStatus(res.getString(R.string.home_uri_open_failed_fmt, target.localizedLabel(res)))
                                    }
                                }
                            }
                        }
                    }
                }

            val keyboardAlignment = BiasAlignment(
                horizontalBias = (settings.appearance.offsetXFraction * 2f).coerceIn(-1f, 1f),
                verticalBias = (settings.appearance.offsetYFraction * 2f).coerceIn(-1f, 1f)
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                // Layer 1: Outside-keyboard swipe-up gesture detector (with bottom & top edge exclusion)
                if (settings.swipeUpAppDrawerEnabled && !drawerVisible) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                val minEdgeBottomPx = 36.dp.toPx()
                                val minEdgeTopPx = 24.dp.toPx()
                                val triggerSwipePx = 56.dp.toPx()
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = true)
                                    val startY = down.position.y
                                    if (startY > size.height - minEdgeBottomPx || startY < minEdgeTopPx) {
                                        return@awaitEachGesture
                                    }
                                    val startX = down.position.x
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        val dy = startY - change.position.y
                                        val dx = abs(change.position.x - startX)
                                        if (dy > triggerSwipePx && dy > dx * 1.35f) {
                                            change.consume()
                                            bufferedChar = null
                                            engine.reset()
                                            drawerVisible = true
                                            break
                                        }
                                    }
                                }
                            }
                    )
                }

                // Experimental foreground-only audio visualizer (non-touch-blocking)
                if (settings.audioVisualizer.enabled) {
                    val vizAlignment = BiasAlignment(
                        horizontalBias = (settings.audioVisualizer.offsetXFraction * 2f).coerceIn(-1f, 1f),
                        verticalBias = (settings.audioVisualizer.offsetYFraction * 2f).coerceIn(-1f, 1f)
                    )
                    AudioVisualizerWidget(
                        config = settings.audioVisualizer,
                        levels = visualizerLevels,
                        palette = palette,
                        previewMode = false,
                        modifier = Modifier.align(vizAlignment)
                    )
                }

                // Desktop optional text box (non-touch-blocking)
                if (settings.desktopText.enabled && settings.desktopText.text.isNotBlank()) {
                    val textAlignment = BiasAlignment(
                        horizontalBias = (settings.desktopText.offsetXFraction * 2f).coerceIn(-1f, 1f),
                        verticalBias = (settings.desktopText.offsetYFraction * 2f).coerceIn(-1f, 1f)
                    )
                    DesktopTextWidget(
                        config = settings.desktopText,
                        palette = palette,
                        idleDimMultiplier = keyboardIdleAlpha,
                        customFontRevision = settings.customFontRevision,
                        modifier = Modifier.align(textAlignment)
                    )
                }

                // Floating status toast pill at top
                AnimatedVisibility(
                    visible = statusMessage != null && !drawerVisible,
                    enter = fadeIn(tween(120)),
                    exit = fadeOut(tween(220)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.pillBgColor)
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = statusMessage.orEmpty(),
                            color = palette.pillTextColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Layer 2: Keyboard box absorbs bounding-box hit-testing so swipes inside keyboard never open drawer
                Box(
                    modifier = Modifier
                        .align(keyboardAlignment)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                waitForUpOrCancellation()
                            }
                        }
                ) {
                    KeyDeskKeyboard(
                        config = settings.appearance,
                        palette = palette,
                        bindings = settings.bindings,
                        bufferedChar = bufferedChar,
                        bufferTimeoutMs = settings.bufferTimeoutMs,
                        escapeHoldSeconds = settings.escapeHoldSeconds,
                        longPressEnterOpensSettings = settings.longPressEnterOpensSettings || !settings.hasOpenSettingsBinding(),
                        previewMode = false,
                        onCharKey = { ch -> handleInput(KeyEventInput.CharKey(ch)) },
                        onFunctionKey = { idx -> handleInput(KeyEventInput.FunctionKey(idx)) },
                        onBackspace = { handleInput(KeyEventInput.Backspace) },
                        onEnter = { handleInput(KeyEventInput.Enter) },
                        onOpenSettings = {
                            bufferedChar = null
                            engine.reset()
                            startActivity(Intent(this@HomeActivity, SettingsActivity::class.java))
                        },
                        onEmergencyEscape = {
                            LauncherStateController.disableDesktopMode(this@HomeActivity, settingsRepo)
                            LauncherStateController.returnToSystemHome(this@HomeActivity)
                            finish()
                        },
                        customFontRevision = settings.customFontRevision,
                        onIdleAlphaChanged = { alpha -> keyboardIdleAlpha = alpha }
                    )
                }

                // Layer 3: Optional swipe-up app drawer overlay
                AppDrawerOverlay(
                    visible = drawerVisible,
                    apps = drawerApps,
                    loading = drawerLoading,
                    bindings = settings.bindings,
                    palette = palette,
                    appThemeMode = settings.appThemeMode,
                    onRefresh = { refreshDrawerApps() },
                    onLaunchApp = { appItem ->
                        drawerVisible = false
                        val ok = inventoryRepo.launchApp(appItem.toAppTarget())
                        if (!ok) {
                            showStatus(res.getString(R.string.home_launch_failed_fmt, appItem.localizedDisplayLabel(res)))
                        }
                    },
                    onOpenSettings = {
                        bufferedChar = null
                        engine.reset()
                        startActivity(Intent(this@HomeActivity, SettingsActivity::class.java))
                    },
                    onDismiss = { drawerVisible = false }
                )
            }
            }
        }
    }
}
