package com.keydesk.launcher.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class TriggerType {
    SINGLE_ENTER,
    DOUBLE_INSTANT,
    FUNCTION_KEY
}

@Serializable
enum class SystemActionId {
    CLEAR_RECENTS,
    OPEN_SETTINGS
}

@Serializable
sealed class BindingTarget {
    @Serializable
    @SerialName("app")
    data class AppTarget(
        val packageName: String,
        val className: String,
        val userSerialNumber: Long,
        val cachedLabel: String,
        val isCloneProfile: Boolean
    ) : BindingTarget()

    @Serializable
    @SerialName("action")
    data class SystemActionTarget(
        val actionId: SystemActionId
    ) : BindingTarget()

    @Serializable
    @SerialName("shortcut")
    data class AppShortcutTarget(
        val packageName: String,
        val shortcutId: String,
        val userSerialNumber: Long,
        val appLabel: String,
        val shortcutLabel: String,
        val isCloneProfile: Boolean
    ) : BindingTarget()

    @Serializable
    @SerialName("uri")
    data class UriLinkTarget(
        val title: String,
        val uri: String
    ) : BindingTarget()
}

@Serializable
data class KeyBinding(
    val keyCode: String,
    val target: BindingTarget,
    val customShortLabel: String = ""
)

@Serializable
enum class KeyboardStylePreset {
    SMOKED_BORDER,
    FRAMELESS_SHADOW,
    WIREFRAME
}

@Serializable
enum class FunctionBarPosition {
    TOP,
    BOTTOM,
    LEFT,
    RIGHT,
    SPLIT_SIDES
}

@Serializable
enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Serializable
enum class AppLanguage {
    SYSTEM,
    ZH_HANS,
    ZH_HANT,
    EN,
    JA
}

@Serializable
enum class KeyFontId {
    SYSTEM_SANS,
    SYSTEM_MONO,
    SYSTEM_SERIF,
    JETBRAINS_MONO,
    ORBITRON,
    AUDIOWIDE,
    CINZEL,
    FREDOKA,
    DANCING_SCRIPT,
    PACIFICO,
    GREAT_VIBES,
    UNIFRAKTUR,
    SILKSCREEN,
    CUSTOM_LOCAL
}

@Serializable
enum class VisualizerStyle {
    BARS,
    RING
}

@Serializable
enum class VisualizerBarShape {
    SQUARE,
    ROUNDED
}

@Serializable
enum class VisualizerRingMode {
    CENTERED,
    OUTWARD
}

@Serializable
enum class VisualizerBarDirection {
    UP,
    DOWN,
    VERTICAL_CENTER,
    LEFT,
    RIGHT,
    HORIZONTAL_CENTER;

    val isColumnLayout: Boolean
        get() = this == LEFT || this == RIGHT || this == HORIZONTAL_CENTER
}

@Serializable
data class AudioVisualizerConfig(
    val enabled: Boolean = false,
    val style: VisualizerStyle = VisualizerStyle.BARS,
    val barShape: VisualizerBarShape = VisualizerBarShape.SQUARE,
    val barDirection: VisualizerBarDirection = VisualizerBarDirection.UP,
    val ringMode: VisualizerRingMode = VisualizerRingMode.CENTERED,
    val barCount: Int = 28,
    val widthFraction: Float = 0.80f,
    val heightDp: Float = 84f,
    val ringInnerRadiusDp: Float = 56f,
    val ringBarLengthDp: Float = 38f,
    val symmetric: Boolean = true,
    val alpha: Float = 0.78f,
    val sensitivity: Float = 1.2f,
    val customColorHex: String = "",
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = -0.18f,
    val hideWhenSilent: Boolean = true
)

@Serializable
enum class TextOrientation {
    HORIZONTAL,
    VERTICAL_RTL,
    VERTICAL_LTR
}

@Serializable
data class DesktopTextConfig(
    val enabled: Boolean = false,
    val text: String = "",
    val orientation: TextOrientation = TextOrientation.HORIZONTAL,
    val fontId: KeyFontId = KeyFontId.SYSTEM_SANS,
    val fontSizeSp: Float = 18f,
    val boldStrength: Float = 0f,
    val textAlpha: Float = 0.88f,
    val customColorHex: String = "",
    val letterSpacingSp: Float = 1.5f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = -0.32f,
    val followIdleDimming: Boolean = false
)

@Serializable
enum class ColorToneMode {
    AUTO_WALLPAPER,
    LIGHT_TEXT,
    DARK_TEXT
}

@Serializable
enum class FunctionColorMode {
    FOLLOW_MAIN,
    AUTO_ACCENT,
    CUSTOM
}

