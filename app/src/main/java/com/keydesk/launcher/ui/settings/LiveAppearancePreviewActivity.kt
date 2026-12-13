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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.keydesk.launcher.KeyDeskApp
import com.keydesk.launcher.data.AudioVisualizerConfig
import com.keydesk.launcher.data.ColorToneMode
import com.keydesk.launcher.data.DesktopTextConfig
import com.keydesk.launcher.data.FunctionBarPosition
import com.keydesk.launcher.data.KeyDeskSettings
import com.keydesk.launcher.data.KeyboardAppearanceConfig
import com.keydesk.launcher.data.KeyboardStylePreset
import com.keydesk.launcher.data.TextOrientation
import com.keydesk.launcher.data.VisualizerStyle
import com.keydesk.launcher.data.withPreset
import com.keydesk.launcher.ui.home.DesktopTextWidget
import com.keydesk.launcher.ui.keyboard.KeyDeskKeyboard
import com.keydesk.launcher.ui.keyboard.KeyboardMath
import com.keydesk.launcher.ui.theme.rememberWallpaperPalette
import com.keydesk.launcher.ui.visualizer.AudioVisualizerWidget
import com.keydesk.launcher.ui.visualizer.rememberAudioVisualizerLevels
import java.util.Locale
import kotlin.math.roundToInt

