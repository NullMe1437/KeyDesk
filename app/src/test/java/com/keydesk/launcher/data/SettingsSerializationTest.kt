package com.keydesk.launcher.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSerializationTest {

    @Test
    fun roundTripSerializationPreservesAllTargetsAndSettings() {
        val original = KeyDeskSettings(
            bindings = listOf(
                KeyBinding(
                    keyCode = "v1",
                    target = BindingTarget.AppTarget(
                        packageName = "com.tencent.mm",
                        className = "com.tencent.mm.ui.LauncherUI",
                        userSerialNumber = 0L,
                        cachedLabel = "微信",
                        isCloneProfile = false
                    )
                ),
                KeyBinding(
                    keyCode = "v2",
                    target = BindingTarget.AppTarget(
                        packageName = "com.tencent.mm",
                        className = "com.tencent.mm.ui.LauncherUI",
                        userSerialNumber = 999L,
                        cachedLabel = "微信 (分身)",
                        isCloneProfile = true
                    )
                ),
                KeyBinding(
                    keyCode = "ht",
                    target = BindingTarget.SystemActionTarget(SystemActionId.CLEAR_RECENTS)
                ),
                KeyBinding(
                    keyCode = "f1",
                    target = BindingTarget.AppTarget(
                        packageName = "com.tencent.tim",
                        className = "com.tencent.mobileqq.activity.SplashActivity",
                        userSerialNumber = 0L,
                        cachedLabel = "TIM",
                        isCloneProfile = false
                    ),
                    customShortLabel = "T1"
                ),
                KeyBinding(
                    keyCode = "s4",
                    target = BindingTarget.AppShortcutTarget(
                        packageName = "com.tencent.tim",
                        shortcutId = "tim_scan_shortcut",
                        userSerialNumber = 999L,
                        appLabel = "TIM",
                        shortcutLabel = "扫一扫",
                        isCloneProfile = true
                    )
                ),
                KeyBinding(
                    keyCode = "s0",
                    target = BindingTarget.UriLinkTarget(
                        title = "支付宝扫一扫",
                        uri = "alipayqr://platformapi/startapp?saId=10000007"
                    )
                ),
                KeyBinding(
                    keyCode = "sz",
                    target = BindingTarget.SystemActionTarget(SystemActionId.OPEN_SETTINGS)
                )
            ),
            appearance = KeyboardAppearanceConfig(
                stylePreset = KeyboardStylePreset.FRAMELESS_SHADOW,
                keyBgAlpha = 0f,
                keyBorderAlpha = 0f,
                functionBarPosition = FunctionBarPosition.SPLIT_SIDES,
                functionKeyCount = 6,
                idleDimmingEnabled = true,
                idleAlpha = 0.18f,
                customMainTextColorHex = "#FEF3C7",
                functionColorMode = FunctionColorMode.CUSTOM,
                customFunctionColorHex = "#7DD3FC",
                keyFontId = KeyFontId.GREAT_VIBES,
                keyFontScale = 1.15f
            ),
            bufferTimeoutMs = 3500L,
            rebootAutoRestoreEnabled = true,
            escapeHoldSeconds = 6,
            lastEnabledBootCount = 42,
            swipeUpAppDrawerEnabled = true,
            longPressEnterOpensSettings = false,
            appThemeMode = AppThemeMode.DARK,
            appLanguage = AppLanguage.JA,
            desktopText = DesktopTextConfig(
                enabled = true,
                text = "清风徐来",
                orientation = TextOrientation.VERTICAL_RTL,
                fontId = KeyFontId.SYSTEM_SERIF,
                fontSizeSp = 22f,
                boldStrength = 1.4f,
                textAlpha = 0.85f,
                customColorHex = "#F8FAFC",
                letterSpacingSp = 3f,
                offsetXFraction = 0.25f,
                offsetYFraction = -0.20f,
                followIdleDimming = true
            ),
            customFontFileName = "LXGWWenKai.ttf",
            customFontRevision = 123456L,
            audioVisualizer = AudioVisualizerConfig(
                enabled = true,
                style = VisualizerStyle.RING,
                barShape = VisualizerBarShape.ROUNDED,
                barDirection = VisualizerBarDirection.HORIZONTAL_CENTER,
                ringMode = VisualizerRingMode.OUTWARD,
                barCount = 36,
                widthFraction = 0.85f,
                heightDp = 140f,
                ringInnerRadiusDp = 72f,
                ringBarLengthDp = 48f,
                symmetric = false,
                alpha = 0.82f,
                sensitivity = 1.4f,
                customColorHex = "#6EE7B7",
                offsetXFraction = 0.1f,
                offsetYFraction = -0.15f,
                hideWhenSilent = false
            ),
            recentsProtectedPackages = listOf("com.tencent.mm", "com.tencent.tim")
        )

        val json = SettingsRepository.jsonSerializer.encodeToString(original)
        val decoded = SettingsRepository.jsonSerializer.decodeFromString<KeyDeskSettings>(json)

        assertEquals(original, decoded)
        assertTrue(decoded.bindings[1].target is BindingTarget.AppTarget)
        assertTrue((decoded.bindings[1].target as BindingTarget.AppTarget).isCloneProfile)
        assertEquals("T1", decoded.bindings[3].customShortLabel)
        assertTrue(decoded.bindings[4].target is BindingTarget.AppShortcutTarget)
        assertEquals("TIM (分身) · 扫一扫", decoded.bindings[4].target.displayLabel())
        assertTrue(decoded.bindings[5].target is BindingTarget.UriLinkTarget)
        assertEquals("支付宝扫一扫", decoded.bindings[5].target.displayLabel())
        assertEquals(BindingTarget.SystemActionTarget(SystemActionId.OPEN_SETTINGS), decoded.bindings[6].target)
        assertTrue(decoded.hasOpenSettingsBinding())
        assertFalse(decoded.longPressEnterOpensSettings)
        assertTrue(decoded.swipeUpAppDrawerEnabled)
        assertEquals("#FEF3C7", decoded.appearance.customMainTextColorHex)
        assertEquals(FunctionColorMode.CUSTOM, decoded.appearance.functionColorMode)
        assertEquals("#7DD3FC", decoded.appearance.customFunctionColorHex)
        assertEquals(FunctionBarPosition.SPLIT_SIDES, decoded.appearance.functionBarPosition)
        assertEquals(KeyFontId.GREAT_VIBES, decoded.appearance.keyFontId)
        assertEquals(1.15f, decoded.appearance.keyFontScale, 0.001f)
        assertEquals(AppThemeMode.DARK, decoded.appThemeMode)
        assertEquals(AppLanguage.JA, decoded.appLanguage)
        assertTrue(decoded.desktopText.enabled)
        assertEquals(TextOrientation.VERTICAL_RTL, decoded.desktopText.orientation)
        assertEquals(1.4f, decoded.desktopText.boldStrength, 0.001f)
        assertEquals("LXGWWenKai.ttf", decoded.customFontFileName)
        assertEquals(123456L, decoded.customFontRevision)
        assertTrue(decoded.audioVisualizer.enabled)
        assertEquals(VisualizerStyle.RING, decoded.audioVisualizer.style)
        assertEquals(VisualizerBarShape.ROUNDED, decoded.audioVisualizer.barShape)
        assertEquals(VisualizerBarDirection.HORIZONTAL_CENTER, decoded.audioVisualizer.barDirection)
        assertEquals(VisualizerRingMode.OUTWARD, decoded.audioVisualizer.ringMode)
        assertEquals(36, decoded.audioVisualizer.barCount)
        assertEquals(72f, decoded.audioVisualizer.ringInnerRadiusDp, 0.001f)
        assertEquals(48f, decoded.audioVisualizer.ringBarLengthDp, 0.001f)
        assertEquals(false, decoded.audioVisualizer.symmetric)
    }

    @Test
    fun decodesLegacyJsonWithoutNewFieldsUsingDefaults() {
        val legacyJson = """
            {
              "bindings": [],
              "bufferTimeoutMs": 2500,
              "rebootAutoRestoreEnabled": true,
              "escapeHoldSeconds": 5
            }
        """.trimIndent()

        val decoded = SettingsRepository.jsonSerializer.decodeFromString<KeyDeskSettings>(legacyJson)
        assertEquals(2500L, decoded.bufferTimeoutMs)
        assertEquals(false, decoded.swipeUpAppDrawerEnabled)
        assertEquals(true, decoded.longPressEnterOpensSettings)
        assertFalse(decoded.hasOpenSettingsBinding())
        assertEquals("", decoded.appearance.customMainTextColorHex)
        assertEquals(FunctionColorMode.AUTO_ACCENT, decoded.appearance.functionColorMode)
        assertEquals("#6EE7B7", decoded.appearance.customFunctionColorHex)
        assertEquals(KeyFontId.SYSTEM_SANS, decoded.appearance.keyFontId)
        assertEquals(1.0f, decoded.appearance.keyFontScale, 0.001f)
        assertEquals(AppThemeMode.SYSTEM, decoded.appThemeMode)
        assertEquals(AppLanguage.SYSTEM, decoded.appLanguage)
        assertEquals(false, decoded.desktopText.enabled)
        assertEquals(0f, decoded.desktopText.boldStrength, 0.001f)
        assertEquals("", decoded.customFontFileName)
        assertEquals(false, decoded.audioVisualizer.enabled)
        assertEquals(VisualizerStyle.BARS, decoded.audioVisualizer.style)
        assertEquals(VisualizerBarShape.SQUARE, decoded.audioVisualizer.barShape)
        assertEquals(VisualizerBarDirection.UP, decoded.audioVisualizer.barDirection)
        assertEquals(VisualizerRingMode.CENTERED, decoded.audioVisualizer.ringMode)
        assertEquals(56f, decoded.audioVisualizer.ringInnerRadiusDp, 0.001f)
        assertEquals(38f, decoded.audioVisualizer.ringBarLengthDp, 0.001f)
        assertEquals(true, decoded.audioVisualizer.symmetric)
    }

    @Test
    fun antiLockoutReEnablesLongPressEnterWhenNoCustomSettingsBindingExists() {
        val blockedWithoutBinding = KeyDeskSettings(
            bindings = emptyList(),
            longPressEnterOpensSettings = false
        ).withSafeSettingsEntry()
        assertTrue(blockedWithoutBinding.longPressEnterOpensSettings)

        val customBinding = KeyBinding(
            keyCode = "sz",
            target = BindingTarget.SystemActionTarget(SystemActionId.OPEN_SETTINGS)
        )
        val allowedWithBinding = KeyDeskSettings(
            bindings = listOf(customBinding),
            longPressEnterOpensSettings = false
        ).withSafeSettingsEntry()
        assertTrue(allowedWithBinding.hasOpenSettingsBinding())
        assertFalse(allowedWithBinding.longPressEnterOpensSettings)

        val afterDeletingBinding = allowedWithBinding.copy(bindings = emptyList()).withSafeSettingsEntry()
        assertFalse(afterDeletingBinding.hasOpenSettingsBinding())
        assertTrue(afterDeletingBinding.longPressEnterOpensSettings)
    }
}
