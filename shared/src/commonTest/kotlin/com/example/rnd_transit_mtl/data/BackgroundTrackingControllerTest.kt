/*
 * Main author(s): Caio (96%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl.data

import com.example.rnd_transit_mtl.data.location.BackgroundTrackingController
import kotlin.test.Test
import kotlin.test.assertEquals

/** Background tracking starts once it's possible, even if it was blocked at first (PR #124 review). */
class BackgroundTrackingControllerTest {
    private class FakeService {
        var permitted = false
        var starts = 0
        var stops = 0
        val running get() = starts > stops
        fun start(): Boolean {
            if (!permitted) return false
            starts++
            return true
        }
        fun stop() { if (running) stops++ }
    }

    @Test
    fun permissionGrantedMidTripStartsTheServiceThatWasBlocked() {
        val service = FakeService()
        val active = mutableListOf<Boolean>()
        val controller = BackgroundTrackingController(service::start, service::stop, active::add)

        controller.keepTracking(true)
        assertEquals(0, service.starts, "No location permission yet")
        controller.retry()
        assertEquals(0, service.starts)

        service.permitted = true
        controller.retry()
        assertEquals(1, service.starts, "Granting permission starts the service")
        controller.retry()
        assertEquals(1, service.starts, "A running service isn't started twice")
        assertEquals(listOf(true), active)
    }

    @Test
    fun stoppingTrackingStopsTheServiceAndRetriesDoNothing() {
        val service = FakeService().apply { permitted = true }
        val controller = BackgroundTrackingController(service::start, service::stop)

        controller.keepTracking(true)
        controller.keepTracking(false)
        controller.retry()

        assertEquals(1, service.starts)
        assertEquals(1, service.stops)
    }
}
