package com.keydesk.launcher.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

object VisualizerSpectrumMath {

    private const val MIN_PEAK_FLOOR = 0.32f

    class AdaptivePeakTracker {
        @Volatile
        private var runningPeak: Float = MIN_PEAK_FLOOR

        fun reset() {
            runningPeak = MIN_PEAK_FLOOR
        }

        fun normalize(rawBands: FloatArray, sensitivity: Float): FloatArray {
            var framePeak = 0f
            for (v in rawBands) {
                if (v > framePeak) framePeak = v
            }
            if (framePeak <= 0.005f) {
                runningPeak = max(MIN_PEAK_FLOOR, runningPeak * 0.985f)
                return FloatArray(rawBands.size)
            }
            if (framePeak > runningPeak) {
                runningPeak += (framePeak - runningPeak) * 0.32f
            } else {
                runningPeak = max(MIN_PEAK_FLOOR, runningPeak * 0.993f)
            }
            val effectiveRef = (0.45f * 0.90f + 0.55f * runningPeak).coerceAtLeast(MIN_PEAK_FLOOR)
            return FloatArray(rawBands.size) { i ->
                ((rawBands[i] / effectiveRef) * sensitivity).coerceIn(0f, 1f)
            }
        }
    }

    fun fftBytesToLevels(
        fft: ByteArray,
        barCount: Int,
        sensitivity: Float,
        samplingRateMilliHz: Int = 0,
        symmetric: Boolean = true,
        circularSmoothing: Boolean = false,
        barCenterSymmetric: Boolean = true,
        peakTracker: AdaptivePeakTracker? = null
    ): FloatArray {
        val safeBars = barCount.coerceIn(4, 64)
        if (fft.size < 4) return FloatArray(safeBars)

        val halfSize = fft.size / 2
        val magnitudes = FloatArray(halfSize)
        for (k in 1 until halfSize) {
            val idx = k * 2
            if (idx + 1 >= fft.size) break
            magnitudes[k] = hypot(fft[idx].toFloat(), fft[idx + 1].toFloat())
        }

        // Focus on the musically active ~60 Hz - 7.8 kHz band regardless of 44.1 / 48 / 96 kHz sample rate
        val nyquistHz = if (samplingRateMilliHz > 0) samplingRateMilliHz / 2000f else 22050f
        val targetRatio = (7800f / nyquistHz).coerceIn(0.15f, 0.45f)
        val maxUsableBin = max(6, (halfSize * targetRatio).toInt().coerceAtMost(halfSize - 1))

        val uniqueBands = if (symmetric) (safeBars + 1) / 2 else safeBars
        val minBin = 1f
        val maxBin = maxUsableBin.toFloat().coerceAtLeast(2f)
        val binRatio = maxBin / minBin
        val refLog = ln(1f + 95f)
        val rawBands = FloatArray(uniqueBands)

        for (b in 0 until uniqueBands) {
            val f0 = b.toFloat() / uniqueBands
            val f1 = (b + 1).toFloat() / uniqueBands
            val lo = minBin * binRatio.pow(f0)
            val hi = minBin * binRatio.pow(f1)

            val bandMag = if (hi - lo < 1f) {
                val center = (lo + hi) * 0.5f
                val k0 = floor(center).toInt().coerceIn(1, halfSize - 1)
                val k1 = (k0 + 1).coerceIn(1, halfSize - 1)
                val frac = (center - k0).coerceIn(0f, 1f)
                magnitudes[k0] * (1f - frac) + magnitudes[k1] * frac
            } else {
                val kStart = lo.toInt().coerceIn(1, halfSize - 1)
                val kEnd = ceil(hi).toInt().coerceIn(kStart, halfSize - 1)
                var peak = 0f
                var sum = 0f
                var count = 0
                for (k in kStart..kEnd) {
                    val mag = magnitudes[k]
                    if (mag > peak) peak = mag
                    sum += mag
                    count++
                }
                val mean = if (count > 0) sum / count else 0f
                peak * 0.65f + mean * 0.35f
            }

            // Pink-noise tilt compensation boosts upper-mids/treble so high bars dance naturally
            val bandPos = if (uniqueBands > 1) b.toFloat() / (uniqueBands - 1) else 0f
            val tiltGain = 0.72f + 1.18f * bandPos.pow(0.85f)
            rawBands[b] = if (bandMag > 0.75f) {
                (ln(1f + bandMag * 1.45f) / refLog) * tiltGain
            } else {
                0f
            }
        }

        val safeSensitivity = sensitivity.coerceIn(0.4f, 2.5f)
        val normalizedBands = if (peakTracker != null) {
            peakTracker.normalize(rawBands, safeSensitivity)
        } else {
            FloatArray(uniqueBands) { i -> (rawBands[i] * safeSensitivity).coerceIn(0f, 1f) }
        }

        val mapped = applySymmetry(
            bands = normalizedBands,
            barCount = safeBars,
            symmetric = symmetric,
            circularSmoothing = circularSmoothing,
            barCenterSymmetric = barCenterSymmetric
        )
        return spatialSmooth(mapped, circular = circularSmoothing)
    }

