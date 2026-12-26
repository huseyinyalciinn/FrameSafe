package com.huseyindev.framesafe.ui.common

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import android.view.Choreographer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.roundToInt

data class DisplayFramePacingState(
    val measuredFps: Int = 0,
    val p95FrameMs: Float = 0f,
    val smoothnessPercent: Int = 100,
    val sampleCount: Int = 0
)

/**
 * Lifecycle-scoped Choreographer frame-pacing probe active ONLY while the caller
 * is visible and resumed (zero background CPU/battery drain).
 */
@Composable
fun rememberLiveDisplayFramePacing(enabled: Boolean): DisplayFramePacingState {
    var state by remember { mutableStateOf(DisplayFramePacingState()) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(enabled, lifecycleOwner) {
        if (!enabled) {
            onDispose { }
        } else {
            val choreographer = Choreographer.getInstance()
            val deltasMs = FloatArray(60)
            var count = 0
            var cursor = 0
            var lastFrameNs = 0L
            var active = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

            val callback = object : Choreographer.FrameCallback {
                override fun doFrame(frameTimeNanos: Long) {
                    if (!active) return
                    if (lastFrameNs != 0L) {
                        val dtMs = (frameTimeNanos - lastFrameNs) / 1_000_000f
                        if (dtMs in 2f..200f) {
                            deltasMs[cursor] = dtMs
                            cursor = (cursor + 1) % deltasMs.size
                            if (count < deltasMs.size) count++
                            if (cursor % 12 == 0 && count >= 12) {
                                val slice = FloatArray(count) { deltasMs[it] }
                                slice.sort()
                                val avgMs = slice.sum() / count
                                val fps = (1000f / avgMs).roundToInt().coerceIn(1, 240)
                                val p95Idx = ((count - 1) * 0.95f).toInt().coerceIn(0, count - 1)
                                val p95 = slice[p95Idx]
                                val jankThreshold = (avgMs * 1.45f).coerceAtLeast(22f)
                                val smoothCount = slice.count { it <= jankThreshold }
                                val smoothPct = ((smoothCount * 100f) / count).roundToInt().coerceIn(0, 100)
                                state = DisplayFramePacingState(
                                    measuredFps = fps,
                                    p95FrameMs = p95,
                                    smoothnessPercent = smoothPct,
                                    sampleCount = count
                                )
                            }
                        }
                    }
                    lastFrameNs = frameTimeNanos
                    choreographer.postFrameCallback(this)
                }
            }

            if (active) {
                choreographer.postFrameCallback(callback)
            }

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        if (!active) {
                            active = true
                            lastFrameNs = 0L
                            choreographer.postFrameCallback(callback)
                        }
                    }
                    Lifecycle.Event.ON_PAUSE -> {
                        active = false
                        choreographer.removeFrameCallback(callback)
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)

            onDispose {
                active = false
                lifecycleOwner.lifecycle.removeObserver(observer)
                choreographer.removeFrameCallback(callback)
            }
        }
    }

    return state
}

/**
 * Foreground-only reactive battery & PowerManager thermal listener (throttled to >= 4s)
 * so temperature, power draw (W), and thermal headroom refresh live without tapping Refresh.
 */
@Composable
fun ObserveLiveThermalUpdates(
    onThermalOrBatteryChanged: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestCallback by rememberUpdatedState(onThermalOrBatteryChanged)

    DisposableEffect(context, lifecycleOwner) {
        var lastTriggerMs = 0L
        var registered = false

        fun triggerThrottled() {
            val now = System.currentTimeMillis()
            if (now - lastTriggerMs >= 4_000L) {
                lastTriggerMs = now
                latestCallback()
            }
        }

        val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    triggerThrottled()
                }
            }
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val thermalListener = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            PowerManager.OnThermalStatusChangedListener { triggerThrottled() }
        } else {
            null
        }

        fun register() {
            if (registered) return
            registered = true
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(
                        batteryReceiver,
                        IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                        Context.RECEIVER_NOT_EXPORTED
                    )
                } else {
                    @Suppress("UnspecifiedRegisterReceiverFlag")
                    context.registerReceiver(
                        batteryReceiver,
                        IntentFilter(Intent.ACTION_BATTERY_CHANGED)
                    )
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && thermalListener != null) {
                runCatching { powerManager?.addThermalStatusListener(thermalListener) }
            }
        }

        fun unregister() {
            if (!registered) return
            registered = false
            runCatching { context.unregisterReceiver(batteryReceiver) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && thermalListener != null) {
                runCatching { powerManager?.removeThermalStatusListener(thermalListener) }
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> register()
                Lifecycle.Event.ON_STOP -> unregister()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            register()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }
}
