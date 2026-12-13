package com.keydesk.launcher.ui.visualizer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.keydesk.launcher.data.AudioVisualizerConfig
import com.keydesk.launcher.data.VisualizerStyle
import com.keydesk.launcher.domain.ColorHexHelper
import com.keydesk.launcher.domain.VisualizerSpectrumMath
import com.keydesk.launcher.ui.theme.ResolvedKeyPalette
import kotlin.math.PI
import kotlin.math.cos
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

    when (config.style) {
        VisualizerStyle.BARS -> {
            Canvas(
                modifier = modifier
                    .fillMaxWidth(config.widthFraction.coerceIn(0.30f, 1f))
                    .height(config.heightDp.coerceIn(36f, 220f).dp)
            ) {
                val count = levels.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.56f).coerceIn(2.dp.toPx(), 16.dp.toPx())
                val minBarHeight = 3.dp.toPx()
                val maxBarHeight = (size.height - 4.dp.toPx()).coerceAtLeast(minBarHeight)
                val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

                for (i in 0 until count) {
                    val level = levels[i].coerceIn(0f, 1f)
                    val h = (minBarHeight + level * (maxBarHeight - minBarHeight))
                    val x = i * slotWidth + (slotWidth - barWidth) / 2f
                    val y = size.height - h

                    drawRoundRect(
                        color = glowColor,
                        topLeft = Offset(x - 0.8.dp.toPx(), y - 0.8.dp.toPx()),
                        size = Size(barWidth + 1.6.dp.toPx(), h + 1.6.dp.toPx()),
                        cornerRadius = radius
                    )
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, h),
                        cornerRadius = radius
                    )
                }
            }
        }

        VisualizerStyle.RING -> {
            val innerRadiusDp = config.ringInnerRadiusDp.coerceIn(24f, 120f)
            val barLengthDp = config.ringBarLengthDp.coerceIn(12f, 100f)
            val canvasSizeDp = ((innerRadiusDp + barLengthDp + 8f) * 2f).dp
            Canvas(modifier = modifier.size(canvasSizeDp)) {
                val count = levels.size.coerceAtLeast(1)
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = innerRadiusDp.dp.toPx()
                val maxSpike = barLengthDp.dp.toPx()
                val strokeWidth = ((2f * PI.toFloat() * baseRadius) / count * 0.46f)
                    .coerceIn(1.6.dp.toPx(), 7.dp.toPx())

                drawCircle(
                    color = barColor.copy(alpha = (visibilityAlpha * 0.35f).coerceIn(0.05f, 0.5f)),
                    radius = baseRadius,
                    center = center,
                    style = Stroke(width = 1.4.dp.toPx())
                )

                for (i in 0 until count) {
                    val angle = (i.toFloat() / count) * (2f * PI.toFloat()) - (PI.toFloat() / 2f)
                    val level = levels[i].coerceIn(0f, 1f)
                    val spike = 2.dp.toPx() + level * maxSpike
                    val cosA = cos(angle)
                    val sinA = sin(angle)

                    val start = Offset(
                        center.x + cosA * baseRadius,
                        center.y + sinA * baseRadius
                    )
                    val end = Offset(
                        center.x + cosA * (baseRadius + spike),
                        center.y + sinA * (baseRadius + spike)
                    )

                    drawLine(
                        color = glowColor,
                        start = start,
                        end = end,
                        strokeWidth = strokeWidth + 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = barColor,
                        start = start,
                        end = end,
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
