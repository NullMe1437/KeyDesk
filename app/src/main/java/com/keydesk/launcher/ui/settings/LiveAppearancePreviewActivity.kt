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
import com.keydesk.launcher.R
import com.keydesk.launcher.data.AudioVisualizerConfig
import com.keydesk.launcher.data.ColorToneMode
import com.keydesk.launcher.data.DesktopTextConfig
import com.keydesk.launcher.data.FunctionBarPosition
import com.keydesk.launcher.data.KeyDeskSettings
import com.keydesk.launcher.data.KeyboardAppearanceConfig
import com.keydesk.launcher.data.KeyboardStylePreset
import com.keydesk.launcher.data.TextOrientation
import com.keydesk.launcher.data.VisualizerBarDirection
import com.keydesk.launcher.data.VisualizerBarShape
import com.keydesk.launcher.data.VisualizerRingMode
import com.keydesk.launcher.data.VisualizerStyle
import com.keydesk.launcher.data.withPreset
import com.keydesk.launcher.ui.home.DesktopTextWidget
import com.keydesk.launcher.ui.i18n.ProvideLocalizedResources
import com.keydesk.launcher.ui.i18n.str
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
                ProvideLocalizedResources(settings.appLanguage) {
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
                                    desktopText.copy(text = str(R.string.preview_text_sample))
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
                                            str(R.string.preview_drag_hint_text)

                                        dragTarget == DragTarget.VISUALIZER && visualizerConfig.enabled ->
                                            str(R.string.preview_drag_hint_viz)

                                        else ->
                                            str(R.string.preview_drag_hint_kb)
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
                                            Text(
                                                if (panelExpanded) str(R.string.preview_collapse_panel)
                                                else str(R.string.preview_expand_panel)
                                            )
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
                                            Text(str(R.string.preview_reset_pos))
                                        }
                                    }
                                }

                                Button(onClick = { finish() }) {
                                    Text(str(R.string.common_done))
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
                                            label = { Text(str(R.string.preview_drag_kb_chip), fontSize = 11.sp) }
                                        )
                                        if (desktopText.enabled) {
                                            FilterChip(
                                                selected = dragTarget == DragTarget.TEXT_BOX,
                                                onClick = { dragTarget = DragTarget.TEXT_BOX },
                                                label = { Text(str(R.string.preview_drag_text_chip), fontSize = 11.sp) }
                                            )
                                        }
                                        if (visualizerConfig.enabled) {
                                            FilterChip(
                                                selected = dragTarget == DragTarget.VISUALIZER,
                                                onClick = { dragTarget = DragTarget.VISUALIZER },
                                                label = { Text(str(R.string.preview_drag_viz_chip), fontSize = 11.sp) }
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
                PresetChip(str(R.string.preview_tab_keyboard), selectedTab == 0) { onSelectTab(0) }
                PresetChip(str(R.string.preview_tab_text), selectedTab == 1) { onSelectTab(1) }
                PresetChip(str(R.string.preview_tab_viz), selectedTab == 2) { onSelectTab(2) }
            }

            when (selectedTab) {
                0 -> {
                    Text(
                        text = str(R.string.preview_preset_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF8FAFC)
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PresetChip(str(R.string.preset_smoked), config.stylePreset == KeyboardStylePreset.SMOKED_BORDER) {
                            onSelectPreset(KeyboardStylePreset.SMOKED_BORDER)
                        }
                        PresetChip(str(R.string.preset_frameless), config.stylePreset == KeyboardStylePreset.FRAMELESS_SHADOW) {
                            onSelectPreset(KeyboardStylePreset.FRAMELESS_SHADOW)
                        }
                        PresetChip(str(R.string.preset_wireframe), config.stylePreset == KeyboardStylePreset.WIREFRAME) {
                            onSelectPreset(KeyboardStylePreset.WIREFRAME)
                        }
                    }

                    PreviewSlider(
                        str(R.string.slider_key_bg_alpha),
                        config.keyBgAlpha,
                        0f..0.65f,
                        str(R.string.pct_fmt, (config.keyBgAlpha * 100).roundToInt())
                    ) { v ->
                        onUpdateConfig { it.copy(keyBgAlpha = v) }
                    }
                    PreviewSlider(
                        str(R.string.slider_border_alpha),
                        config.keyBorderAlpha,
                        0f..0.75f,
                        str(R.string.pct_fmt, (config.keyBorderAlpha * 100).roundToInt())
                    ) { v ->
                        onUpdateConfig { it.copy(keyBorderAlpha = v) }
                    }
                    PreviewSlider(
                        str(R.string.slider_char_alpha),
                        config.keyTextAlpha,
                        0.15f..1f,
                        str(R.string.pct_fmt, (config.keyTextAlpha * 100).roundToInt())
                    ) { v ->
                        onUpdateConfig { it.copy(keyTextAlpha = v) }
                    }
                    PreviewSlider(
                        str(R.string.slider_char_scale),
                        config.keyFontScale,
                        0.70f..1.40f,
                        str(R.string.pct_fmt, (config.keyFontScale * 100).roundToInt())
                    ) { v ->
                        onUpdateConfig { it.copy(keyFontScale = v) }
                    }
                    PreviewSlider(
                        str(R.string.slider_corner_radius),
                        config.keyCornerRadiusDp,
                        0f..22f,
                        str(R.string.dp_fmt, config.keyCornerRadiusDp.roundToInt())
                    ) { v ->
                        onUpdateConfig { it.copy(keyCornerRadiusDp = v) }
                    }
                    PreviewSlider(
                        str(R.string.slider_kb_width),
                        config.widthFraction,
                        0.60f..1f,
                        str(R.string.pct_fmt, (config.widthFraction * 100).roundToInt())
                    ) { v ->
                        onUpdateConfig { it.copy(widthFraction = v) }
                    }
                    PreviewSlider(
                        str(R.string.slider_key_height),
                        config.keyHeightDp,
                        32f..64f,
                        str(R.string.dp_fmt, config.keyHeightDp.roundToInt())
                    ) { v ->
                        onUpdateConfig { it.copy(keyHeightDp = v) }
                    }

                    Text(str(R.string.label_kb_fonts_short), color = Color(0xFFE2E8F0), fontSize = 13.sp)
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
                        Text(str(R.string.switch_idle_dim_short), color = Color(0xFFE2E8F0), fontSize = 13.sp)
                        Switch(
                            checked = config.idleDimmingEnabled,
                            onCheckedChange = { checked -> onUpdateConfig { it.copy(idleDimmingEnabled = checked) } }
                        )
                    }
                    if (config.idleDimmingEnabled) {
                        PreviewSlider(
                            str(R.string.slider_idle_alpha),
                            config.idleAlpha,
                            0.05f..0.80f,
                            str(R.string.pct_fmt, (config.idleAlpha * 100).roundToInt())
                        ) { v ->
                            onUpdateConfig { it.copy(idleAlpha = v) }
                        }
                    }

                    Text(str(R.string.label_color_tone), color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PresetChip(str(R.string.tone_auto_short), config.colorToneMode == ColorToneMode.AUTO_WALLPAPER) {
                            onUpdateConfig { it.copy(colorToneMode = ColorToneMode.AUTO_WALLPAPER) }
                        }
                        PresetChip(str(R.string.tone_light_text), config.colorToneMode == ColorToneMode.LIGHT_TEXT) {
                            onUpdateConfig { it.copy(colorToneMode = ColorToneMode.LIGHT_TEXT) }
                        }
                        PresetChip(str(R.string.tone_dark_text), config.colorToneMode == ColorToneMode.DARK_TEXT) {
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
                        Text(str(R.string.switch_fn_bar_short), color = Color(0xFFE2E8F0), fontSize = 13.sp)
                        Switch(
                            checked = config.showFunctionBar,
                            onCheckedChange = { checked -> onUpdateConfig { it.copy(showFunctionBar = checked) } }
                        )
                    }
                    if (config.showFunctionBar) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PresetChip(str(R.string.pos_top), config.functionBarPosition == FunctionBarPosition.TOP) {
                                onUpdateConfig { it.copy(functionBarPosition = FunctionBarPosition.TOP) }
                            }
                            PresetChip(str(R.string.pos_bottom), config.functionBarPosition == FunctionBarPosition.BOTTOM) {
                                onUpdateConfig { it.copy(functionBarPosition = FunctionBarPosition.BOTTOM) }
                            }
                            PresetChip(str(R.string.pos_left), config.functionBarPosition == FunctionBarPosition.LEFT) {
                                onUpdateConfig { it.copy(functionBarPosition = FunctionBarPosition.LEFT) }
                            }
                            PresetChip(str(R.string.pos_right), config.functionBarPosition == FunctionBarPosition.RIGHT) {
                                onUpdateConfig { it.copy(functionBarPosition = FunctionBarPosition.RIGHT) }
                            }
                            PresetChip(str(R.string.pos_split_sides), config.functionBarPosition == FunctionBarPosition.SPLIT_SIDES) {
                                onUpdateConfig { it.copy(functionBarPosition = FunctionBarPosition.SPLIT_SIDES) }
                            }
                        }
                        PreviewSlider(
                            str(R.string.slider_fn_count),
                            config.functionKeyCount.toFloat(),
                            1f..10f,
                            str(R.string.count_items_fmt, config.functionKeyCount)
                        ) { v ->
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
                        Text(str(R.string.switch_text_enable), color = Color(0xFFF8FAFC), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = textConfig.enabled,
                            onCheckedChange = { checked -> onUpdateDesktopText { it.copy(enabled = checked) } }
                        )
                    }
                    OutlinedTextField(
                        value = textConfig.text,
                        onValueChange = { txt -> onUpdateDesktopText { it.copy(text = txt.take(120)) } },
                        label = { Text(str(R.string.text_input_label)) },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(str(R.string.text_orientation_label), color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PresetChip(str(R.string.orient_horizontal), textConfig.orientation == TextOrientation.HORIZONTAL) {
                            onUpdateDesktopText { it.copy(orientation = TextOrientation.HORIZONTAL) }
                        }
                        PresetChip(str(R.string.orient_vertical_rtl), textConfig.orientation == TextOrientation.VERTICAL_RTL) {
                            onUpdateDesktopText { it.copy(orientation = TextOrientation.VERTICAL_RTL) }
                        }
                        PresetChip(str(R.string.orient_vertical_ltr), textConfig.orientation == TextOrientation.VERTICAL_LTR) {
                            onUpdateDesktopText { it.copy(orientation = TextOrientation.VERTICAL_LTR) }
                        }
                    }
                    Text(str(R.string.text_font_label), color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    FontFamilyPicker(
                        selected = textConfig.fontId,
                        onSelect = { fontId -> onUpdateDesktopText { it.copy(fontId = fontId) } },
                        customFontFileName = settings.customFontFileName,
                        customFontRevision = settings.customFontRevision
                    )
                    PreviewSlider(
                        str(R.string.slider_text_size_short),
                        textConfig.fontSizeSp,
                        10f..48f,
                        str(R.string.sp_fmt, textConfig.fontSizeSp.roundToInt())
                    ) { v ->
                        onUpdateDesktopText { it.copy(fontSizeSp = v) }
                    }
                    PreviewSlider(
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
                    PreviewSlider(
                        str(R.string.slider_alpha_short),
                        textConfig.textAlpha,
                        0.15f..1f,
                        str(R.string.pct_fmt, (textConfig.textAlpha * 100).roundToInt())
                    ) { v ->
                        onUpdateDesktopText { it.copy(textAlpha = v) }
                    }
                    PreviewSlider(
                        str(R.string.slider_letter_spacing),
                        textConfig.letterSpacingSp,
                        0f..10f,
                        str(R.string.sp_fmt, textConfig.letterSpacingSp.roundToInt())
                    ) { v ->
                        onUpdateDesktopText { it.copy(letterSpacingSp = v) }
                    }
                    Text(str(R.string.text_color_label), color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    PresetChip(str(R.string.color_follow_wallpaper), textConfig.customColorHex.isBlank()) {
                        onUpdateDesktopText { it.copy(customColorHex = "") }
                    }
                    ColorSwatchRow(
                        selectedHex = textConfig.customColorHex,
                        onSelectHex = { hex -> onUpdateDesktopText { it.copy(customColorHex = hex) } }
                    )
                    var textHex by remember(textConfig.customColorHex) { mutableStateOf(textConfig.customColorHex) }
                    HexInputRow(
                        value = textHex,
                        placeholder = str(R.string.color_custom_hex_placeholder),
                        onValueChange = { textHex = it },
                        onApply = { hex -> onUpdateDesktopText { it.copy(customColorHex = hex) } }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(str(R.string.switch_text_idle_dim), color = Color(0xFFE2E8F0), fontSize = 13.sp)
                        Switch(
                            checked = textConfig.followIdleDimming,
                            onCheckedChange = { checked -> onUpdateDesktopText { it.copy(followIdleDimming = checked) } }
                        )
                    }
                }

                else -> {
                    Text(
                        text = str(R.string.preview_viz_notice),
                        color = Color(0xFFCBD5E1),
                        fontSize = 11.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(str(R.string.switch_viz_enable_preview), color = Color(0xFFF8FAFC), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = vizConfig.enabled,
                            onCheckedChange = { checked -> onUpdateVisualizer { it.copy(enabled = checked) } }
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PresetChip(str(R.string.viz_style_bars), vizConfig.style == VisualizerStyle.BARS) {
                            onUpdateVisualizer { it.copy(style = VisualizerStyle.BARS) }
                        }
                        PresetChip(str(R.string.viz_style_ring), vizConfig.style == VisualizerStyle.RING) {
                            onUpdateVisualizer { it.copy(style = VisualizerStyle.RING) }
                        }
                    }
                    Text(str(R.string.viz_shape_label), color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PresetChip(str(R.string.viz_shape_square), vizConfig.barShape == VisualizerBarShape.SQUARE) {
                            onUpdateVisualizer { it.copy(barShape = VisualizerBarShape.SQUARE) }
                        }
                        PresetChip(str(R.string.viz_shape_rounded), vizConfig.barShape == VisualizerBarShape.ROUNDED) {
                            onUpdateVisualizer { it.copy(barShape = VisualizerBarShape.ROUNDED) }
                        }
                    }
                    if (vizConfig.style == VisualizerStyle.BARS) {
                        Text(str(R.string.viz_direction_label), color = Color(0xFFE2E8F0), fontSize = 13.sp)
                        val directionOptions = listOf(
                            VisualizerBarDirection.UP to R.string.viz_dir_up,
                            VisualizerBarDirection.DOWN to R.string.viz_dir_down,
                            VisualizerBarDirection.VERTICAL_CENTER to R.string.viz_dir_vertical_center,
                            VisualizerBarDirection.LEFT to R.string.viz_dir_left,
                            VisualizerBarDirection.RIGHT to R.string.viz_dir_right,
                            VisualizerBarDirection.HORIZONTAL_CENTER to R.string.viz_dir_horizontal_center
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            directionOptions.forEach { (dir, labelRes) ->
                                PresetChip(str(labelRes), vizConfig.barDirection == dir) {
                                    onUpdateVisualizer { it.copy(barDirection = dir) }
                                }
                            }
                        }
                    } else {
                        Text(str(R.string.viz_ring_mode_label), color = Color(0xFFE2E8F0), fontSize = 13.sp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PresetChip(str(R.string.viz_ring_centered), vizConfig.ringMode == VisualizerRingMode.CENTERED) {
                                onUpdateVisualizer { it.copy(ringMode = VisualizerRingMode.CENTERED) }
                            }
                            PresetChip(str(R.string.viz_ring_outward), vizConfig.ringMode == VisualizerRingMode.OUTWARD) {
                                onUpdateVisualizer { it.copy(ringMode = VisualizerRingMode.OUTWARD) }
                            }
                        }
                    }
                    PreviewSlider(
                        str(R.string.slider_viz_bars),
                        vizConfig.barCount.toFloat(),
                        12f..64f,
                        str(R.string.viz_bars_fmt, vizConfig.barCount)
                    ) { v ->
                        onUpdateVisualizer { it.copy(barCount = v.roundToInt().coerceIn(12, 64)) }
                    }
                    if (vizConfig.style == VisualizerStyle.BARS) {
                        val isColumn = vizConfig.barDirection.isColumnLayout
                        PreviewSlider(
                            str(if (isColumn) R.string.slider_viz_span else R.string.slider_viz_width),
                            vizConfig.widthFraction,
                            0.30f..1f,
                            str(R.string.pct_fmt, (vizConfig.widthFraction * 100).roundToInt())
                        ) { v ->
                            onUpdateVisualizer { it.copy(widthFraction = v) }
                        }
                        PreviewSlider(
                            str(if (isColumn) R.string.slider_viz_amplitude else R.string.slider_viz_height),
                            vizConfig.heightDp,
                            36f..220f,
                            str(R.string.dp_fmt, vizConfig.heightDp.roundToInt())
                        ) { v ->
                            onUpdateVisualizer { it.copy(heightDp = v) }
                        }
                    } else {
                        PreviewSlider(
                            str(R.string.slider_viz_ring_inner),
                            vizConfig.ringInnerRadiusDp * 2f,
                            48f..240f,
                            str(R.string.dp_fmt, (vizConfig.ringInnerRadiusDp * 2f).roundToInt())
                        ) { v ->
                            onUpdateVisualizer { it.copy(ringInnerRadiusDp = (v / 2f).coerceIn(24f, 120f)) }
                        }
                        PreviewSlider(
                            str(R.string.slider_viz_ring_length),
                            vizConfig.ringBarLengthDp,
                            12f..100f,
                            str(R.string.dp_fmt, vizConfig.ringBarLengthDp.roundToInt())
                        ) { v ->
                            onUpdateVisualizer { it.copy(ringBarLengthDp = v.coerceIn(12f, 100f)) }
                        }
                    }
                    PreviewSlider(
                        str(R.string.slider_viz_sensitivity),
                        vizConfig.sensitivity,
                        0.4f..2.5f,
                        str(R.string.pct_fmt, (vizConfig.sensitivity * 100).roundToInt())
                    ) { v ->
                        onUpdateVisualizer { it.copy(sensitivity = v) }
                    }
                    PreviewSlider(
                        str(R.string.slider_alpha_short),
                        vizConfig.alpha,
                        0.15f..1f,
                        str(R.string.pct_fmt, (vizConfig.alpha * 100).roundToInt())
                    ) { v ->
                        onUpdateVisualizer { it.copy(alpha = v) }
                    }
                    Text(str(R.string.viz_color_label), color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    PresetChip(str(R.string.viz_color_auto), vizConfig.customColorHex.isBlank()) {
                        onUpdateVisualizer { it.copy(customColorHex = "") }
                    }
                    ColorSwatchRow(
                        selectedHex = vizConfig.customColorHex,
                        onSelectHex = { hex -> onUpdateVisualizer { it.copy(customColorHex = hex) } }
                    )
                    var vizHex by remember(vizConfig.customColorHex) { mutableStateOf(vizConfig.customColorHex) }
                    HexInputRow(
                        value = vizHex,
                        placeholder = str(R.string.color_fn_hex_placeholder),
                        onValueChange = { vizHex = it },
                        onApply = { hex -> onUpdateVisualizer { it.copy(customColorHex = hex) } }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(str(R.string.switch_viz_symmetric), color = Color(0xFFE2E8F0), fontSize = 13.sp)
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
                        Text(str(R.string.switch_viz_hide_silent), color = Color(0xFFE2E8F0), fontSize = 13.sp)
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
