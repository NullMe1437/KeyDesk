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

    val targetRef = remember(safeCount) { AtomicReference(FloatArray(safeCount)) }
    val displayedState = remember(safeCount) { mutableStateOf(FloatArray(safeCount)) }
    val peakTracker = remember(safeCount) { VisualizerSpectrumMath.AdaptivePeakTracker() }

    DisposableEffect(lifecycleOwner, enabled, safeCount) {
        var activeVisualizer: Visualizer? = null

        fun stopAndRelease() {
            activeVisualizer?.let { viz ->
                runCatching { viz.enabled = false }
                runCatching { viz.setDataCaptureListener(null, 0, false, false) }
                runCatching { viz.release() }
            }
            activeVisualizer = null
            peakTracker.reset()
            targetRef.set(FloatArray(safeCount))
        }

        fun startIfEligible() {
            hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            if (!enabled || !isResumed || !hasPermission || activeVisualizer != null) {
                return
            }

            runCatching {
                val viz = Visualizer(0)
                val sizeRange = Visualizer.getCaptureSizeRange()
                val desired = 512.coerceIn(sizeRange[0], sizeRange[1])
                val validPowerOfTwo = Integer.highestOneBit(desired).coerceIn(sizeRange[0], sizeRange[1])
                viz.captureSize = validPowerOfTwo
                runCatching { viz.scalingMode = Visualizer.SCALING_MODE_NORMALIZED }

                val rate = Visualizer.getMaxCaptureRate().coerceAtLeast(10_000)
                viz.setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) = Unit

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft != null && fft.isNotEmpty()) {
                                val currentStyle = latestStyle
                                targetRef.set(
                                    VisualizerSpectrumMath.fftBytesToLevels(
                                        fft = fft,
                                        barCount = safeCount,
                                        sensitivity = latestSensitivity,
                                        samplingRateMilliHz = samplingRate,
                                        symmetric = latestSymmetric,
                                        circularSmoothing = currentStyle == VisualizerStyle.RING,
                                        barCenterSymmetric = currentStyle == VisualizerStyle.BARS,
                                        peakTracker = peakTracker
                                    )
                                )
                            }
                        }
                    },
                    rate,
                    false,
                    true
                )
                viz.enabled = true
                activeVisualizer = viz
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

        var phase = 0f
        while (true) {
            val liveTarget = targetRef.get()
            val useDemo = previewDemoFallback &&
                (!hasPermission || VisualizerSpectrumMath.isEffectivelySilent(liveTarget, 0.01f))
            val nextTarget = if (useDemo) {
                phase += 0.07f
                VisualizerSpectrumMath.generateDemoLevels(
                    barCount = safeCount,
                    phaseRad = phase,
                    symmetric = latestSymmetric,
                    circular = latestStyle == VisualizerStyle.RING
                )
            } else {
                liveTarget
            }

            val prev = displayedState.value
            val smoothed = VisualizerSpectrumMath.smoothLevels(
                previous = prev,
                target = nextTarget,
                attack = 0.80f,
                decay = 0.14f
            )
            val bothSilent = VisualizerSpectrumMath.isEffectivelySilent(prev, 0.001f) &&
                VisualizerSpectrumMath.isEffectivelySilent(smoothed, 0.001f)
            if (!bothSilent) {
                displayedState.value = smoothed
            }
            delay(16L)
        }
    }

    return displayedState
}
