package com.keydesk.launcher.domain

import com.keydesk.launcher.data.TextOrientation
import org.junit.Assert.assertEquals
import org.junit.Test

class DesktopTextFormatterTest {

    @Test
    fun splitsUnicodeAndCjkAndEmojiCodePointsCleanly() {
        val parts = DesktopTextFormatter.splitCodePoints("风起A🌸")
        assertEquals(listOf("风", "起", "A", "🌸"), parts)
    }

    @Test
    fun buildsVerticalRtlAndLtrColumnsCorrectly() {
        val text = "明月\n清风"

        val rtl = DesktopTextFormatter.buildVerticalColumns(text, TextOrientation.VERTICAL_RTL)
        assertEquals(
            listOf(
                listOf("清", "风"),
                listOf("明", "月")
            ),
            rtl
        )

        val ltr = DesktopTextFormatter.buildVerticalColumns(text, TextOrientation.VERTICAL_LTR)
        assertEquals(
            listOf(
                listOf("明", "月"),
                listOf("清", "风")
            ),
            ltr
        )
    }
}
