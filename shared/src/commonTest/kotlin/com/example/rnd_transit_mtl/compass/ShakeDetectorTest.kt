/*
 * Main author(s): Jimmy (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl.compass

import com.example.rnd_transit_mtl.View.compass.ShakeDetector
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShakeDetectorTest {
    @Test
    fun deliberateShakeFiresOnceUntilMotionSettles() {
        val detector = ShakeDetector()
        fun sample(timeMs: Long, acceleration: Double) =
            detector.sample(timeMs, 0.0, acceleration, 0.0)

        assertFalse(sample(0, 15.0))
        assertFalse(sample(100, -15.0))
        assertTrue(sample(200, 15.0))
        assertFalse(sample(300, -15.0))
        assertFalse(sample(400, 15.0))
        assertFalse(sample(500, -15.0))
        assertFalse(sample(1_000, 15.0))
        assertFalse(sample(1_100, -15.0))
        assertTrue(sample(1_200, 15.0))
    }

    @Test
    fun quietGapExpiresAnIncompleteShake() {
        val detector = ShakeDetector()
        assertFalse(detector.sample(0, 15.0, 0.0, 0.0))
        for (timeMs in 20L..460L step 20) {
            assertFalse(detector.sample(timeMs, 0.0, 0.0, 0.0))
        }
        assertFalse(detector.sample(470, -15.0, 0.0, 0.0))
        assertFalse(detector.sample(540, 15.0, 0.0, 0.0))
        assertTrue(detector.sample(620, -15.0, 0.0, 0.0))
    }

    @Test
    fun resumingSamplingRequiresQuietBeforeAnotherShake() {
        val detector = ShakeDetector()
        assertFalse(detector.sample(0, 15.0, 0.0, 0.0))
        assertFalse(detector.sample(100, -15.0, 0.0, 0.0))
        assertTrue(detector.sample(200, 15.0, 0.0, 0.0))

        detector.pause()

        assertFalse(detector.sample(800, -15.0, 0.0, 0.0))
        assertFalse(detector.sample(900, 15.0, 0.0, 0.0))
        assertFalse(detector.sample(1_000, -15.0, 0.0, 0.0))
        assertFalse(detector.sample(1_450, 0.0, 0.0, 0.0))
        assertFalse(detector.sample(1_500, 15.0, 0.0, 0.0))
        assertFalse(detector.sample(1_600, -15.0, 0.0, 0.0))
        assertTrue(detector.sample(1_700, 15.0, 0.0, 0.0))
    }

    @Test
    fun walkingAndAnIsolatedJoltDoNotActivate() {
        val detector = ShakeDetector()
        repeat(20) { step ->
            assertFalse(detector.sample(step * 200L, if (step % 2 == 0) 8.0 else -8.0, 0.0, 0.0))
        }
        assertFalse(detector.sample(4_000, 20.0, 0.0, 0.0))
        assertFalse(detector.sample(4_020, -20.0, 0.0, 0.0))
        assertFalse(detector.sample(4_090, 20.0, 0.0, 0.0))
        assertFalse(detector.sample(4_700, -20.0, 0.0, 0.0))
        assertFalse(detector.sample(4_800, 0.0, 20.0, 0.0))
    }
}
