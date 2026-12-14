/*
 * Main author(s): Artiom (83%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.View.compass.*
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import kotlin.test.*
class WebPlannerTimeTest {
    @Test fun compassUsesGeographicBearingAndRevealThreshold() {
        assertEquals(0f,compassBearing(GeoPoint(0.0,0.0),GeoPoint(1.0,0.0)),0.01f)
        assertEquals(90f,compassBearing(GeoPoint(0.0,0.0),GeoPoint(0.0,1.0)),0.01f)
        assertFalse(compassDestinationRevealed(null))
        assertFalse(compassDestinationRevealed(250.1))
        assertTrue(compassDestinationRevealed(250.0))
        assertTrue(compassDestinationRevealed(0.0))
    }

    @Test
    fun previouslyRevealedDestinationOnlyClaimsProximityWithAFreshNearbyFix() {
        val trip = guidanceTestTrip()
        val destination = trip.destination.point
        val lastKnown = GeoPoint(destination.latitude, destination.longitude + 0.02)
        assertTrue(lastKnown.distanceMetersTo(destination) > 1_000)
        val stale = webCompassGuidance(trip, lastKnown, fresh = false)
        assertEquals(compassBearing(lastKnown, destination), stale.bearing)
        assertEquals(Res.string.compass_from_last_known, stale.sourceLabel)
        assertEquals(Res.string.compass_revealed, stale.proximityLabel(revealed = true))
        assertFalse(webCompassGuidance(trip, destination, fresh = false).withinRevealDistance)
        val freshFar = webCompassGuidance(trip, lastKnown, fresh = true)
        assertEquals(Res.string.compass_revealed, freshFar.proximityLabel(revealed = true))
        val near = webCompassGuidance(trip, destination, fresh = true)
        assertEquals(Res.string.compass_within_reveal, near.proximityLabel(revealed = true))
        val missing = webCompassGuidance(trip, null, fresh = false)
        assertEquals(compassBearing(trip.origin.point, destination), missing.bearing)
        assertEquals(Res.string.compass_from_start, missing.sourceLabel)
    }
}
