package com.keydesk.launcher.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object VisualizerSpectrumMath {

    private const val MIN_PEAK_FLOOR = 0.25f

    class WaveformFftAnalyzer {
        var fftSize: Int = 0
            private set
        val halfSize: Int
            get() = fftSize / 2

        private var hannWindow = FloatArray(0)
        private var re = FloatArray(0)
        private var im = FloatArray(0)
        var magnitudes = FloatArray(0)
            private set

        private fun ensureBuffers(size: Int) {
            if (fftSize == size) return
            fftSize = size
            hannWindow = FloatArray(size) { i ->
                (0.5 * (1.0 - cos((2.0 * PI * i) / (size - 1)))).toFloat()
            }
            re = FloatArray(size)
            im = FloatArray(size)
            magnitudes = FloatArray(size / 2)
        }

        fun computeSpectrum(waveform: ByteArray): Boolean {
            if (waveform.size < 64) return false
            val n = Integer.highestOneBit(waveform.size).coerceAtLeast(64)
            ensureBuffers(n)

            var sum = 0f
            for (i in 0 until n) {
                sum += ((waveform[i].toInt() and 0xFF) - 128) / 128f
            }
            val dc = sum / n

            var maxAbs = 0f
            var sumSq = 0f
            for (i in 0 until n) {
                val sample = (((waveform[i].toInt() and 0xFF) - 128) / 128f) - dc
                val absSample = abs(sample)
                if (absSample > maxAbs) maxAbs = absSample
                sumSq += sample * sample
                re[i] = sample * hannWindow[i]
                im[i] = 0f
            }

            val rms = sqrt(sumSq / n)
            if (maxAbs <= 0.012f || rms < 0.004f) {
                magnitudes.fill(0f)
                return false
            }

            // Iterative in-place Radix-2 Cooley-Tukey FFT
            var j = 0
            for (i in 1 until n) {
                var bit = n shr 1
                while ((j and bit) != 0) {
                    j = j xor bit
                    bit = bit shr 1
                }
                j = j xor bit
                if (i < j) {
                    val tmpRe = re[i]
                    re[i] = re[j]
                    re[j] = tmpRe
                    val tmpIm = im[i]
                    im[i] = im[j]
                    im[j] = tmpIm
                }
            }

            var len = 2
            while (len <= n) {
                val halfLen = len ushr 1
                val angle = -2.0 * PI / len
                val wLenRe = cos(angle).toFloat()
                val wLenIm = sin(angle).toFloat()
                var i = 0
                while (i < n) {
                    var wRe = 1f
                    var wIm = 0f
                    for (k in 0 until halfLen) {
                        val evenIdx = i + k
                        val oddIdx = evenIdx + halfLen
                        val uRe = re[evenIdx]
                        val uIm = im[evenIdx]
                        val vRe = re[oddIdx] * wRe - im[oddIdx] * wIm
                        val vIm = re[oddIdx] * wIm + im[oddIdx] * wRe
                        re[evenIdx] = uRe + vRe
                        im[evenIdx] = uIm + vIm
                        re[oddIdx] = uRe - vRe
                        im[oddIdx] = uIm - vIm
                        val nextWRe = wRe * wLenRe - wIm * wLenIm
                        wIm = wRe * wLenIm + wIm * wLenRe
                        wRe = nextWRe
                    }
                    i += len
                }
                len = len shl 1
            }

            // Coherent gain of Hann window for a real sinusoid is N * 0.25
            val norm = n * 0.25f
            val half = n / 2
            magnitudes[0] = 0f
            for (k in 1 until half) {
                magnitudes[k] = hypot(re[k], im[k]) / norm
            }
            return true
        }
    }

    class AdaptiveDbTracker {
        @Volatile
        private var runningPeakDb: Float = -14f

        fun reset() {
            runningPeakDb = -14f
        }

        fun onSilence() {
            runningPeakDb = max(-30f, runningPeakDb - 0.15f)
        }

        fun normalize(compensatedDb: FloatArray, sensitivity: Float): FloatArray {
            var framePeakDb = -80f
            for (v in compensatedDb) {
                if (v > framePeakDb) framePeakDb = v
            }
            if (framePeakDb <= -72f) {
                onSilence()
                return FloatArray(compensatedDb.size)
            }
            runningPeakDb = if (framePeakDb > runningPeakDb) {
                (runningPeakDb + (framePeakDb - runningPeakDb) * 0.30f).coerceIn(-30f, -2f)
            } else {
                max(-30f, runningPeakDb - 0.09f)
            }

            val effectiveCeiling = (0.40f * -8f + 0.60f * runningPeakDb).coerceIn(-26f, -3f)
            val spanDb = 44f
            val effectiveFloor = effectiveCeiling - spanDb
            return FloatArray(compensatedDb.size) { i ->
                val norm = ((compensatedDb[i] - effectiveFloor) / spanDb).coerceIn(0f, 1f)
                applySensitivitySoftLimit(norm.pow(1.25f), sensitivity)
            }
        }
    }

    fun applySensitivitySoftLimit(baseLevel: Float, sensitivity: Float): Float {
        val x = baseLevel.coerceAtLeast(0f) * sensitivity.coerceIn(0.4f, 2.5f)
        val knee = 0.72f
        if (x <= knee) return x.coerceIn(0f, 1f)
        val excess = x - knee
        val headroom = 1f - knee
        return (knee + headroom * (excess / (excess + headroom))).coerceIn(0f, 1f)
    }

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
            val effectiveRef = (0.40f * 0.75f + 0.60f * runningPeak).coerceAtLeast(MIN_PEAK_FLOOR)
            return FloatArray(rawBands.size) { i ->
                ((rawBands[i] / effectiveRef) * sensitivity).coerceIn(0f, 1f)
            }
        }
    }

    fun waveformBytesToLevels(
        waveform: ByteArray,
        barCount: Int,
        sensitivity: Float,
        samplingRateMilliHz: Int = 48_000_000,
        symmetric: Boolean = true,
        circularSmoothing: Boolean = false,
        barCenterSymmetric: Boolean = true,
        analyzer: WaveformFftAnalyzer = WaveformFftAnalyzer(),
        dbTracker: AdaptiveDbTracker? = null
    ): FloatArray {
        val safeBars = barCount.coerceIn(4, 64)
        if (!analyzer.computeSpectrum(waveform)) {
            dbTracker?.onSilence()
            return FloatArray(safeBars)
        }

        val halfSize = analyzer.halfSize
        val magnitudes = analyzer.magnitudes
        val sampleRateHz = when {
            samplingRateMilliHz > 1_000_000 -> samplingRateMilliHz / 1000f
            samplingRateMilliHz > 1_000 -> samplingRateMilliHz.toFloat()
            else -> 48_000f
        }
        val nyquistHz = sampleRateHz * 0.5f
        val binHz = sampleRateHz / analyzer.fftSize

        val minHz = 55f
        val maxHz = min(6_800f, nyquistHz * 0.85f).coerceAtLeast(1500f)
        val minBin = (minHz / binHz).coerceIn(1f, (halfSize - 3).toFloat())
        val maxBin = (maxHz / binHz).coerceIn(minBin + 4f, (halfSize - 1).toFloat())
        val binRatio = maxBin / minBin

        val uniqueBands = if (symmetric) (safeBars + 1) / 2 else safeBars
        val compensatedDb = FloatArray(uniqueBands)

        for (b in 0 until uniqueBands) {
            val f0 = b.toFloat() / uniqueBands
            val f1 = (b + 1).toFloat() / uniqueBands
            val lo = minBin * binRatio.pow(f0)
            val hi = minBin * binRatio.pow(f1)

            val bandAmp = if (hi - lo < 1f) {
                val center = (lo + hi) * 0.5f
                val k0 = floor(center).toInt().coerceIn(1, halfSize - 1)
                val k1 = (k0 + 1).coerceIn(1, halfSize - 1)
                val frac = (center - k0).coerceIn(0f, 1f)
                magnitudes[k0] * (1f - frac) + magnitudes[k1] * frac
            } else {
                val kStart = lo.toInt().coerceIn(1, halfSize - 1)
                val kEnd = ceil(hi).toInt().coerceIn(kStart, halfSize - 1)
                var peak = 0f
                var sumSq = 0f
                var count = 0
                for (k in kStart..kEnd) {
                    val mag = magnitudes[k]
                    if (mag > peak) peak = mag
                    sumSq += mag * mag
                    count++
                }
                val rms = if (count > 0) sqrt(sumSq / count) else 0f
                peak * 0.55f + rms * 0.45f
            }

            val rawDb = 20f * log10(bandAmp.coerceAtLeast(1e-5f))
            val bandPos = if (uniqueBands > 1) b.toFloat() / (uniqueBands - 1) else 0f
            val tiltDb = -2f + 16f * bandPos.pow(0.75f)
            compensatedDb[b] = rawDb + tiltDb
        }

        val safeSensitivity = sensitivity.coerceIn(0.4f, 2.5f)
        val normalizedBands = if (dbTracker != null) {
            dbTracker.normalize(compensatedDb, safeSensitivity)
        } else {
            FloatArray(uniqueBands) { i ->
                val norm = ((compensatedDb[i] + 52f) / 44f).coerceIn(0f, 1f)
                applySensitivitySoftLimit(norm.pow(1.25f), safeSensitivity)
            }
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

        val nyquistHz = if (samplingRateMilliHz > 0) samplingRateMilliHz / 2000f else 22050f
        val targetRatio = (7800f / nyquistHz).coerceIn(0.15f, 0.45f)
        val maxUsableBin = max(6, (halfSize * targetRatio).toInt().coerceAtMost(halfSize - 1))

        val uniqueBands = if (symmetric) (safeBars + 1) / 2 else safeBars
        val minBin = 1f
        val maxBin = maxUsableBin.toFloat().coerceAtLeast(2f)
        val binRatio = maxBin / minBin
        val refLog = ln(1f + 72f)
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

            val bandPos = if (uniqueBands > 1) b.toFloat() / (uniqueBands - 1) else 0f
            val tiltGain = 0.78f + 1.25f * bandPos.pow(0.85f)
            rawBands[b] = if (bandMag > 0.15f) {
                (ln(1f + bandMag * 1.8f) / refLog) * tiltGain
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
            for (i in 0 until safeBars) {
                val dist = min(i, safeBars - 1 - i)
                out[i] = bands[dist.coerceIn(0, uniqueBands - 1)]
            }
        } else {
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
        attack: Float = 0.78f,
        decay: Float = 0.16f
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
