/*
 * Main author(s): Jimmy (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: AI level-up (compass #118), whole file
 */

package com.example.rnd_transit_mtl.View.compass

import androidx.compose.runtime.Composable
import kotlin.math.abs

@Composable
internal expect fun TripShakeEffect(detector: ShakeDetector, onShake: () -> Unit)

private const val MAX_INTER_PULSE_MS = 275L
private const val QUIET_TO_REARM_MS = 450L

// Detect three strong alternating pulses on one axis within a short window.
internal class ShakeDetector {
    private var axis = 0
    private var positive = false
    private var pulses = 0
    private var firstPulseMs = 0L
    private var lastPulseMs = 0L
    private var lastStrongMotionMs: Long? = null
    private var awaitingQuiet = false

    fun pause() {
        pulses = 0
        awaitingQuiet = true
        // Time without samples cannot establish that the phone settled.
        lastStrongMotionMs = null
    }

    fun sample(timeMs: Long, x: Double, y: Double, z: Double): Boolean {
        if (pulses > 0 && timeMs - lastPulseMs > MAX_INTER_PULSE_MS) pulses = 0

        val sampleAxis = when {
            abs(x) >= abs(y) && abs(x) >= abs(z) -> 0
            abs(y) >= abs(z) -> 1
            else -> 2
        }
        val acceleration = when (sampleAxis) {
            0 -> x
            1 -> y
            else -> z
        }

        if (awaitingQuiet) {
            val quietStartMs = lastStrongMotionMs ?: timeMs.also { lastStrongMotionMs = it }
            if (timeMs - quietStartMs >= QUIET_TO_REARM_MS) awaitingQuiet = false
        }
        if (abs(acceleration) < 12.0) return false
        lastStrongMotionMs = timeMs
        if (awaitingQuiet) return false

        val samplePositive = acceleration > 0
        if (pulses == 0 || timeMs - firstPulseMs > 550 || sampleAxis != axis) {
            axis = sampleAxis
            positive = samplePositive
            firstPulseMs = timeMs
            lastPulseMs = timeMs
            pulses = 1
            return false
        }
        if (samplePositive == positive || timeMs - lastPulseMs < 65) return false

        positive = samplePositive
        lastPulseMs = timeMs
        pulses++
        if (pulses < 3) return false

        pulses = 0
        awaitingQuiet = true
        return true
    }
}
