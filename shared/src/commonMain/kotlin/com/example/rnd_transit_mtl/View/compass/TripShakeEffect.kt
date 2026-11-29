package com.example.rnd_transit_mtl.View.compass

import androidx.compose.runtime.Composable
import kotlin.math.abs

@Composable
internal expect fun TripShakeEffect(onShake: () -> Unit)

// Detect three strong alternating pulses on one axis within a short window.
internal class ShakeDetector {
    private var axis = 0
    private var positive = false
    private var pulses = 0
    private var firstPulseMs = 0L
    private var lastPulseMs = 0L
    private var lastStrongMotionMs = 0L
    private var awaitingQuiet = false

    fun sample(timeMs: Long, x: Double, y: Double, z: Double): Boolean {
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

        if (awaitingQuiet && timeMs - lastStrongMotionMs >= 450) awaitingQuiet = false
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
