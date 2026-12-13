package com.keydesk.launcher.ui.visualizer

import android.Manifest
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.keydesk.launcher.data.VisualizerStyle
import com.keydesk.launcher.domain.VisualizerSpectrumMath
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicReference

private class VisualizerSessionHolder {
    var visualizer: Visualizer? = null
    var captureSize: Int = 1024
    var samplingRateMilliHz: Int = 48_000_000
    var usingFallbackCallback: Boolean = false
    var consecutivePollErrors: Int = 0
}

@Composable
fun rememberAudioVisualizerLevels(
    enabled: Boolean,
    style: VisualizerStyle,
    barCount: Int,
    sensitivity: Float,
    symmetric: Boolean = true,
    previewDemoFallback: Boolean = false
): State<FloatArray> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val safeCount = barCount.coerceIn(12, 64)

    val latestStyle by rememberUpdatedState(style)
    val latestSensitivity by rememberUpdatedState(sensitivity)
    val latestSymmetric by rememberUpdatedState(symmetric)

    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val holder = remember { VisualizerSessionHolder() }
    val fallbackWaveRef = remember { AtomicReference<ByteArray?>(null) }
    val displayedState = remember(safeCount) { mutableStateOf(FloatArray(safeCount)) }
    val analyzer = remember { VisualizerSpectrumMath.WaveformFftAnalyzer() }
    val dbTracker = remember(safeCount) { VisualizerSpectrumMath.AdaptiveDbTracker() }

    DisposableEffect(lifecycleOwner, enabled, safeCount) {
        fun stopAndRelease() {
            holder.visualizer?.let { viz ->
                runCatching { viz.enabled = false }
                runCatching { viz.setDataCaptureListener(null, 0, false, false) }
                runCatching { viz.release() }
            }
            holder.visualizer = null
            holder.usingFallbackCallback = false
            holder.consecutivePollErrors = 0
            fallbackWaveRef.set(null)
            dbTracker.reset()
        }

        fun startIfEligible() {
            hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            if (!enabled || !isResumed || !hasPermission || holder.visualizer != null) {
                return
            }

            runCatching {
                val viz = Visualizer(0)
                val sizeRange = Visualizer.getCaptureSizeRange()
                val desired = 1024.coerceIn(sizeRange[0], sizeRange[1])
                val validPowerOfTwo = Integer.highestOneBit(desired).coerceIn(sizeRange[0], sizeRange[1])
                viz.captureSize = validPowerOfTwo
                runCatching { viz.scalingMode = Visualizer.SCALING_MODE_NORMALIZED }
                viz.enabled = true

                holder.captureSize = validPowerOfTwo
                holder.samplingRateMilliHz = runCatching { viz.samplingRate }.getOrDefault(48_000_000)
                holder.usingFallbackCallback = false
                holder.consecutivePollErrors = 0
                fallbackWaveRef.set(null)
                holder.visualizer = viz
            }.onFailure {
                stopAndRelease()
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isResumed = true
                    startIfEligible()
                }

                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP,
                Lifecycle.Event.ON_DESTROY -> {
                    isResumed = false
                    stopAndRelease()
                }

                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (isResumed) {
            startIfEligible()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stopAndRelease()
        }
    }

    LaunchedEffect(enabled, isResumed, hasPermission, safeCount, previewDemoFallback) {
        if (!enabled || !isResumed) {
            displayedState.value = FloatArray(safeCount)
            return@LaunchedEffect
        }
        if (!hasPermission && !previewDemoFallback) {
            displayedState.value = FloatArray(safeCount)
            return@LaunchedEffect
        }

        var waveBuffer = ByteArray(holder.captureSize.coerceAtLeast(128))
        var phase = 0f
        var silentStreak = 0

        fun attachFallbackWaveformListener(viz: Visualizer) {
            holder.usingFallbackCallback = true
            runCatching {
                viz.enabled = false
                viz.setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (waveform != null && waveform.isNotEmpty()) {
                                if (samplingRate > 0) {
                                    holder.samplingRateMilliHz = samplingRate
                                }
                                fallbackWaveRef.set(waveform.copyOf())
                            }
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) = Unit
                    },
                    Visualizer.getMaxCaptureRate().coerceAtLeast(10_000),
                    true,
                    false
                )
                viz.enabled = true
            }
        }

        while (true) {
            val currentStyle = latestStyle
            val activeViz = holder.visualizer
            var liveTarget = FloatArray(safeCount)

            if (activeViz != null) {
                if (!holder.usingFallbackCallback) {
                    val targetLen = holder.captureSize.coerceAtLeast(128)
                    if (waveBuffer.size != targetLen) {
                        waveBuffer = ByteArray(targetLen)
                    }
                    val status = runCatching { activeViz.getWaveForm(waveBuffer) }.getOrDefault(Visualizer.ERROR)
                    if (status == Visualizer.SUCCESS) {
                        holder.consecutivePollErrors = 0
                        liveTarget = VisualizerSpectrumMath.waveformBytesToLevels(
                            waveform = waveBuffer,
                            barCount = safeCount,
                            sensitivity = latestSensitivity,
                            samplingRateMilliHz = holder.samplingRateMilliHz,
                            symmetric = latestSymmetric,
                            circularSmoothing = currentStyle == VisualizerStyle.RING,
                            barCenterSymmetric = currentStyle == VisualizerStyle.BARS,
                            analyzer = analyzer,
                            dbTracker = dbTracker
                        )
                    } else {
                        holder.consecutivePollErrors++
                        if (holder.consecutivePollErrors >= 3) {
                            attachFallbackWaveformListener(activeViz)
                        }
                    }
                } else {
                    val cbWave = fallbackWaveRef.get()
                    if (cbWave != null) {
                        liveTarget = VisualizerSpectrumMath.waveformBytesToLevels(
                            waveform = cbWave,
                            barCount = safeCount,
                            sensitivity = latestSensitivity,
                            samplingRateMilliHz = holder.samplingRateMilliHz,
                            symmetric = latestSymmetric,
                            circularSmoothing = currentStyle == VisualizerStyle.RING,
                            barCenterSymmetric = currentStyle == VisualizerStyle.BARS,
                            analyzer = analyzer,
                            dbTracker = dbTracker
                        )
                    }
                }
            }

            val useDemo = previewDemoFallback &&
                (!hasPermission || VisualizerSpectrumMath.isEffectivelySilent(liveTarget, 0.01f))
            val nextTarget = if (useDemo) {
                phase += 0.07f
                VisualizerSpectrumMath.generateDemoLevels(
                    barCount = safeCount,
                    phaseRad = phase,
                    symmetric = latestSymmetric,
                    circular = currentStyle == VisualizerStyle.RING
                )
            } else {
                liveTarget
            }

            val prev = displayedState.value
            val smoothed = VisualizerSpectrumMath.smoothLevels(
                previous = prev,
                target = nextTarget,
                attack = 0.78f,
                decay = 0.16f
            )
            val bothSilent = VisualizerSpectrumMath.isEffectivelySilent(prev, 0.001f) &&
                VisualizerSpectrumMath.isEffectivelySilent(smoothed, 0.001f)
            if (!bothSilent) {
                silentStreak = 0
                displayedState.value = smoothed
                delay(16L)
            } else {
                silentStreak++
                delay(if (silentStreak >= 15) 120L else 16L)
            }
        }
    }

    return displayedState
}
