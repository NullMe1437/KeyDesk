package com.keydesk.launcher.domain

import java.util.Locale

data class ColorSwatch(
    val name: String,
    val hex: String
)

object ColorHexHelper {
    val KEY_COLOR_SWATCHES: List<ColorSwatch> = listOf(
        ColorSwatch("纯白", "#F8FAFC"),
        ColorSwatch("暖白", "#FEF3C7"),
        ColorSwatch("浅灰", "#CBD5E1"),
        ColorSwatch("深墨", "#0F172A"),
        ColorSwatch("冰蓝", "#7DD3FC"),
        ColorSwatch("薄荷", "#6EE7B7"),
        ColorSwatch("樱粉", "#F9A8D4"),
        ColorSwatch("琥珀", "#FCD34D"),
        ColorSwatch("薰衣草", "#C4B5FD"),
        ColorSwatch("珊瑚", "#FDA4AF")
    )

    private val HEX_6_REGEX = Regex("^#?([0-9a-fA-F]{6})$")

    fun normalizeHexOrNull(raw: String): String? {
        val trimmed = raw.trim()
        val match = HEX_6_REGEX.matchEntire(trimmed) ?: return null
        return "#${match.groupValues[1].uppercase(Locale.ROOT)}"
    }

    fun parseArgbOrNull(raw: String): Long? {
        val normalized = normalizeHexOrNull(raw) ?: return null
        val rgb = normalized.substring(1).toLongOrNull(16) ?: return null
        return 0xFF000000L or rgb
    }
}
