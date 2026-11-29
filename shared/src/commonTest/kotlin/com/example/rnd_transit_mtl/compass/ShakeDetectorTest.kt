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