    fun applySymmetry(
        bands: FloatArray,
        barCount: Int,
        symmetric: Boolean,
        circularSmoothing: Boolean,
        barCenterSymmetric: Boolean = true
    ): FloatArray {
        val safeBars = barCount.coerceIn(4, 64)
        if (!symmetric || bands.isEmpty()) {
            return FloatArray(safeBars) { i -> if (i < bands.size) bands[i] else 0f }
        }
        val uniqueBands = bands.size
        val out = FloatArray(safeBars)
        if (circularSmoothing || !barCenterSymmetric) {
            // Circular symmetry: bass anchors at 12 o'clock and sweeps around both halves to 6 o'clock
            for (i in 0 until safeBars) {
                val dist = min(i, safeBars - 1 - i)
                out[i] = bands[dist.coerceIn(0, uniqueBands - 1)]
            }
        } else {
            // Linear center symmetry: bass anchors in the center and highs ripple toward outer edges
            for (i in 0 until safeBars) {
                val distFromEdge = min(i, safeBars - 1 - i)
                val bandIdx = (uniqueBands - 1 - distFromEdge).coerceIn(0, uniqueBands - 1)
                out[i] = bands[bandIdx]
            }
        }
        return out
    }

    fun spatialSmooth(levels: FloatArray, circular: Boolean): FloatArray {
        val n = levels.size
        if (n < 3) return levels.copyOf()
        val out = FloatArray(n)
        for (i in 0 until n) {
            val prevIdx = if (i > 0) i - 1 else if (circular) n - 1 else 0
            val nextIdx = if (i < n - 1) i + 1 else if (circular) 0 else n - 1
            out[i] = (levels[prevIdx] * 0.20f + levels[i] * 0.60f + levels[nextIdx] * 0.20f)
                .coerceIn(0f, 1f)
        }
        return out
    }

    fun smoothLevels(
        previous: FloatArray,
        target: FloatArray,
        attack: Float = 0.80f,
        decay: Float = 0.14f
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

    fun generateDemoLevels(
        barCount: Int,
        phaseRad: Float,
        symmetric: Boolean = true,
        circular: Boolean = false
    ): FloatArray {
        val safeBars = barCount.coerceIn(4, 64)
        val uniqueBands = if (symmetric) (safeBars + 1) / 2 else safeBars
        val bands = FloatArray(uniqueBands) { idx ->
            val ratio = if (uniqueBands > 1) idx.toFloat() / (uniqueBands - 1) else 0f
            val wave1 = 0.5f + 0.5f * sin(phaseRad + ratio * PI.toFloat() * 2.4f)
            val wave2 = 0.5f + 0.5f * sin(phaseRad * 1.6f - ratio * PI.toFloat() * 4.2f)
            (0.14f + 0.68f * wave1 * wave2).coerceIn(0f, 1f)
        }
        return applySymmetry(
            bands = bands,
            barCount = safeBars,
            symmetric = symmetric,
            circularSmoothing = circular,
            barCenterSymmetric = !circular
        )
    }
}
