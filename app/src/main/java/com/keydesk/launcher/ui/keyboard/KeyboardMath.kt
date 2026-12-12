package com.keydesk.launcher.ui.keyboard

object KeyboardMath {
    val DIGIT_ROW = listOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '0')
    val QWERTY_ROW_1 = listOf('q', 'w', 'e', 'r', 't', 'y', 'u', 'i', 'o', 'p')
    val QWERTY_ROW_2 = listOf('a', 's', 'd', 'f', 'g', 'h', 'j', 'k', 'l')
    val QWERTY_ROW_3 = listOf('z', 'x', 'c', 'v', 'b', 'n', 'm')

    fun clampOffsetX(value: Float): Float = value.coerceIn(-0.25f, 0.25f)

    fun clampOffsetY(value: Float): Float = value.coerceIn(-0.40f, 0.40f)
}
