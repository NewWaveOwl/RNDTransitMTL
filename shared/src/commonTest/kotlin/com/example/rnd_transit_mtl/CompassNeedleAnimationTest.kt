/*
 * Main author(s): Artiom (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.View.compass.advanceCompassNeedle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CompassNeedleAnimationTest {
    @Test
    fun needleTakesTheShortArcAcrossNorthInBothDirections() {
        val clockwise = advanceCompassNeedle(359f, 1f, 1f / 60)
        val counterclockwise = advanceCompassNeedle(1f, 359f, 1f / 60)
        assertTrue(clockwise > 359f && clockwise < 360f)
        assertTrue(counterclockwise > 0f && counterclockwise < 1f)
    }

    @Test
    fun equalElapsedTimeGivesTheSameAngleAtDifferentRefreshRates() {
        fun advance(frames: Int, secondsPerFrame: Float): Float =
            (1..frames).fold(350f) { angle, _ -> advanceCompassNeedle(angle, 110f, secondsPerFrame) }

        assertEquals(advance(18, 1f / 60), advance(36, 1f / 120), absoluteTolerance = 0.002f)
    }
}
