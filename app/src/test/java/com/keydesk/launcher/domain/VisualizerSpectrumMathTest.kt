package com.keydesk.launcher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

class VisualizerSpectrumMathTest {

    @Test
    fun silenceFftProducesZeroLevels() {
        val fft = ByteArray(256)
        val levels = VisualizerSpectrumMath.fftBytesToLevels(fft, barCount = 24, sensitivity = 1.2f)
        assertEquals(24, levels.size)
        assertTrue(VisualizerSpectrumMath.isEffectivelySilent(levels))
    }

    @Test
    fun nonZeroFftProducesBoundedLevels() {
        val fft = ByteArray(256) { idx ->
            when {
                idx in 4..40 -> if (idx % 2 == 0) 45 else -35
                idx in 41..120 -> 15
                else -> 0
            }
        }
        val levels = VisualizerSpectrumMath.fftBytesToLevels(fft, barCount = 28, sensitivity = 1.5f)
        assertEquals(28, levels.size)
        assertFalse(VisualizerSpectrumMath.isEffectivelySilent(levels))
        assertTrue(levels.all { it in 0f..1f })
    }

    @Test
    fun symmetricBarsAndRingMaintainExactMirrorInvariant() {
        val fft = ByteArray(512) { idx ->
            when {
                idx in 2..90 -> if (idx % 2 == 0) 52 else -28
                idx in 91..220 -> 18
                else -> 0
            }
        }
        val barLevels = VisualizerSpectrumMath.fftBytesToLevels(
            fft = fft,
            barCount = 28,
            sensitivity = 1.3f,
            symmetric = true,
            circularSmoothing = false,
            barCenterSymmetric = true
        )
        for (i in 0 until barLevels.size / 2) {
            assertEquals(barLevels[i], barLevels[barLevels.size - 1 - i], 0.0001f)
        }

        val ringLevels = VisualizerSpectrumMath.fftBytesToLevels(
            fft = fft,
            barCount = 28,
            sensitivity = 1.3f,
            symmetric = true,
            circularSmoothing = true,
            barCenterSymmetric = false
        )
        assertEquals(ringLevels.first(), ringLevels.last(), 0.0001f)
        for (i in 0 until ringLevels.size / 2) {
            assertEquals(ringLevels[i], ringLevels[ringLevels.size - 1 - i], 0.0001f)
        }
    }

    @Test
    fun highSampleRateAdaptsActiveBandWithoutDeadTail() {
        val fft = ByteArray(512)
        // Energy in low-to-mid active bins (bins 2..40, up to ~7.5 kHz at 96 kHz sample rate)
        for (k in 2..40) {
            fft[k * 2] = 42
            fft[k * 2 + 1] = -24
        }
        val levels = VisualizerSpectrumMath.fftBytesToLevels(
            fft = fft,
            barCount = 24,
            sensitivity = 1.4f,
            samplingRateMilliHz = 96_000_000,
            symmetric = false
        )
        assertEquals(24, levels.size)
        assertTrue(levels.takeLast(6).any { it > 0.05f })
    }

    @Test
    fun adaptivePeakTrackerNormalizesQuietSignalAndZerosSilence() {
        val tracker = VisualizerSpectrumMath.AdaptivePeakTracker()
        val quietBands = floatArrayOf(0.18f, 0.12f, 0.08f, 0.05f)
        val scaled = tracker.normalize(quietBands, sensitivity = 1.2f)
        assertTrue(scaled.all { it in 0f..1f })
        assertTrue(scaled[0] > quietBands[0])

        val silent = tracker.normalize(FloatArray(4), sensitivity = 1.2f)
        assertTrue(VisualizerSpectrumMath.isEffectivelySilent(silent))
    }

    @Test
    fun spatialSmoothSoftensIsolatedDip() {
        val raw = floatArrayOf(0.8f, 0.0f, 0.8f, 0.8f)
        val linear = VisualizerSpectrumMath.spatialSmooth(raw, circular = false)
        assertEquals(0.32f, linear[1], 0.001f)

        val circular = VisualizerSpectrumMath.spatialSmooth(floatArrayOf(0.2f, 0.8f, 0.9f), circular = true)
        assertEquals(0.2f * 0.6f + 0.8f * 0.2f + 0.9f * 0.2f, circular[0], 0.001f)
    }

    @Test
    fun smoothLevelsAppliesAttackAndDecay() {
        val prev = floatArrayOf(0f, 0.8f)
        val target = floatArrayOf(1f, 0f)
        val smoothed = VisualizerSpectrumMath.smoothLevels(prev, target, attack = 0.5f, decay = 0.25f)
        assertEquals(0.5f, smoothed[0], 0.001f)
        assertEquals(0.6f, smoothed[1], 0.001f)
    }

