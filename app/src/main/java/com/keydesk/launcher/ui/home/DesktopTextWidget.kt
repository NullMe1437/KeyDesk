package com.keydesk.launcher.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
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
    val density = LocalDensity.current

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

    val fontSize = config.fontSizeSp.coerceIn(10f, 48f)
    val letterSpacing = config.letterSpacingSp.coerceIn(0f, 10f)
    val boldDp = config.boldStrength.coerceIn(0f, 3.0f)
    val strokeWidthPx = with(density) { boldDp.dp.toPx() }
    val fontWeight = if (boldDp >= 0.8f) FontWeight.Bold else FontWeight.Medium
    val textShadow = Shadow(
        color = shadowColor,
        offset = Offset(0f, 1.5f),
        blurRadius = 4f
    )

    if (config.orientation == TextOrientation.HORIZONTAL) {
        val (fillStyle, strokeStyle) = buildTextStyles(
            color = baseColor,
            fontSize = fontSize.sp,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            letterSpacing = letterSpacing.sp,
            lineHeight = (fontSize * 1.35f).sp,
            shadow = textShadow,
            strokeWidthPx = strokeWidthPx
        )
        BoldableDesktopText(
            text = config.text,
            fillStyle = fillStyle,
            strokeStyle = strokeStyle,
            strokeWidthPx = strokeWidthPx,
            textAlign = TextAlign.Center,
            modifier = modifier
                .graphicsLayer { alpha = effectiveAlpha }
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    } else {
        val columns = remember(config.text, config.orientation) {
            DesktopTextFormatter.buildVerticalColumns(config.text, config.orientation)
        }
        val (fillStyle, strokeStyle) = buildTextStyles(
            color = baseColor,
            fontSize = fontSize.sp,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            letterSpacing = 0.sp,
            lineHeight = (fontSize * 1.05f).sp,
            shadow = textShadow,
            strokeWidthPx = strokeWidthPx
        )
        val colSpacing = (fontSize * 0.45f).coerceIn(4f, 20f).dp
        val charSpacing = letterSpacing.dp
        Row(
            modifier = modifier
                .graphicsLayer { alpha = effectiveAlpha }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(colSpacing),
            verticalAlignment = Alignment.Top
        ) {
            for (columnChars in columns) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(charSpacing),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (ch in columnChars) {
                        BoldableDesktopText(
                            text = if (ch == " ") "\u00A0" else ch,
                            fillStyle = fillStyle,
                            strokeStyle = strokeStyle,
                            strokeWidthPx = strokeWidthPx,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

private fun buildTextStyles(
    color: Color,
    fontSize: TextUnit,
    fontFamily: FontFamily,
    fontWeight: FontWeight,
    letterSpacing: TextUnit,
    lineHeight: TextUnit,
    shadow: Shadow,
    strokeWidthPx: Float
): Pair<TextStyle, TextStyle?> {
    val hasStroke = strokeWidthPx > 0.25f
    val fillStyle = TextStyle(
        color = color,
        fontSize = fontSize,
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing,
        lineHeight = lineHeight,
        shadow = if (hasStroke) null else shadow
    )
    val strokeStyle = if (hasStroke) {
        TextStyle(
            color = color,
            fontSize = fontSize,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            letterSpacing = letterSpacing,
            lineHeight = lineHeight,
            shadow = shadow,
            drawStyle = Stroke(
                width = strokeWidthPx,
                join = StrokeJoin.Round,
                cap = StrokeCap.Round
            )
        )
    } else {
        null
    }
    return fillStyle to strokeStyle
}

@Composable
private fun BoldableDesktopText(
    text: String,
    fillStyle: TextStyle,
    strokeStyle: TextStyle?,
    strokeWidthPx: Float,
    textAlign: TextAlign,
    modifier: Modifier = Modifier
) {
    if (strokeWidthPx > 0.25f && strokeStyle != null) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = strokeStyle,
                textAlign = textAlign
            )
            Text(
                text = text,
                style = fillStyle,
                textAlign = textAlign
            )
        }
    } else {
        Text(
            text = text,
            style = fillStyle,
            textAlign = textAlign,
            modifier = modifier
        )
    }
}
