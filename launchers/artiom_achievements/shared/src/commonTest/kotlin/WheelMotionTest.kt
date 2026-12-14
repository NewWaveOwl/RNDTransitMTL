/*
 * Main author(s): Artiom (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.achievementtracker

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WheelMotionTest {
    @Test fun elapsedTimeControlsBothAnimations() {
        for ((spec, durationMs) in listOf(wheelTap to 820L, wheelSnap to 700L)) {
            val motion = TargetBasedAnimation(spec, Float.VectorConverter, 0f, 1f)
            assertEquals(durationMs * 1_000_000L, motion.durationNanos)
            fun sample(frame: Int, hz: Int) = motion.getValueFromNanos(frame * 1_000_000_000L / hz)
            for (hz in listOf(30, 60, 90, 120)) {
                for (tenth in 0..8) {
                    assertEquals(sample(tenth * 6, 60), sample(tenth * hz / 10, hz))
                }
                assertTrue(sample(hz * 6 / 10, hz) < 1f)
                assertEquals(1f, sample(hz * 9 / 10, hz))
            }
        }
    }

    @Test fun tapsSelectVisibleIconsAtRestAndDuringScrolling() {
        for (step in -50..50) {
            val fraction = step / 100f
            for (page in -2..2) {
                val offset = page - fraction
                val centre = offset + wheelShift(offset)
                for (touch in listOf(centre - .25f, centre, centre + .25f)) {
                    assertEquals(page, wheelTapOffset(touch, fraction))
                }
            }
        }
        assertEquals(-1, wheelTapOffset(-.1f, -.5f))
        assertEquals(1, wheelTapOffset(.1f, .5f))
    }

    @Test fun iconsStaySeparatedAndExchangeHighlightSmoothly() {
        for (step in -200..100) {
            val x = step / 100f
            val spacing = 1f + wheelShift(x + 1) - wheelShift(x)
            assertTrue(spacing > (wheelScale(x) + wheelScale(x + 1)) / 2)
            assertEquals(wheelScale(x), wheelScale(-x))
        }
        assertEquals(.5f, selectionWeight(.5f))
        assertEquals(1f, selectionWeight(0f))
        assertEquals(0f, selectionWeight(1f))
    }
}
