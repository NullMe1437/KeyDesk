package com.keydesk.launcher.ui.visualizer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.keydesk.launcher.data.AudioVisualizerConfig
import com.keydesk.launcher.data.VisualizerBarDirection
import com.keydesk.launcher.data.VisualizerBarShape
import com.keydesk.launcher.data.VisualizerRingMode
import com.keydesk.launcher.data.VisualizerStyle
import com.keydesk.launcher.domain.ColorHexHelper
import com.keydesk.launcher.domain.VisualizerSpectrumMath
import com.keydesk.launcher.ui.theme.ResolvedKeyPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@Composable
fun AudioVisualizerWidget(
    config: AudioVisualizerConfig,
    levels: FloatArray,
    palette: ResolvedKeyPalette,
    previewMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (!config.enabled) return

    val silent = VisualizerSpectrumMath.isEffectivelySilent(levels)
    val visibilityAlpha by animateFloatAsState(
        targetValue = if (config.hideWhenSilent && !previewMode && silent) 0f else config.alpha.coerceIn(0.15f, 1f),
        animationSpec = tween(durationMillis = if (silent) 420 else 100),
        label = "visualizerVisibilityAlpha"
    )
    if (visibilityAlpha <= 0.01f) return

    val customArgb = remember(config.customColorHex) {
        ColorHexHelper.parseArgbOrNull(config.customColorHex)
    }
    val baseColor = if (customArgb != null) Color(customArgb) else palette.accentColor
    val glowColor = if (baseColor.luminance() < 0.35f) {
        Color.White.copy(alpha = 0.28f * visibilityAlpha)
    } else {
        Color.Black.copy(alpha = 0.32f * visibilityAlpha)
    }
    val barColor = baseColor.copy(alpha = visibilityAlpha)

    val isSquare = config.barShape == VisualizerBarShape.SQUARE

    when (config.style) {
        VisualizerStyle.BARS -> {
            val isColumn = config.barDirection.isColumnLayout
            val canvasModifier = if (isColumn) {
                modifier
                    .width(config.heightDp.coerceIn(36f, 220f).dp)
                    .fillMaxHeight(config.widthFraction.coerceIn(0.30f, 1f))
            } else {
                modifier
                    .fillMaxWidth(config.widthFraction.coerceIn(0.30f, 1f))
                    .height(config.heightDp.coerceIn(36f, 220f).dp)
            }
            Canvas(modifier = canvasModifier) {
                drawDirectionalBars(
                    levels = levels,
                    direction = config.barDirection,
                    isSquare = isSquare,
                    barColor = barColor,
                    glowColor = glowColor
                )
            }
        }

        VisualizerStyle.RING -> {
            val innerRadiusDp = config.ringInnerRadiusDp.coerceIn(24f, 120f)
            val barLengthDp = config.ringBarLengthDp.coerceIn(12f, 100f)
            val isCentered = config.ringMode == VisualizerRingMode.CENTERED
            val outerExtentDp = if (isCentered) {
                innerRadiusDp + barLengthDp * 0.5f + 10f
            } else {
                innerRadiusDp + barLengthDp + 8f
            }
            val canvasSizeDp = (outerExtentDp * 2f).dp
            Canvas(modifier = modifier.size(canvasSizeDp)) {
                drawRingSpectrum(
                    levels = levels,
                    baseRadius = innerRadiusDp.dp.toPx(),
                    maxSpike = barLengthDp.dp.toPx(),
                    isCentered = isCentered,
                    isSquare = isSquare,
                    visibilityAlpha = visibilityAlpha,
                    barColor = barColor,
                    glowColor = glowColor
                )
            }
        }
    }
}

