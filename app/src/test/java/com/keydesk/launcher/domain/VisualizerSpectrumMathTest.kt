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