    @Test
    fun demoLevelsAreBoundedAndNonEmpty() {
        val demo = VisualizerSpectrumMath.generateDemoLevels(barCount = 20, phaseRad = 0.8f)
        assertEquals(20, demo.size)
        assertTrue(demo.all { it in 0f..1f })
        assertFalse(VisualizerSpectrumMath.isEffectivelySilent(demo))
    }

    private fun synthesizeWaveform(
        size: Int = 1024,
        sampleRateHz: Float = 48_000f,
        generator: (tSec: Float) -> Float
    ): ByteArray {
        return ByteArray(size) { i ->
            val t = i.toFloat() / sampleRateHz
            val v = generator(t).coerceIn(-1f, 1f)
            (128 + (v * 127f).roundToInt()).coerceIn(0, 255).toByte()
        }
    }

    @Test
    fun silentAndDitheredWaveformProducesZeroLevels() {
        val analyzer = VisualizerSpectrumMath.WaveformFftAnalyzer()
        val tracker = VisualizerSpectrumMath.AdaptiveDbTracker()

        val allSilence = ByteArray(1024) { 128.toByte() }
        val silenceLevels = VisualizerSpectrumMath.waveformBytesToLevels(
            waveform = allSilence,
            barCount = 28,
            sensitivity = 1.5f,
            analyzer = analyzer,
            dbTracker = tracker
        )
        assertTrue(VisualizerSpectrumMath.isEffectivelySilent(silenceLevels))

        val oneLsbDither = ByteArray(1024) { idx ->
            when (idx % 3) {
                0 -> 127.toByte()
                1 -> 128.toByte()
                else -> 129.toByte()
            }
        }
        val ditherLevels = VisualizerSpectrumMath.waveformBytesToLevels(
            waveform = oneLsbDither,
            barCount = 28,
            sensitivity = 1.5f,
            analyzer = analyzer,
            dbTracker = tracker
        )
        assertTrue(VisualizerSpectrumMath.isEffectivelySilent(ditherLevels))
    }

    @Test
    fun pureSineWavesPeakInExpectedFrequencyRegions() {
        val analyzer = VisualizerSpectrumMath.WaveformFftAnalyzer()
        val sr = 48_000f

        val bassWave = synthesizeWaveform(1024, sr) { t -> 0.55f * sin(2f * PI.toFloat() * 120f * t) }
        val midWave = synthesizeWaveform(1024, sr) { t -> 0.55f * sin(2f * PI.toFloat() * 1200f * t) }
        val highWave = synthesizeWaveform(1024, sr) { t -> 0.55f * sin(2f * PI.toFloat() * 6000f * t) }

        val bassLevels = VisualizerSpectrumMath.waveformBytesToLevels(
            waveform = bassWave, barCount = 24, sensitivity = 1.2f,
            samplingRateMilliHz = 48_000_000, symmetric = false, analyzer = analyzer
        )
        val midLevels = VisualizerSpectrumMath.waveformBytesToLevels(
            waveform = midWave, barCount = 24, sensitivity = 1.2f,
            samplingRateMilliHz = 48_000_000, symmetric = false, analyzer = analyzer
        )
        val highLevels = VisualizerSpectrumMath.waveformBytesToLevels(
            waveform = highWave, barCount = 24, sensitivity = 1.2f,
            samplingRateMilliHz = 48_000_000, symmetric = false, analyzer = analyzer
        )

        val bassPeakIdx = bassLevels.indices.maxByOrNull { bassLevels[it] } ?: -1
        val midPeakIdx = midLevels.indices.maxByOrNull { midLevels[it] } ?: -1
        val highPeakIdx = highLevels.indices.maxByOrNull { highLevels[it] } ?: -1

        assertTrue("Bass peak $bassPeakIdx should be in lower bars", bassPeakIdx in 0..7)
        assertTrue("Mid peak $midPeakIdx should be above bass $bassPeakIdx", midPeakIdx > bassPeakIdx + 4)
        assertTrue("High peak $highPeakIdx should be above mid $midPeakIdx", highPeakIdx > midPeakIdx + 3)
    }