private fun DrawScope.drawDirectionalBars(
    levels: FloatArray,
    direction: VisualizerBarDirection,
    isSquare: Boolean,
    barColor: Color,
    glowColor: Color
) {
    val count = levels.size.coerceAtLeast(1)
    val edgePad = 2.dp.toPx()
    val glowPad = 0.8.dp.toPx()
    val isColumn = direction.isColumnLayout
    val isBidirectional = direction == VisualizerBarDirection.VERTICAL_CENTER ||
        direction == VisualizerBarDirection.HORIZONTAL_CENTER
    val slotSpan = (if (isColumn) size.height else size.width) / count
    val thickness = (slotSpan * 0.56f).coerceIn(2.dp.toPx(), 16.dp.toPx())
    val minLen = if (isBidirectional) 4.dp.toPx() else 3.dp.toPx()
    val maxLen = ((if (isColumn) size.width else size.height) - edgePad * 2f).coerceAtLeast(minLen)
    val radius = if (isSquare) CornerRadius.Zero else CornerRadius(thickness / 2f, thickness / 2f)

    for (i in 0 until count) {
        val level = levels[i].coerceIn(0f, 1f)
        val len = minLen + level * (maxLen - minLen)
        val slotStart = i * slotSpan + (slotSpan - thickness) / 2f

        val topLeft: Offset
        val barSize: Size
        if (isColumn) {
            val x = when (direction) {
                VisualizerBarDirection.LEFT -> size.width - len - edgePad
                VisualizerBarDirection.RIGHT -> edgePad
                else -> (size.width - len) / 2f
            }
            topLeft = Offset(x, slotStart)
            barSize = Size(len, thickness)
        } else {
            val y = when (direction) {
                VisualizerBarDirection.UP -> size.height - len - edgePad
                VisualizerBarDirection.DOWN -> edgePad
                else -> (size.height - len) / 2f
            }
            topLeft = Offset(slotStart, y)
            barSize = Size(thickness, len)
        }

        drawRoundRect(
            color = glowColor,
            topLeft = Offset(topLeft.x - glowPad, topLeft.y - glowPad),
            size = Size(barSize.width + glowPad * 2f, barSize.height + glowPad * 2f),
            cornerRadius = radius
        )
        drawRoundRect(
            color = barColor,
            topLeft = topLeft,
            size = barSize,
            cornerRadius = radius
        )
    }
}

private fun DrawScope.drawRingSpectrum(
    levels: FloatArray,
    baseRadius: Float,
    maxSpike: Float,
    isCentered: Boolean,
    isSquare: Boolean,
    visibilityAlpha: Float,
    barColor: Color,
    glowColor: Color
) {
    val count = levels.size.coerceAtLeast(1)
    val center = Offset(size.width / 2f, size.height / 2f)
    val strokeWidth = ((2f * PI.toFloat() * baseRadius) / count * 0.48f)
        .coerceIn(1.8.dp.toPx(), 7.5.dp.toPx())
    val cap = if (isSquare) StrokeCap.Butt else StrokeCap.Round
    val glowWidth = strokeWidth + 1.6.dp.toPx()
    val squareGlowEndPad = 0.8.dp.toPx()

    if (!isCentered) {
        drawCircle(
            color = barColor.copy(alpha = (visibilityAlpha * 0.35f).coerceIn(0.05f, 0.5f)),
            radius = baseRadius,
            center = center,
            style = Stroke(width = 1.4.dp.toPx())
        )
    }

    for (i in 0 until count) {
        val angle = (i.toFloat() / count) * (2f * PI.toFloat()) - (PI.toFloat() / 2f)
        val level = levels[i].coerceIn(0f, 1f)
        val cosA = cos(angle)
        val sinA = sin(angle)

        val rInner: Float
        val rOuter: Float
        if (isCentered) {
            val minLen = max(3.5.dp.toPx(), strokeWidth * 0.85f)
            val halfLen = (minLen + level * maxSpike) * 0.5f
            rInner = (baseRadius - halfLen).coerceAtLeast(4.dp.toPx())
            rOuter = baseRadius + halfLen
        } else {
            rInner = baseRadius
            rOuter = baseRadius + 2.dp.toPx() + level * maxSpike
        }

        val glowInner = if (isSquare) (rInner - squareGlowEndPad).coerceAtLeast(0f) else rInner
        val glowOuter = if (isSquare) rOuter + squareGlowEndPad else rOuter

        drawLine(
            color = glowColor,
            start = Offset(center.x + cosA * glowInner, center.y + sinA * glowInner),
            end = Offset(center.x + cosA * glowOuter, center.y + sinA * glowOuter),
            strokeWidth = glowWidth,
            cap = cap
        )
        drawLine(
            color = barColor,
            start = Offset(center.x + cosA * rInner, center.y + sinA * rInner),
            end = Offset(center.x + cosA * rOuter, center.y + sinA * rOuter),
            strokeWidth = strokeWidth,
            cap = cap
        )
    }
}
