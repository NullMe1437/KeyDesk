package com.keydesk.launcher.domain

import com.keydesk.launcher.data.BindingTarget
import com.keydesk.launcher.data.KeyBinding
import com.keydesk.launcher.data.SystemActionId
import com.keydesk.launcher.data.TriggerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyInputEngineTest {

    private val wechatMain = BindingTarget.AppTarget(
        packageName = "com.tencent.mm",
        className = "com.tencent.mm.ui.LauncherUI",
        userSerialNumber = 0L,
        cachedLabel = "微信",
        isCloneProfile = false
    )
    private val wechatClone = BindingTarget.AppTarget(
        packageName = "com.tencent.mm",
        className = "com.tencent.mm.ui.LauncherUI",
        userSerialNumber = 999L,
        cachedLabel = "微信 (分身)",
        isCloneProfile = true
    )
    private val browserTarget = BindingTarget.AppTarget(
        packageName = "com.android.browser",
        className = "com.android.browser.BrowserActivity",
        userSerialNumber = 0L,
        cachedLabel = "浏览器",
        isCloneProfile = false
    )
    private val cameraTarget = BindingTarget.AppTarget(
        packageName = "com.android.camera",
        className = "com.android.camera.Camera",
        userSerialNumber = 0L,
        cachedLabel = "相机",
        isCloneProfile = false
    )
    private val clearRecents = BindingTarget.SystemActionTarget(SystemActionId.CLEAR_RECENTS)
    private val wechatScan = BindingTarget.AppShortcutTarget(
        packageName = "com.tencent.mm",
        shortcutId = "scan",
        userSerialNumber = 0L,
        appLabel = "微信",
        shortcutLabel = "扫一扫",
        isCloneProfile = false
    )
    private val alipayScanUri = BindingTarget.UriLinkTarget(
        title = "支付宝扫一扫",
        uri = "alipayqr://platformapi/startapp?saId=10000007"
    )

    private fun createEngine(): KeyInputEngine {
        return KeyInputEngine(
            listOf(
                KeyBinding("v1", wechatMain),
                KeyBinding("v2", wechatClone),
                KeyBinding("b", browserTarget),
                KeyBinding("f1", cameraTarget, "相机"),
                KeyBinding("ht", clearRecents),
                KeyBinding("s1", wechatScan),
                KeyBinding("s0", alipayScanUri)
            )
        )
    }

    @Test
    fun doubleKeyTriggersImmediatelyWithoutEnter() {
        val engine = createEngine()

        val first = engine.onEvent(KeyEventInput.CharKey('V'))
        assertEquals(KeyDispatchResult.Buffered('v'), first)
        assertEquals('v', engine.bufferedChar)

        val second = engine.onEvent(KeyEventInput.CharKey('2'))
        assertEquals(KeyDispatchResult.Trigger("v2", wechatClone), second)
        assertNull(engine.bufferedChar)
    }

    @Test
    fun singleKeyPlusEnterTriggersAndEmptyEnterIsNoOp() {
        val engine = createEngine()

        assertEquals(KeyDispatchResult.NoOp, engine.onEvent(KeyEventInput.Enter))

        assertEquals(KeyDispatchResult.Buffered('b'), engine.onEvent(KeyEventInput.CharKey('b')))
        assertEquals(KeyDispatchResult.Trigger("b", browserTarget), engine.onEvent(KeyEventInput.Enter))
        assertNull(engine.bufferedChar)
    }

    @Test
    fun functionKeyTriggersImmediatelyAndClearsHalfTypedBuffer() {
        val engine = createEngine()

        engine.onEvent(KeyEventInput.CharKey('v'))
        val result = engine.onEvent(KeyEventInput.FunctionKey(1))
        assertEquals(KeyDispatchResult.Trigger("f1", cameraTarget), result)
        assertNull(engine.bufferedChar)
    }

    @Test
    fun backspaceAndTimeoutClearBuffer() {
        val engine = createEngine()

        assertEquals(KeyDispatchResult.NoOp, engine.onEvent(KeyEventInput.Backspace))

        engine.onEvent(KeyEventInput.CharKey('h'))
        assertEquals(KeyDispatchResult.Cleared, engine.onEvent(KeyEventInput.Backspace))
        assertNull(engine.bufferedChar)

        engine.onEvent(KeyEventInput.CharKey('h'))
        assertEquals(KeyDispatchResult.Cleared, engine.onEvent(KeyEventInput.Timeout))
        assertNull(engine.bufferedChar)
    }

    @Test
    fun unboundComboReturnsUnboundAndResetsBuffer() {
        val engine = createEngine()

        engine.onEvent(KeyEventInput.CharKey('x'))
        val result = engine.onEvent(KeyEventInput.CharKey('y'))
        assertEquals(KeyDispatchResult.Unbound("xy"), result)
        assertNull(engine.bufferedChar)

        engine.onEvent(KeyEventInput.CharKey('z'))
        val singleUnbound = engine.onEvent(KeyEventInput.Enter)
        assertEquals(KeyDispatchResult.Unbound("z"), singleUnbound)
        assertNull(engine.bufferedChar)
    }

    @Test
    fun validatorClassifiesAndRejectsInvalidCodes() {
        assertEquals("a", KeyBindingValidator.normalizeAndValidate(" A "))
        assertEquals(TriggerType.SINGLE_ENTER, KeyBindingValidator.classify("a"))

        assertEquals("v1", KeyBindingValidator.normalizeAndValidate("V1"))
        assertEquals(TriggerType.DOUBLE_INSTANT, KeyBindingValidator.classify("v1"))

        assertEquals("f10", KeyBindingValidator.normalizeAndValidate("F10"))
        assertEquals(TriggerType.FUNCTION_KEY, KeyBindingValidator.classify("f10"))
        assertTrue(KeyBindingValidator.classify("f1") == TriggerType.FUNCTION_KEY)

        assertNull(KeyBindingValidator.normalizeAndValidate(""))
        assertEquals("f0", KeyBindingValidator.normalizeAndValidate("f0"))
        assertEquals(TriggerType.DOUBLE_INSTANT, KeyBindingValidator.classify("f0"))
        assertNull(KeyBindingValidator.normalizeAndValidate("f11"))
        assertNull(KeyBindingValidator.normalizeAndValidate("abc"))
        assertNull(KeyBindingValidator.normalizeAndValidate("a!"))
    }

    @Test
    fun dispatchesShortcutAndUriTargetsOnDoubleKey() {
        val engine = createEngine()

        assertEquals(KeyDispatchResult.Buffered('s'), engine.onEvent(KeyEventInput.CharKey('s')))
        assertEquals(KeyDispatchResult.Trigger("s1", wechatScan), engine.onEvent(KeyEventInput.CharKey('1')))
        assertNull(engine.bufferedChar)

        assertEquals(KeyDispatchResult.Buffered('s'), engine.onEvent(KeyEventInput.CharKey('s')))
        assertEquals(KeyDispatchResult.Trigger("s0", alipayScanUri), engine.onEvent(KeyEventInput.CharKey('0')))
        assertNull(engine.bufferedChar)
    }
}
