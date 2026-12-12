package com.keydesk.launcher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ColorHexHelperTest {

    @Test
    fun normalizesValidSixDigitHexWithOrWithoutHash() {
        assertEquals("#FFFFFF", ColorHexHelper.normalizeHexOrNull("#ffffff"))
        assertEquals("#6EE7B7", ColorHexHelper.normalizeHexOrNull(" 6ee7b7 "))
        assertEquals("#0F172A", ColorHexHelper.normalizeHexOrNull("#0f172a"))
    }

    @Test
    fun parsesArgbLongFromValidHex() {
        assertEquals(0xFFF8FAFCL, ColorHexHelper.parseArgbOrNull("#F8FAFC"))
        assertEquals(0xFF000000L, ColorHexHelper.parseArgbOrNull("000000"))
    }

    @Test
    fun rejectsInvalidHexStrings() {
        assertNull(ColorHexHelper.normalizeHexOrNull(""))
        assertNull(ColorHexHelper.normalizeHexOrNull("#FFF"))
        assertNull(ColorHexHelper.normalizeHexOrNull("#GGGGGG"))
        assertNull(ColorHexHelper.normalizeHexOrNull("#12345678"))
        assertNull(ColorHexHelper.parseArgbOrNull("xyz"))
    }
}
