package com.example.rnd_transit_mtl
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
}
