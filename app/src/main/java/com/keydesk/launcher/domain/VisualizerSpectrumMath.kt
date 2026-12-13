package com.keydesk.launcher.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

object VisualizerSpectrumMath {

    fun fftBytesToLevels(
        fft: ByteArray,
        barCount: Int,
        sensitivity: Float
    ): FloatArray {
        val safeBars = barCount.coerceIn(4, 64)
        val out = FloatArray(safeBars)
        if (fft.size < 4) return out

        val halfSize = fft.size / 2
        val maxUsableBin = max(2, (halfSize * 0.72f).toInt().coerceAtMost(halfSize - 1))
        val safeSensitivity = sensitivity.coerceIn(0.4f, 2.5f)
        val refLog = ln(1f + 72f)

        for (i in 0 until safeBars) {
            val t0 = i.toFloat() / safeBars
            val t1 = (i + 1).toFloat() / safeBars
            // Mild exponential curve gives bass & mids balanced width across bars
            val startBin = (1 + ((maxUsableBin - 1) * t0.pow(1.45f)).toInt()).coerceIn(1, maxUsableBin)
            val endBin = (1 + ((maxUsableBin - 1) * t1.pow(1.45f)).toInt()).coerceIn(startBin, maxUsableBin)

            var peakMag = 0f
            for (k in startBin..endBin) {
                val idx = k * 2
                if (idx + 1 >= fft.size) break
                val re = fft[idx].toFloat()
                val im = fft[idx + 1].toFloat()
                val mag = hypot(re, im)
                if (mag > peakMag) peakMag = mag
            }

            if (peakMag > 1.2f) {
                val normalized = (ln(1f + peakMag) / refLog) * safeSensitivity
                out[i] = normalized.coerceIn(0f, 1f)
            } else {
                out[i] = 0f
            }
        }
        return out
    }

    fun smoothLevels(
        previous: FloatArray,
        target: FloatArray,
        attack: Float = 0.55f,
        decay: Float = 0.22f
    ): FloatArray {
        val size = target.size
        val result = FloatArray(size)
        for (i in 0 until size) {
            val prev = if (i < previous.size) previous[i] else 0f
            val next = target[i]
            val factor = if (next >= prev) attack else decay
            val interpolated = prev + (next - prev) * factor
            result[i] = if (interpolated < 0.004f) 0f else interpolated.coerceIn(0f, 1f)
        }
        return result
    }

    fun isEffectivelySilent(levels: FloatArray, threshold: Float = 0.015f): Boolean {
        for (v in levels) {
            if (abs(v) > threshold) return false
        }
        return true
    }

    fun generateDemoLevels(barCount: Int, phaseRad: Float): FloatArray {
        val safeBars = barCount.coerceIn(4, 64)
        return FloatArray(safeBars) { idx ->
            val ratio = idx.toFloat() / safeBars
            val wave1 = 0.5f + 0.5f * sin(phaseRad + ratio * PI.toFloat() * 3f)
            val wave2 = 0.5f + 0.5f * sin(phaseRad * 1.7f - ratio * PI.toFloat() * 5f)
            (0.14f + 0.45f * wave1 * wave2).coerceIn(0f, 1f)
        }
    }
}
