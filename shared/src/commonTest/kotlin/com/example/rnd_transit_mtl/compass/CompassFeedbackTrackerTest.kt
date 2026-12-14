/*
 * Main author(s): Jimmy (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl.compass

import com.example.rnd_transit_mtl.ViewModels.compass.CompassFeedbackEvent
import com.example.rnd_transit_mtl.ViewModels.compass.CompassFeedbackTracker
import com.example.rnd_transit_mtl.ViewModels.compass.CompassState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CompassFeedbackTrackerTest {
    @Test
    fun alignmentWrapsAndRearmsOnlyAfterLeavingTheWiderAngle() {
        val tracker = CompassFeedbackTracker()
        assertNull(tracker.update(CompassState.Direction(150.0, 0f, northUp = true)))
        assertNull(tracker.update(direction(150.0, 0f).copy(lowHeadingAccuracy = true)))
        assertEquals(CompassFeedbackEvent.Aligned, tracker.update(direction(150.0, 350f)))
        assertNull(tracker.update(direction(150.0, 15f)))
        assertNull(tracker.update(CompassState.Direction(150.0, 180f, northUp = true)))
        assertNull(tracker.update(direction(150.0, 5f)))
        assertNull(tracker.update(direction(150.0, 16f)))
        assertEquals(CompassFeedbackEvent.Aligned, tracker.update(direction(150.0, 10f)))
    }

    @Test
    fun approachAccumulatesWithoutReplayingAfterBacktracking() {
        val tracker = CompassFeedbackTracker()
        assertNull(tracker.update(CompassState.NoActiveTrip))
        assertNull(tracker.update(direction(150.0)))
        assertNull(tracker.update(direction(135.0)))
        assertNull(tracker.update(CompassState.LocationStale))
        assertEquals(CompassFeedbackEvent.GettingCloser, tracker.update(direction(120.0)))
        assertNull(tracker.update(direction(155.0)))
        assertNull(tracker.update(direction(120.0)))
        assertEquals(CompassFeedbackEvent.GettingCloser, tracker.update(direction(90.0)))
    }

    @Test
    fun approachResumesThirtyMetersAfterThePeakOfADetour() {
        val tracker = CompassFeedbackTracker()
        assertNull(tracker.update(direction(150.0)))
        for (distance in listOf(180.0, 210.0, 240.0, 300.0, 271.0)) {
            assertNull(tracker.update(direction(distance)))
        }
        assertEquals(CompassFeedbackEvent.GettingCloser, tracker.update(direction(270.0)))
        assertNull(tracker.update(direction(270.0)))
        assertEquals(CompassFeedbackEvent.GettingCloser, tracker.update(direction(240.0)))
        assertEquals(CompassFeedbackEvent.GettingCloser, tracker.update(direction(150.0)))
    }

    @Test
    fun arrivalEmitsOnceAndEndsFeedbackForTheTrip() {
        val tracker = CompassFeedbackTracker()
        assertNull(tracker.update(direction(60.0)))
        assertEquals(CompassFeedbackEvent.Arrived, tracker.update(CompassState.Arrived(20.0)))
        assertNull(tracker.update(direction(30.0, 0f)))
        assertNull(tracker.update(CompassState.Arrived(19.0)))
    }

    @Test
    fun alignmentConsumesAnApproachMilestoneReachedInTheSameUpdate() {
        val tracker = CompassFeedbackTracker()
        assertNull(tracker.update(direction(150.0)))
        assertEquals(CompassFeedbackEvent.Aligned, tracker.update(direction(120.0, 0f)))
        assertNull(tracker.update(direction(120.0, 0f)))
    }

    private fun direction(distance: Double, angle: Float = 90f) =
        CompassState.Direction(distance, angle, northUp = false)
}
