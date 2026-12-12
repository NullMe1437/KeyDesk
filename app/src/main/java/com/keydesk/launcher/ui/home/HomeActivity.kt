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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.keydesk.launcher.KeyDeskApp
import com.keydesk.launcher.data.BindingTarget
import com.keydesk.launcher.data.SystemActionId
import com.keydesk.launcher.data.displayLabel
import com.keydesk.launcher.domain.KeyDispatchResult
import com.keydesk.launcher.domain.KeyEventInput
import com.keydesk.launcher.domain.KeyInputEngine
import com.keydesk.launcher.domain.LauncherStateController
import com.keydesk.launcher.shizuku.ClearRecentsResult
import com.keydesk.launcher.shizuku.ShizukuRecentsClient
import com.keydesk.launcher.ui.keyboard.KeyDeskKeyboard
import com.keydesk.launcher.ui.settings.SettingsActivity
import com.keydesk.launcher.ui.theme.rememberWallpaperPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
            window.isStatusBarContrastEnforced = false
        }

        val inventoryRepo = app.appInventoryRepository

        setContent {
            val settings by settingsRepo.settings.collectAsState()
            val palette = rememberWallpaperPalette(settings.appearance)
            val engine = remember { KeyInputEngine(settings.bindings) }
            val scope = rememberCoroutineScope()
            val view = LocalView.current

            var bufferedChar by remember { mutableStateOf<Char?>(null) }
            var statusMessage by remember { mutableStateOf<String?>(null) }
            var statusTriggerId by remember { mutableLongStateOf(0L) }

            fun showStatus(msg: String) {
                statusMessage = msg
                statusTriggerId = System.currentTimeMillis()
            }

            LaunchedEffect(settings.bindings) {
                engine.updateBindings(settings.bindings)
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
                if (bufferedChar != null) {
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
                        showStatus("未绑定: ${result.attemptedCode.uppercase()}")
                    }

                    is KeyDispatchResult.Trigger -> {
                        bufferedChar = null
                        when (val target = result.target) {
                            is BindingTarget.AppTarget -> {
                                val ok = inventoryRepo.launchApp(target)
                                if (!ok) {
                                    showStatus("未能打开 ${target.displayLabel()}")
                                }
                            }

                            is BindingTarget.SystemActionTarget -> {
                                when (target.actionId) {
                                    SystemActionId.CLEAR_RECENTS -> {
                                        scope.launch {
                                            showStatus("正在清理后台...")
                                            when (val res = ShizukuRecentsClient.clearRecentsOnDemand(
                                                this@HomeActivity,
                                                settings.recentsProtectedPackages
                                            )) {
                                                is ClearRecentsResult.Success -> {
                                                    if (res.removedCount > 0) {
                                                        showStatus("已清理 ${res.removedCount} 个后台任务")
                                                    } else {
                                                        showStatus("后台已无可清理任务")
                                                    }
                                                }

                                                ClearRecentsResult.ShizukuNotRunning -> {
                                                    showStatus("Shizuku 未运行，无法清后台")
                                                }

                                                ClearRecentsResult.PermissionRequired -> {
                                                    showStatus("请先在 KeyDesk 设置中授权 Shizuku")
                                                }

                                                is ClearRecentsResult.Failed -> {
                                                    showStatus("清理失败: ${res.reason}")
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

            val keyboardAlignment = BiasAlignment(
                horizontalBias = (settings.appearance.offsetXFraction * 2f).coerceIn(-1f, 1f),
                verticalBias = (settings.appearance.offsetYFraction * 2f).coerceIn(-1f, 1f)
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                // Floating status toast pill at top
                AnimatedVisibility(
                    visible = statusMessage != null,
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

                KeyDeskKeyboard(
                    config = settings.appearance,
                    palette = palette,
                    bindings = settings.bindings,
                    bufferedChar = bufferedChar,
                    bufferTimeoutMs = settings.bufferTimeoutMs,
                    escapeHoldSeconds = settings.escapeHoldSeconds,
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
                    modifier = Modifier.align(keyboardAlignment)
                )
            }
        }
    }
}
