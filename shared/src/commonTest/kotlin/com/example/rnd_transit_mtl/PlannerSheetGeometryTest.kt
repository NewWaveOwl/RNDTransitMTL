/*
 * Main author(s): Artiom (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.View.main.plannerSheetGeometry
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.tripSheetFlingTarget
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Verifies Figma resting positions and safe positioning in smaller windows. */
class PlannerSheetGeometryTest {
    @Test
    fun slowReleaseStaysInPlaceAndFastReleaseGlidesWithoutSnapping() {
        assertEquals(0.5f, tripSheetFlingTarget(0.5f, 500f, 120f, 1f))
        assertTrue(tripSheetFlingTarget(0.5f, 500f, -800f, 1f) in 0.6f..0.75f)
        assertTrue(tripSheetFlingTarget(0.5f, 500f, 800f, 1f) in 0.25f..0.4f)
        assertEquals(0f, tripSheetFlingTarget(0.04f, 500f, 1800f, 1f))
        assertEquals(1f, tripSheetFlingTarget(0.96f, 500f, -1800f, 1f))
        assertEquals(
            tripSheetFlingTarget(0.5f, 500f, 1400f, 1f),
            tripSheetFlingTarget(0.5f, 500f, 5000f, 1f),
        )
    }

    @Test
    fun referenceFrameKeepsTheOpeningOverviewAndBothEndpoints() {
        val geometry = plannerSheetGeometry(800f, 1f)
        assertEquals(400f, geometry.main, 0.01f)
        assertEquals(100f, geometry.preferences, 0.01f)
        assertEquals(784f, geometry.collapsed, 0.01f)
        assertTrue(geometry.main - 76f - geometry.goGap(geometry.main) in 300f..325f)
        assertEquals(12f, geometry.preferences - 76f - geometry.goGap(geometry.preferences), 0.01f)
    }

    @Test
    fun shortAndWideWindowsKeepOrderedDistinctStopsInsideViewport() {
        listOf(240f to 0.7f, 420f to 1f, 800f to 1.5f).forEach { (height, scale) ->
            val geometry = plannerSheetGeometry(height, scale)
            assertTrue(geometry.preferences >= 0f)
            assertTrue(geometry.preferences < geometry.main)
            assertTrue(geometry.main <= geometry.collapsed)
            assertTrue(geometry.main < height)
        }
    }
}
