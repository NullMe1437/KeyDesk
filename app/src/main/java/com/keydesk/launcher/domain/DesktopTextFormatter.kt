package com.keydesk.launcher.domain

import com.keydesk.launcher.data.TextOrientation

object DesktopTextFormatter {

    fun splitCodePoints(line: String): List<String> {
        if (line.isEmpty()) return emptyList()
        val result = ArrayList<String>(line.length)
        var i = 0
        while (i < line.length) {
            val cp = line.codePointAt(i)
            val charCount = Character.charCount(cp)
            result.add(line.substring(i, i + charCount))
            i += charCount
        }
        return result
    }

    fun buildVerticalColumns(text: String, orientation: TextOrientation): List<List<String>> {
        val columns = text
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .split('\n')
            .map { splitCodePoints(it) }

        return when (orientation) {
            TextOrientation.VERTICAL_RTL -> columns.asReversed()
            TextOrientation.VERTICAL_LTR, TextOrientation.HORIZONTAL -> columns
        }
    }
}
