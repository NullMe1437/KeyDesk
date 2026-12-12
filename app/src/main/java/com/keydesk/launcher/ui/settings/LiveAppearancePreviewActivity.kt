package com.keydesk.launcher.ui.settings

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.keydesk.launcher.KeyDeskApp
import com.keydesk.launcher.data.ColorToneMode
import com.keydesk.launcher.data.FunctionBarPosition
import com.keydesk.launcher.data.KeyboardAppearanceConfig
import com.keydesk.launcher.data.KeyboardStylePreset
import com.keydesk.launcher.data.withPreset
import com.keydesk.launcher.ui.keyboard.KeyDeskKeyboard
import com.keydesk.launcher.ui.keyboard.KeyboardMath
import com.keydesk.launcher.ui.theme.rememberWallpaperPalette
import kotlin.math.roundToInt

class LiveAppearancePreviewActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        val repo = (application as KeyDeskApp).settingsRepository

        setContent {
            val settings by repo.settings.collectAsState()
            val config = settings.appearance
            val palette = rememberWallpaperPalette(config)
            var panelExpanded by remember { mutableStateOf(true) }

            fun updateConfig(transform: (KeyboardAppearanceConfig) -> KeyboardAppearanceConfig) {
                repo.updateSettings { current ->
                    current.copy(appearance = transform(current.appearance))
                }
            }

            MaterialTheme(colorScheme = darkColorScheme()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                ) {
                    // Drag-anywhere canvas over live wallpaper
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    updateConfig { current ->
                                        current.copy(
                                            offsetXFraction = KeyboardMath.clampOffsetX(
                                                current.offsetXFraction + (dragAmount.x / w)
                                            ),
                                            offsetYFraction = KeyboardMath.clampOffsetY(
                                                current.offsetYFraction + (dragAmount.y / h)
                                            )
                                        )
                                    }
                                }
                            }
                    ) {
                        val keyboardAlignment = BiasAlignment(
                            horizontalBias = (config.offsetXFraction * 2f).coerceIn(-1f, 1f),
                            verticalBias = (config.offsetYFraction * 2f).coerceIn(-1f, 1f)
                        )

                        Column(
                            modifier = Modifier.align(keyboardAlignment),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xB30F172A))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "在空白处或边框拖动调整键盘位置",
                                    color = Color(0xFFF8FAFC),
                                    fontSize = 11.sp
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .border(
                                        width = 1.dp,
                                        color = palette.accentColor.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .padding(4.dp)
                            ) {
                                KeyDeskKeyboard(
                                    config = config,
                                    palette = palette,
                                    bindings = settings.bindings,
                                    bufferedChar = null,
                                    bufferTimeoutMs = settings.bufferTimeoutMs,
                                    escapeHoldSeconds = settings.escapeHoldSeconds,
                                    previewMode = true,
                                    onCharKey = {},
                                    onFunctionKey = {},
                                    onBackspace = {},
                                    onEnter = {},
                                    onOpenSettings = {},
                                    onEmergencyEscape = {}
                                )
                            }
                        }
                    }

                    // Top floating action bar
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color(0xCC0F172A),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { panelExpanded = !panelExpanded }) {
                                    Text(if (panelExpanded) "收起参数" else "展开参数")
                                }
                                TextButton(
                                    onClick = {
                                        updateConfig { it.copy(offsetXFraction = 0f, offsetYFraction = 0.20f) }
                                    }
                                ) {
                                    Text("重置位置")
                                }
                            }
                        }

                        Button(onClick = { finish() }) {
                            Text("完成")
                        }
                    }

                    // Collapsible bottom parameter sheet
                    AnimatedVisibility(
                        visible = panelExpanded,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                    ) {
                        PreviewControlPanel(
                            config = config,
                            onSelectPreset = { preset ->
                                updateConfig { it.withPreset(preset) }
                            },
                            onUpdate = ::updateConfig
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreviewControlPanel(
    config: KeyboardAppearanceConfig,
    onSelectPreset: (KeyboardStylePreset) -> Unit,
    onUpdate: ((KeyboardAppearanceConfig) -> KeyboardAppearanceConfig) -> Unit
) {
    Surface(
        color = Color(0xDC111827),
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 320.dp)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "材质与风格预设",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFF8FAFC)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PresetChip("烟熏微框", config.stylePreset == KeyboardStylePreset.SMOKED_BORDER) {
                    onSelectPreset(KeyboardStylePreset.SMOKED_BORDER)
                }
                PresetChip("无框微影", config.stylePreset == KeyboardStylePreset.FRAMELESS_SHADOW) {
                    onSelectPreset(KeyboardStylePreset.FRAMELESS_SHADOW)
                }
                PresetChip("极细线框", config.stylePreset == KeyboardStylePreset.WIREFRAME) {
                    onSelectPreset(KeyboardStylePreset.WIREFRAME)
                }
            }

            PreviewSlider("按键底色透明度", config.keyBgAlpha, 0f..0.65f, "${(config.keyBgAlpha * 100).roundToInt()}%") { v ->
                onUpdate { it.copy(keyBgAlpha = v) }
            }
            PreviewSlider("边框透明度", config.keyBorderAlpha, 0f..0.75f, "${(config.keyBorderAlpha * 100).roundToInt()}%") { v ->
                onUpdate { it.copy(keyBorderAlpha = v) }
            }
            PreviewSlider("字符透明度", config.keyTextAlpha, 0.15f..1f, "${(config.keyTextAlpha * 100).roundToInt()}%") { v ->
                onUpdate { it.copy(keyTextAlpha = v) }
            }
            PreviewSlider("按键圆角", config.keyCornerRadiusDp, 0f..22f, "${config.keyCornerRadiusDp.roundToInt()} dp") { v ->
                onUpdate { it.copy(keyCornerRadiusDp = v) }
            }
            PreviewSlider("键盘宽度", config.widthFraction, 0.60f..1f, "${(config.widthFraction * 100).roundToInt()}%") { v ->
                onUpdate { it.copy(widthFraction = v) }
            }
            PreviewSlider("按键高度", config.keyHeightDp, 32f..64f, "${config.keyHeightDp.roundToInt()} dp") { v ->
                onUpdate { it.copy(keyHeightDp = v) }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("待机自动淡化", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                Switch(
                    checked = config.idleDimmingEnabled,
                    onCheckedChange = { checked -> onUpdate { it.copy(idleDimmingEnabled = checked) } }
                )
            }
            if (config.idleDimmingEnabled) {
                PreviewSlider("待机淡化透明度", config.idleAlpha, 0.05f..0.80f, "${(config.idleAlpha * 100).roundToInt()}%") { v ->
                    onUpdate { it.copy(idleAlpha = v) }
                }
            }

            Text("字色自适应模式", color = Color(0xFFE2E8F0), fontSize = 13.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PresetChip("自动壁纸", config.colorToneMode == ColorToneMode.AUTO_WALLPAPER) {
                    onUpdate { it.copy(colorToneMode = ColorToneMode.AUTO_WALLPAPER) }
                }
                PresetChip("浅字暗影", config.colorToneMode == ColorToneMode.LIGHT_TEXT) {
                    onUpdate { it.copy(colorToneMode = ColorToneMode.LIGHT_TEXT) }
                }
                PresetChip("深字亮影", config.colorToneMode == ColorToneMode.DARK_TEXT) {
                    onUpdate { it.copy(colorToneMode = ColorToneMode.DARK_TEXT) }
                }
            }

            KeyboardColorControls(
                config = config,
                onUpdate = onUpdate
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("F1–Fn 单键快捷栏", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                Switch(
                    checked = config.showFunctionBar,
                    onCheckedChange = { checked -> onUpdate { it.copy(showFunctionBar = checked) } }
                )
            }
            if (config.showFunctionBar) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PresetChip("放在顶部", config.functionBarPosition == FunctionBarPosition.TOP) {
                        onUpdate { it.copy(functionBarPosition = FunctionBarPosition.TOP) }
                    }
                    PresetChip("放在左侧", config.functionBarPosition == FunctionBarPosition.LEFT) {
                        onUpdate { it.copy(functionBarPosition = FunctionBarPosition.LEFT) }
                    }
                }
                PreviewSlider("F 键数量", config.functionKeyCount.toFloat(), 1f..10f, "${config.functionKeyCount} 个") { v ->
                    onUpdate { it.copy(functionKeyCount = v.roundToInt().coerceIn(1, 10)) }
                }
            }
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp) }
    )
}

@Composable
private fun PreviewSlider(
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
            Text(title, color = Color(0xFFE2E8F0), fontSize = 12.sp)
            Text(displayValue, color = Color(0xFF93C5FD), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
