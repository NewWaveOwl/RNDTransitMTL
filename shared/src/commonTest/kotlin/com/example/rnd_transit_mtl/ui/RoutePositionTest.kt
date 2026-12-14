/*
 * Main author(s): Caio (92%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl.ui

import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.positionAlongRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The simulated position along a route, now shared by Android and the group (#90). */
class RoutePositionTest {
    private val a = GeoPoint(45.50, -73.57)
    private val b = GeoPoint(45.51, -73.57)
    private val c = GeoPoint(45.51, -73.56)
    private val segments = listOf(a to b, b to c)
    private val distances = segments.map { (from, to) -> from.distanceMetersTo(to) }

    @Test
    fun startEndAndOutOfRangeProgress() {
        assertEquals(a, positionAlongRoute(segments, distances, 0f))
        assertEquals(c, positionAlongRoute(segments, distances, 1f))
        assertEquals(a, positionAlongRoute(segments, distances, -0.5f))
        assertEquals(c, positionAlongRoute(segments, distances, 2f))
    }

    @Test
    fun halfwayIsHalfTheRouteLength() {
        val half = positionAlongRoute(segments, distances, 0.5f)!!
        val total = distances.sum()
        assertEquals(total / 2, a.distanceMetersTo(b).let { first ->
            if (total / 2 <= first) a.distanceMetersTo(half) else first + b.distanceMetersTo(half)
        }, 1.0)
    }

    @Test
    fun anEmptyRouteHasNoPosition() {
        assertNull(positionAlongRoute(emptyList(), emptyList(), 0.5f))
    }
}