private enum class DragTarget {
    KEYBOARD,
    TEXT_BOX,
    VISUALIZER
}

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
            val desktopText = settings.desktopText
            val visualizerConfig = settings.audioVisualizer
            val palette = rememberWallpaperPalette(config)
            val visualizerLevels by rememberAudioVisualizerLevels(
                enabled = visualizerConfig.enabled,
                style = visualizerConfig.style,
                barCount = visualizerConfig.barCount,
                sensitivity = visualizerConfig.sensitivity,
                symmetric = visualizerConfig.symmetric,
                previewDemoFallback = true
            )
            var panelExpanded by remember { mutableStateOf(true) }
            var selectedPanelTab by remember { mutableIntStateOf(0) }
            var dragTarget by remember { mutableStateOf(DragTarget.KEYBOARD) }

            fun updateConfig(transform: (KeyboardAppearanceConfig) -> KeyboardAppearanceConfig) {
                repo.updateSettings { current ->
                    current.copy(appearance = transform(current.appearance))
                }
            }

            fun updateDesktopText(transform: (DesktopTextConfig) -> DesktopTextConfig) {
                repo.updateSettings { current ->
                    current.copy(desktopText = transform(current.desktopText))
                }
            }

            fun updateVisualizer(transform: (AudioVisualizerConfig) -> AudioVisualizerConfig) {
                repo.updateSettings { current ->
                    current.copy(audioVisualizer = transform(current.audioVisualizer))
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
                            .pointerInput(dragTarget, desktopText.enabled, visualizerConfig.enabled) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    when {
                                        dragTarget == DragTarget.TEXT_BOX && desktopText.enabled -> {
                                            updateDesktopText { current ->
                                                current.copy(
                                                    offsetXFraction = (current.offsetXFraction + (dragAmount.x / w)).coerceIn(-0.45f, 0.45f),
                                                    offsetYFraction = (current.offsetYFraction + (dragAmount.y / h)).coerceIn(-0.45f, 0.45f)
                                                )
                                            }
                                        }

                                        dragTarget == DragTarget.VISUALIZER && visualizerConfig.enabled -> {
                                            updateVisualizer { current ->
                                                current.copy(
                                                    offsetXFraction = (current.offsetXFraction + (dragAmount.x / w)).coerceIn(-0.45f, 0.45f),
                                                    offsetYFraction = (current.offsetYFraction + (dragAmount.y / h)).coerceIn(-0.45f, 0.45f)
                                                )
                                            }
                                        }

                                        else -> {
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
                                }
                            }
                    ) {
                        if (visualizerConfig.enabled) {
                            val vizAlignment = BiasAlignment(
                                horizontalBias = (visualizerConfig.offsetXFraction * 2f).coerceIn(-1f, 1f),
                                verticalBias = (visualizerConfig.offsetYFraction * 2f).coerceIn(-1f, 1f)
                            )
                            Box(
                                modifier = Modifier
                                    .align(vizAlignment)
                                    .then(
                                        if (dragTarget == DragTarget.VISUALIZER) {
                                            Modifier
                                                .border(1.dp, palette.accentColor.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                                                .padding(4.dp)
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                AudioVisualizerWidget(
                                    config = visualizerConfig,
                                    levels = visualizerLevels,
                                    palette = palette,
                                    previewMode = true
                                )
                            }
                        }

                        if (desktopText.enabled) {
                            val textAlignment = BiasAlignment(
                                horizontalBias = (desktopText.offsetXFraction * 2f).coerceIn(-1f, 1f),
                                verticalBias = (desktopText.offsetYFraction * 2f).coerceIn(-1f, 1f)
                            )
                            val previewTextConfig = if (desktopText.text.isBlank()) {
                                desktopText.copy(text = "桌面文本预览")
                            } else {
                                desktopText
                            }
                            Box(
                                modifier = Modifier
                                    .align(textAlignment)
                                    .then(
                                        if (dragTarget == DragTarget.TEXT_BOX) {
                                            Modifier
                                                .border(1.dp, palette.accentColor.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                                                .padding(2.dp)
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                DesktopTextWidget(
                                    config = previewTextConfig,
                                    palette = palette,
                                    customFontRevision = settings.customFontRevision
                                )
                            }
                        }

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
                                val dragHint = when {
                                    dragTarget == DragTarget.TEXT_BOX && desktopText.enabled ->
                                        "当前拖动：文本框（在空白处滑动定位）"

                                    dragTarget == DragTarget.VISUALIZER && visualizerConfig.enabled ->
                                        "当前拖动：音乐频谱（在空白处滑动定位）"

                                    else ->
                                        "当前拖动：键盘（在空白处滑动定位）"
                                }
                                Text(
                                    text = dragHint,
                                    color = Color(0xFFF8FAFC),
                                    fontSize = 11.sp
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .border(
                                        width = 1.dp,
                                        color = if (dragTarget == DragTarget.KEYBOARD) {
                                            palette.accentColor.copy(alpha = 0.65f)
                                        } else {
                                            Color.White.copy(alpha = 0.22f)
                                        },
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
                                    onEmergencyEscape = {},
                                    customFontRevision = settings.customFontRevision
                                )
                            }
                        }
                    }

                    // Top floating action bar
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                            when {
                                                dragTarget == DragTarget.TEXT_BOX && desktopText.enabled -> {
                                                    updateDesktopText { it.copy(offsetXFraction = 0f, offsetYFraction = -0.32f) }
                                                }

                                                dragTarget == DragTarget.VISUALIZER && visualizerConfig.enabled -> {
                                                    updateVisualizer { it.copy(offsetXFraction = 0f, offsetYFraction = -0.18f) }
                                                }

                                                else -> {
                                                    updateConfig { it.copy(offsetXFraction = 0f, offsetYFraction = 0.20f) }
                                                }
                                            }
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

                        if (desktopText.enabled || visualizerConfig.enabled) {
                            Surface(
                                color = Color(0xCC0F172A),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = dragTarget == DragTarget.KEYBOARD,
                                        onClick = { dragTarget = DragTarget.KEYBOARD },
                                        label = { Text("拖动：键盘", fontSize = 11.sp) }
                                    )
                                    if (desktopText.enabled) {
                                        FilterChip(
                                            selected = dragTarget == DragTarget.TEXT_BOX,
                                            onClick = { dragTarget = DragTarget.TEXT_BOX },
                                            label = { Text("拖动：文本框", fontSize = 11.sp) }
                                        )
                                    }
                                    if (visualizerConfig.enabled) {
                                        FilterChip(
                                            selected = dragTarget == DragTarget.VISUALIZER,
                                            onClick = { dragTarget = DragTarget.VISUALIZER },
                                            label = { Text("拖动：频谱", fontSize = 11.sp) }
                                        )
                                    }
                                }
                            }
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
                            settings = settings,
                            selectedTab = selectedPanelTab,
                            onSelectTab = { tab ->
                                selectedPanelTab = tab
                                dragTarget = when {
                                    tab == 1 && desktopText.enabled -> DragTarget.TEXT_BOX
                                    tab == 2 && visualizerConfig.enabled -> DragTarget.VISUALIZER
                                    else -> DragTarget.KEYBOARD
                                }
                            },
                            onSelectPreset = { preset ->
                                updateConfig { it.withPreset(preset) }
                            },
                            onUpdateConfig = ::updateConfig,
                            onUpdateDesktopText = ::updateDesktopText,
                            onUpdateVisualizer = ::updateVisualizer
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
    settings: KeyDeskSettings,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onSelectPreset: (KeyboardStylePreset) -> Unit,
    onUpdateConfig: ((KeyboardAppearanceConfig) -> KeyboardAppearanceConfig) -> Unit,
    onUpdateDesktopText: ((DesktopTextConfig) -> DesktopTextConfig) -> Unit,
    onUpdateVisualizer: ((AudioVisualizerConfig) -> AudioVisualizerConfig) -> Unit
) {
    val config = settings.appearance
    val textConfig = settings.desktopText
    val vizConfig = settings.audioVisualizer

    Surface(
        color = Color(0xDC111827),
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 330.dp)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PresetChip("键盘外观", selectedTab == 0) { onSelectTab(0) }
                PresetChip("桌面文本", selectedTab == 1) { onSelectTab(1) }
                PresetChip("音乐频谱", selectedTab == 2) { onSelectTab(2) }
            }

            when (selectedTab) {
                0 -> {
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
                        onUpdateConfig { it.copy(keyBgAlpha = v) }
                    }
                    PreviewSlider("边框透明度", config.keyBorderAlpha, 0f..0.75f, "${(config.keyBorderAlpha * 100).roundToInt()}%") { v ->
                        onUpdateConfig { it.copy(keyBorderAlpha = v) }
                    }
                    PreviewSlider("字符透明度", config.keyTextAlpha, 0.15f..1f, "${(config.keyTextAlpha * 100).roundToInt()}%") { v ->
                        onUpdateConfig { it.copy(keyTextAlpha = v) }
                    }
                    PreviewSlider("字符大小缩放", config.keyFontScale, 0.70f..1.40f, "${(config.keyFontScale * 100).roundToInt()}%") { v ->
                        onUpdateConfig { it.copy(keyFontScale = v) }
                    }
                    PreviewSlider("按键圆角", config.keyCornerRadiusDp, 0f..22f, "${config.keyCornerRadiusDp.roundToInt()} dp") { v ->
                        onUpdateConfig { it.copy(keyCornerRadiusDp = v) }
                    }
                    PreviewSlider("键盘宽度", config.widthFraction, 0.60f..1f, "${(config.widthFraction * 100).roundToInt()}%") { v ->
                        onUpdateConfig { it.copy(widthFraction = v) }
                    }
                    PreviewSlider("按键高度", config.keyHeightDp, 32f..64f, "${config.keyHeightDp.roundToInt()} dp") { v ->
                        onUpdateConfig { it.copy(keyHeightDp = v) }
                    }

                    Text("键盘字体", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    FontFamilyPicker(
                        selected = config.keyFontId,
                        onSelect = { fontId -> onUpdateConfig { it.copy(keyFontId = fontId) } },
                        customFontFileName = settings.customFontFileName,
                        customFontRevision = settings.customFontRevision
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("待机自动淡化", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                        Switch(
                            checked = config.idleDimmingEnabled,
                            onCheckedChange = { checked -> onUpdateConfig { it.copy(idleDimmingEnabled = checked) } }
                        )
                    }
                    if (config.idleDimmingEnabled) {
                        PreviewSlider("待机淡化透明度", config.idleAlpha, 0.05f..0.80f, "${(config.idleAlpha * 100).roundToInt()}%") { v ->
                            onUpdateConfig { it.copy(idleAlpha = v) }
                        }
                    }

                    Text("字色自适应模式", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PresetChip("自动壁纸", config.colorToneMode == ColorToneMode.AUTO_WALLPAPER) {
                            onUpdateConfig { it.copy(colorToneMode = ColorToneMode.AUTO_WALLPAPER) }
                        }
                        PresetChip("浅字暗影", config.colorToneMode == ColorToneMode.LIGHT_TEXT) {
                            onUpdateConfig { it.copy(colorToneMode = ColorToneMode.LIGHT_TEXT) }
                        }
                        PresetChip("深字亮影", config.colorToneMode == ColorToneMode.DARK_TEXT) {
                            onUpdateConfig { it.copy(colorToneMode = ColorToneMode.DARK_TEXT) }
                        }
                    }

                    KeyboardColorControls(
                        config = config,
                        onUpdate = onUpdateConfig
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("F1–Fn 单键快捷栏", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                        Switch(
                            checked = config.showFunctionBar,
                            onCheckedChange = { checked -> onUpdateConfig { it.copy(showFunctionBar = checked) } }
                        )
                    }
                    if (config.showFunctionBar) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PresetChip("顶部", config.functionBarPosition == FunctionBarPosition.TOP) {
                                onUpdateConfig { it.copy(functionBarPosition = FunctionBarPosition.TOP) }
                            }
                            PresetChip("底部", config.functionBarPosition == FunctionBarPosition.BOTTOM) {
                                onUpdateConfig { it.copy(functionBarPosition = FunctionBarPosition.BOTTOM) }
                            }
                            PresetChip("左侧", config.functionBarPosition == FunctionBarPosition.LEFT) {
                                onUpdateConfig { it.copy(functionBarPosition = FunctionBarPosition.LEFT) }
                            }
                            PresetChip("右侧", config.functionBarPosition == FunctionBarPosition.RIGHT) {
                                onUpdateConfig { it.copy(functionBarPosition = FunctionBarPosition.RIGHT) }
                            }
                            PresetChip("左右平分", config.functionBarPosition == FunctionBarPosition.SPLIT_SIDES) {
                                onUpdateConfig { it.copy(functionBarPosition = FunctionBarPosition.SPLIT_SIDES) }
                            }
                        }
                        PreviewSlider("F 键数量", config.functionKeyCount.toFloat(), 1f..10f, "${config.functionKeyCount} 个") { v ->
                            onUpdateConfig { it.copy(functionKeyCount = v.roundToInt().coerceIn(1, 10)) }
                        }
                    }
                }

                1 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("启用桌面文本框", color = Color(0xFFF8FAFC), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = textConfig.enabled,
                            onCheckedChange = { checked -> onUpdateDesktopText { it.copy(enabled = checked) } }
                        )
                    }
                    OutlinedTextField(
                        value = textConfig.text,
                        onValueChange = { txt -> onUpdateDesktopText { it.copy(text = txt.take(120)) } },
                        label = { Text("展示文本（支持换行分列）") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("排列方向", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PresetChip("横向", textConfig.orientation == TextOrientation.HORIZONTAL) {
                            onUpdateDesktopText { it.copy(orientation = TextOrientation.HORIZONTAL) }
                        }
                        PresetChip("竖排 (右→左)", textConfig.orientation == TextOrientation.VERTICAL_RTL) {
                            onUpdateDesktopText { it.copy(orientation = TextOrientation.VERTICAL_RTL) }
                        }
                        PresetChip("竖排 (左→右)", textConfig.orientation == TextOrientation.VERTICAL_LTR) {
                            onUpdateDesktopText { it.copy(orientation = TextOrientation.VERTICAL_LTR) }
                        }
                    }
                    Text("文本字体", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    FontFamilyPicker(
                        selected = textConfig.fontId,
                        onSelect = { fontId -> onUpdateDesktopText { it.copy(fontId = fontId) } },
                        customFontFileName = settings.customFontFileName,
                        customFontRevision = settings.customFontRevision
                    )
                    PreviewSlider("字号", textConfig.fontSizeSp, 10f..48f, "${textConfig.fontSizeSp.roundToInt()} sp") { v ->
                        onUpdateDesktopText { it.copy(fontSizeSp = v) }
                    }
                    PreviewSlider(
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
                    PreviewSlider("透明度", textConfig.textAlpha, 0.15f..1f, "${(textConfig.textAlpha * 100).roundToInt()}%") { v ->
                        onUpdateDesktopText { it.copy(textAlpha = v) }
                    }
                    PreviewSlider("字间距", textConfig.letterSpacingSp, 0f..10f, "${textConfig.letterSpacingSp.roundToInt()} sp") { v ->
                        onUpdateDesktopText { it.copy(letterSpacingSp = v) }
                    }
                    Text("文本颜色", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    PresetChip("跟随壁纸明暗", textConfig.customColorHex.isBlank()) {
                        onUpdateDesktopText { it.copy(customColorHex = "") }
                    }
                    ColorSwatchRow(
                        selectedHex = textConfig.customColorHex,
                        onSelectHex = { hex -> onUpdateDesktopText { it.copy(customColorHex = hex) } }
                    )
                    var textHex by remember(textConfig.customColorHex) { mutableStateOf(textConfig.customColorHex) }
                    HexInputRow(
                        value = textHex,
                        placeholder = "自定义色码，如 #FFFFFF",
                        onValueChange = { textHex = it },
                        onApply = { hex -> onUpdateDesktopText { it.copy(customColorHex = hex) } }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("随键盘待机一起淡化", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                        Switch(
                            checked = textConfig.followIdleDimming,
                            onCheckedChange = { checked -> onUpdateDesktopText { it.copy(followIdleDimming = checked) } }
                        )
                    }
                }

                else -> {
                    Text(
                        text = "实验性组件：仅预览样式位置；真实音频捕获需在「外观」页开启并授予录音权限。",
                        color = Color(0xFFCBD5E1),
                        fontSize = 11.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("启用桌面音乐频谱", color = Color(0xFFF8FAFC), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = vizConfig.enabled,
                            onCheckedChange = { checked -> onUpdateVisualizer { it.copy(enabled = checked) } }
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PresetChip("律动音频条", vizConfig.style == VisualizerStyle.BARS) {
                            onUpdateVisualizer { it.copy(style = VisualizerStyle.BARS) }
                        }
                        PresetChip("环形音圈", vizConfig.style == VisualizerStyle.RING) {
                            onUpdateVisualizer { it.copy(style = VisualizerStyle.RING) }
                        }
                    }
                    PreviewSlider("频谱条数", vizConfig.barCount.toFloat(), 12f..64f, "${vizConfig.barCount} 条") { v ->
                        onUpdateVisualizer { it.copy(barCount = v.roundToInt().coerceIn(12, 64)) }
                    }
                    if (vizConfig.style == VisualizerStyle.BARS) {
                        PreviewSlider("频谱宽度", vizConfig.widthFraction, 0.30f..1f, "${(vizConfig.widthFraction * 100).roundToInt()}%") { v ->
                            onUpdateVisualizer { it.copy(widthFraction = v) }
                        }
                        PreviewSlider(
                            "频谱高度",
                            vizConfig.heightDp,
                            36f..220f,
                            "${vizConfig.heightDp.roundToInt()} dp"
                        ) { v ->
                            onUpdateVisualizer { it.copy(heightDp = v) }
                        }
                    } else {
                        PreviewSlider(
                            "音圈内径",
                            vizConfig.ringInnerRadiusDp * 2f,
                            48f..240f,
                            "${(vizConfig.ringInnerRadiusDp * 2f).roundToInt()} dp"
                        ) { v ->
                            onUpdateVisualizer { it.copy(ringInnerRadiusDp = (v / 2f).coerceIn(24f, 120f)) }
                        }
                        PreviewSlider(
                            "外条最大长度",
                            vizConfig.ringBarLengthDp,
                            12f..100f,
                            "${vizConfig.ringBarLengthDp.roundToInt()} dp"
                        ) { v ->
                            onUpdateVisualizer { it.copy(ringBarLengthDp = v.coerceIn(12f, 100f)) }
                        }
                    }
                    PreviewSlider("跳动灵敏度", vizConfig.sensitivity, 0.4f..2.5f, "${(vizConfig.sensitivity * 100).roundToInt()}%") { v ->
                        onUpdateVisualizer { it.copy(sensitivity = v) }
                    }
                    PreviewSlider("透明度", vizConfig.alpha, 0.15f..1f, "${(vizConfig.alpha * 100).roundToInt()}%") { v ->
                        onUpdateVisualizer { it.copy(alpha = v) }
                    }
                    Text("频谱颜色", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    PresetChip("自动主题色", vizConfig.customColorHex.isBlank()) {
                        onUpdateVisualizer { it.copy(customColorHex = "") }
                    }
                    ColorSwatchRow(
                        selectedHex = vizConfig.customColorHex,
                        onSelectHex = { hex -> onUpdateVisualizer { it.copy(customColorHex = hex) } }
                    )
                    var vizHex by remember(vizConfig.customColorHex) { mutableStateOf(vizConfig.customColorHex) }
                    HexInputRow(
                        value = vizHex,
                        placeholder = "自定义色码，如 #6EE7B7",
                        onValueChange = { vizHex = it },
                        onApply = { hex -> onUpdateVisualizer { it.copy(customColorHex = hex) } }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("对称镜像律动", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                        Switch(
                            checked = vizConfig.symmetric,
                            onCheckedChange = { checked -> onUpdateVisualizer { it.copy(symmetric = checked) } }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("无音乐时自动隐藏", color = Color(0xFFE2E8F0), fontSize = 13.sp)
                        Switch(
                            checked = vizConfig.hideWhenSilent,
                            onCheckedChange = { checked -> onUpdateVisualizer { it.copy(hideWhenSilent = checked) } }
                        )
                    }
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