@Serializable
data class KeyboardAppearanceConfig(
    val stylePreset: KeyboardStylePreset = KeyboardStylePreset.SMOKED_BORDER,
    val keyBgAlpha: Float = 0.16f,
    val keyBorderAlpha: Float = 0.20f,
    val keyTextAlpha: Float = 0.90f,
    val keyCornerRadiusDp: Float = 10f,
    val widthFraction: Float = 0.94f,
    val keyHeightDp: Float = 46f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0.20f,
    val showFunctionBar: Boolean = true,
    val functionKeyCount: Int = 5,
    val functionBarPosition: FunctionBarPosition = FunctionBarPosition.TOP,
    val idleDimmingEnabled: Boolean = true,
    val idleAlpha: Float = 0.22f,
    val idleDelaySeconds: Int = 3,
    val showBufferIndicator: Boolean = true,
    val colorToneMode: ColorToneMode = ColorToneMode.AUTO_WALLPAPER,
    val customMainTextColorHex: String = "",
    val functionColorMode: FunctionColorMode = FunctionColorMode.AUTO_ACCENT,
    val customFunctionColorHex: String = "#6EE7B7",
    val keyFontId: KeyFontId = KeyFontId.SYSTEM_SANS,
    val keyFontScale: Float = 1.0f,
    val hapticFeedbackEnabled: Boolean = true
)

@Serializable
data class KeyDeskSettings(
    val bindings: List<KeyBinding> = emptyList(),
    val appearance: KeyboardAppearanceConfig = KeyboardAppearanceConfig(),
    val bufferTimeoutMs: Long = 3000L,
    val rebootAutoRestoreEnabled: Boolean = true,
    val escapeHoldSeconds: Int = 5,
    val lastEnabledBootCount: Int = -1,
    val swipeUpAppDrawerEnabled: Boolean = false,
    val longPressEnterOpensSettings: Boolean = true,
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val desktopText: DesktopTextConfig = DesktopTextConfig(),
    val customFontFileName: String = "",
    val customFontRevision: Long = 0L,
    val audioVisualizer: AudioVisualizerConfig = AudioVisualizerConfig(),
    val recentsProtectedPackages: List<String> = listOf(
        "com.tencent.mm",
        "com.tencent.tim"
    )
)

fun KeyboardAppearanceConfig.withPreset(preset: KeyboardStylePreset): KeyboardAppearanceConfig {
    return when (preset) {
        KeyboardStylePreset.SMOKED_BORDER -> copy(
            stylePreset = preset,
            keyBgAlpha = 0.16f,
            keyBorderAlpha = 0.20f,
            keyTextAlpha = 0.90f,
            keyCornerRadiusDp = 10f
        )

        KeyboardStylePreset.FRAMELESS_SHADOW -> copy(
            stylePreset = preset,
            keyBgAlpha = 0f,
            keyBorderAlpha = 0f,
            keyTextAlpha = 0.94f,
            keyCornerRadiusDp = 10f
        )

        KeyboardStylePreset.WIREFRAME -> copy(
            stylePreset = preset,
            keyBgAlpha = 0f,
            keyBorderAlpha = 0.28f,
            keyTextAlpha = 0.92f,
            keyCornerRadiusDp = 10f
        )
    }
}

fun KeyDeskSettings.hasOpenSettingsBinding(): Boolean {
    return bindings.any {
        it.target == BindingTarget.SystemActionTarget(SystemActionId.OPEN_SETTINGS)
    }
}

fun KeyDeskSettings.withSafeSettingsEntry(): KeyDeskSettings {
    return if (!longPressEnterOpensSettings && !hasOpenSettingsBinding()) {
        copy(longPressEnterOpensSettings = true)
    } else {
        this
    }
}

fun SystemActionId.displayTitle(): String {
    return when (this) {
        SystemActionId.CLEAR_RECENTS -> "一键清后台 (Shizuku)"
        SystemActionId.OPEN_SETTINGS -> "打开 KeyDesk 设置"
    }
}

fun BindingTarget.displayLabel(): String {
    return when (this) {
        is BindingTarget.AppTarget -> if (isCloneProfile && !cachedLabel.contains("分身")) {
            "$cachedLabel (分身)"
        } else {
            cachedLabel
        }

        is BindingTarget.SystemActionTarget -> actionId.displayTitle()

        is BindingTarget.AppShortcutTarget -> {
            val owner = if (isCloneProfile && !appLabel.contains("分身")) {
                "$appLabel (分身)"
            } else {
                appLabel
            }
            "$owner · $shortcutLabel"
        }

        is BindingTarget.UriLinkTarget -> title.ifBlank { uri }
    }
}
