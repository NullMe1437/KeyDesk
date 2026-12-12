package com.keydesk.launcher.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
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
                )
            ),
            appearance = KeyboardAppearanceConfig(
                stylePreset = KeyboardStylePreset.FRAMELESS_SHADOW,
                keyBgAlpha = 0f,
                keyBorderAlpha = 0f,
                functionBarPosition = FunctionBarPosition.LEFT,
                functionKeyCount = 6,
                idleDimmingEnabled = true,
                idleAlpha = 0.18f
            ),
            bufferTimeoutMs = 3500L,
            rebootAutoRestoreEnabled = true,
            escapeHoldSeconds = 6,
            lastEnabledBootCount = 42,
            recentsProtectedPackages = listOf("com.tencent.mm", "com.tencent.tim")
        )

        val json = SettingsRepository.jsonSerializer.encodeToString(original)
        val decoded = SettingsRepository.jsonSerializer.decodeFromString<KeyDeskSettings>(json)

        assertEquals(original, decoded)
        assertTrue(decoded.bindings[1].target is BindingTarget.AppTarget)
        assertTrue((decoded.bindings[1].target as BindingTarget.AppTarget).isCloneProfile)
        assertEquals("T1", decoded.bindings[3].customShortLabel)
    }
}
