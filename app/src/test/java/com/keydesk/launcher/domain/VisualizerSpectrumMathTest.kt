package com.keydesk.launcher.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