    @Test
    fun realisticMultiBandMusicAnimatesAllBarsWithoutDeadBars() {
        val analyzer = VisualizerSpectrumMath.WaveformFftAnalyzer()
        val tracker = VisualizerSpectrumMath.AdaptiveDbTracker()
        val freqs = floatArrayOf(85f, 160f, 320f, 680f, 1300f, 2600f, 4800f, 7600f)
        val amps = floatArrayOf(0.28f, 0.16f, 0.12f, 0.09f, 0.06f, 0.04f, 0.025f, 0.018f)

        val songWave = synthesizeWaveform(1024, 48_000f) { t ->
            var sum = 0f
            for (k in freqs.indices) {
                sum += amps[k] * sin(2f * PI.toFloat() * freqs[k] * t)
            }
            sum
        }

        val levels = VisualizerSpectrumMath.waveformBytesToLevels(
            waveform = songWave,
            barCount = 28,
            sensitivity = 1.2f,
            samplingRateMilliHz = 48_000_000,
            symmetric = true,
            circularSmoothing = false,
            barCenterSymmetric = true,
            analyzer = analyzer,
            dbTracker = tracker
        )
        assertEquals(28, levels.size)
        assertTrue("Every bar should animate on rich music, min was ${levels.minOrNull()}", levels.all { it > 0.08f })
        assertTrue(levels.all { it in 0f..1f })
    }

    @Test
    fun adaptiveDbTrackerLiftsQuietMusicWhilePreservingLoudContrast() {
        val analyzer = VisualizerSpectrumMath.WaveformFftAnalyzer()
        val tracker = VisualizerSpectrumMath.AdaptiveDbTracker()

        val quietWave = synthesizeWaveform(1024, 48_000f) { t ->
            0.09f * sin(2f * PI.toFloat() * 140f * t) + 0.04f * sin(2f * PI.toFloat() * 1500f * t)
        }
        var quietLevels = FloatArray(24)
        repeat(6) {
            quietLevels = VisualizerSpectrumMath.waveformBytesToLevels(
                waveform = quietWave, barCount = 24, sensitivity = 1.2f,
                samplingRateMilliHz = 48_000_000, symmetric = false, analyzer = analyzer, dbTracker = tracker
            )
        }
        val quietPeak = quietLevels.maxOrNull() ?: 0f
        assertTrue("Quiet song should visibly animate ($quietPeak)", quietPeak > 0.25f)

        val loudWave = synthesizeWaveform(1024, 48_000f) { t ->
            0.65f * sin(2f * PI.toFloat() * 140f * t) + 0.25f * sin(2f * PI.toFloat() * 1500f * t)
        }
        val loudLevels = VisualizerSpectrumMath.waveformBytesToLevels(
            waveform = loudWave, barCount = 24, sensitivity = 1.2f,
            samplingRateMilliHz = 48_000_000, symmetric = false, analyzer = analyzer, dbTracker = tracker
        )
        val loudPeak = loudLevels.maxOrNull() ?: 0f
        assertTrue("Loud drop ($loudPeak) should punch above quiet verse ($quietPeak)", loudPeak > quietPeak)
    }

    @Test
    fun waveformSymmetryAndHighSampleRateWorkCleanly() {
        val analyzer = VisualizerSpectrumMath.WaveformFftAnalyzer()
        val music96k = synthesizeWaveform(1024, 96_000f) { t ->
            0.25f * sin(2f * PI.toFloat() * 140f * t) +
                0.12f * sin(2f * PI.toFloat() * 1200f * t) +
                0.05f * sin(2f * PI.toFloat() * 7200f * t)
        }

        val bars = VisualizerSpectrumMath.waveformBytesToLevels(
            waveform = music96k, barCount = 28, sensitivity = 1.2f,
            samplingRateMilliHz = 96_000_000, symmetric = true,
            circularSmoothing = false, barCenterSymmetric = true, analyzer = analyzer
        )
        for (i in 0 until bars.size / 2) {
            assertEquals(bars[i], bars[bars.size - 1 - i], 0.0001f)
        }

        val ring = VisualizerSpectrumMath.waveformBytesToLevels(
            waveform = music96k, barCount = 28, sensitivity = 1.2f,
            samplingRateMilliHz = 96_000_000, symmetric = true,
            circularSmoothing = true, barCenterSymmetric = false, analyzer = analyzer
        )
        assertEquals(ring.first(), ring.last(), 0.0001f)
        assertTrue("96 kHz high end should stay active", ring.any { it > 0.20f })
    }

    @Test
    fun highSensitivityUsesSoftLimitWithoutFlatClipping() {
        val belowKnee = VisualizerSpectrumMath.applySensitivitySoftLimit(0.25f, 2.5f)
        assertEquals(0.625f, belowKnee, 0.0001f)

        val midPeak = VisualizerSpectrumMath.applySensitivitySoftLimit(0.50f, 2.5f)
        val highPeak = VisualizerSpectrumMath.applySensitivitySoftLimit(0.85f, 2.5f)
        assertTrue("Soft knee should exceed 0.72 threshold ($midPeak)", midPeak > 0.72f)
        assertTrue("Soft knee should stay below hard clip 1.0 ($highPeak)", highPeak < 1.0f)
        assertTrue("Higher input ($highPeak) must still exceed lower input ($midPeak)", highPeak > midPeak)
    }
}
