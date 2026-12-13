package com.keydesk.launcher.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.keydesk.launcher.data.DesktopTextConfig
import com.keydesk.launcher.data.TextOrientation
import com.keydesk.launcher.domain.ColorHexHelper
import com.keydesk.launcher.domain.DesktopTextFormatter
import com.keydesk.launcher.ui.theme.KeyFontRegistry
import com.keydesk.launcher.ui.theme.ResolvedKeyPalette

@Composable
fun DesktopTextWidget(
    config: DesktopTextConfig,
    palette: ResolvedKeyPalette,
    idleDimMultiplier: Float = 1f,
    customFontRevision: Long = 0L,
    modifier: Modifier = Modifier
) {
    if (!config.enabled || config.text.isBlank()) return

    val context = LocalContext.current

    val customArgb = remember(config.customColorHex) {
        ColorHexHelper.parseArgbOrNull(config.customColorHex)
    }
    val baseColor = if (customArgb != null) {
        Color(customArgb)
    } else if (palette.isDarkText) {
        Color(0xFF0F172A)
    } else {
        Color(0xFFF8FAFC)
    }
    val shadowColor = if (customArgb != null) {
        if (baseColor.luminance() < 0.35f) Color.White.copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.78f)
    } else {
        palette.shadowColor
    }

    val effectiveAlpha = (config.textAlpha * if (config.followIdleDimming) idleDimMultiplier else 1f)
        .coerceIn(0.05f, 1f)
    val fontFamily = remember(config.fontId, customFontRevision) {
        KeyFontRegistry.resolve(context, config.fontId, customFontRevision)
    }

    val textStyle = TextStyle(
        color = baseColor.copy(alpha = effectiveAlpha),
        fontSize = config.fontSizeSp.coerceIn(10f, 48f).sp,
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        letterSpacing = config.letterSpacingSp.coerceIn(0f, 10f).sp,
        lineHeight = (config.fontSizeSp * 1.35f).sp,
        shadow = Shadow(
            color = shadowColor,
            offset = Offset(0f, 1.5f),
            blurRadius = 4f
        )
    )

    if (config.orientation == TextOrientation.HORIZONTAL) {
        Text(
            text = config.text,
            style = textStyle,
            textAlign = TextAlign.Center,
            modifier = modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    } else {
        val columns = remember(config.text, config.orientation) {
            DesktopTextFormatter.buildVerticalColumns(config.text, config.orientation)
        }
        val colSpacing = (config.fontSizeSp * 0.45f).coerceIn(4f, 20f).dp
        val charSpacing = config.letterSpacingSp.coerceIn(0f, 10f).dp
        Row(
            modifier = modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(colSpacing),
            verticalAlignment = Alignment.Top
        ) {
            for (columnChars in columns) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(charSpacing),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (ch in columnChars) {
                        Text(
                            text = if (ch == " ") "\u00A0" else ch,
                            style = textStyle.copy(letterSpacing = 0.sp, lineHeight = (config.fontSizeSp * 1.05f).sp)
                        )
                    }
                }
            }
        }
    }
}
