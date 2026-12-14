/*
 * Main author(s): Artiom (81%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.model.ids.TransportId
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.rnd_transit_mtl.data.generation.MockTripGenerator
import com.example.rnd_transit_mtl.data.generation.TripGenerationBounds
import com.example.rnd_transit_mtl.data.generation.TripGenerationInput
import com.example.rnd_transit_mtl.data.generation.TripGenerationResult
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.data.assets.toSampleMapPoint
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.state.trip.TripActionResult
import com.example.rnd_transit_mtl.state.trip.TripsStore
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.bundledMapSize
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TripMapProjection
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.mapImageRect
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.plannerTripBounds
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.toMapPosition
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.tripPointerRotation
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/** Pure geometry/state checks; no Compose clock or changing preview data. */
class TripMapGeometryTest {
    @Test
    fun geographicRoutePastTheBasemapKeepsDistinctPointsBeyondTheImage() = runTest {
        val sample = generatedTrip(TripGenerationBounds())
        val outside = GeoPoint(45.62, -73.62)
        val end = GeoPoint(45.69, -73.63)
        val leg = sample.legs.first().copy(
            geometry = listOf(sample.origin.point, outside, end),
            distanceMeters = sample.origin.point.distanceMetersTo(outside) + outside.distanceMetersTo(end),
            isRouted = true,
        )
        val trip = sample.copy(destination = sample.destination.copy(point = end), legs = listOf(leg))
        val projection = TripMapProjection(trip)

        val middle = projection.point(outside, "Route")
        val destination = projection.point(end, "Destination")
        assertTrue(destination.y < middle.y)
        assertTrue(middle.y < projection.imageBounds.top)
    }

    @Test
    fun portraitCropKeepsPngProportionsAndMatchesCenteredPlannerImage() {
        val viewport = Size(390f, 700f)
        val rect = mapImageRect(viewport, bundledMapSize, crop = true)
        assertEquals(700f, rect.height, absoluteTolerance = 0.001f)
        assertTrue(rect.width > viewport.width)
        assertEquals(195f, rect.center.x, absoluteTolerance = 0.001f)
        assertEquals(350f, rect.center.y, absoluteTolerance = 0.001f)
        assertEquals(
            bundledMapSize.width / bundledMapSize.height,
            rect.width / rect.height,
            absoluteTolerance = 0.001f
        )
    }

    @Test
    fun suppliedUpwardPointerFacesAllFourMovementDirections() {
        assertEquals(0f, tripPointerRotation(Offset.Zero, Offset(0f, -1f)))
        assertEquals(90f, tripPointerRotation(Offset.Zero, Offset(1f, 0f)))
        assertEquals(180f, tripPointerRotation(Offset.Zero, Offset(0f, 1f)))
        assertEquals(270f, tripPointerRotation(Offset.Zero, Offset(-1f, 0f)))
    }

    @Test
    fun seededEndpointsUseVisibleCropOnce() = runTest {
        val viewport = Size(390f, 700f)
        val bounds = plannerTripBounds(viewport, bundledMapSize, titleHeight = 64f)
        val localTrip = generatedTrip(TripGenerationBounds())
        val visibleTrip = generatedTrip(bounds)
        val rect = mapImageRect(viewport, bundledMapSize, crop = true)
        val localStart = localTrip.origin.toSampleMapPoint()
        val localDestination = localTrip.destination.toSampleMapPoint()
        val visibleStart = visibleTrip.origin.toSampleMapPoint()
        val visibleDestination = visibleTrip.destination.toSampleMapPoint()
        assertEquals(localTrip.id, visibleTrip.id)
        // The same seeded points are placed inside the visible crop. Distances are
        // now real, so they shrink with the crop instead of staying synthetic.
        assertNearMapPoint(bounds.toSourcePoint(localStart), visibleStart)
        assertNearMapPoint(bounds.toSourcePoint(localDestination), visibleDestination)
        assertTrue(visibleTrip.distanceKm < localTrip.distanceKm)

        for (point in listOf(visibleStart, visibleDestination)) {
            val screenPoint = point.toMapPosition(rect)
            assertTrue(screenPoint.x in 0f..viewport.width)
            assertTrue(screenPoint.y in 64f..(viewport.height * 0.55f))
        }
        val startOnScreen = visibleStart.toMapPosition(rect)
        val destinationOnScreen = visibleDestination.toMapPosition(rect)
        // Normalized separation is enforced in the visible generation area.
        assertTrue(
            localStart.normalizedDistanceTo(localDestination) >=
                MockTripGenerator.MIN_NORMALIZED_SEPARATION - MAP_POINT_TOLERANCE
        )
        assertTrue((destinationOnScreen - startOnScreen).getDistance() > 60f)
    }

    @Test
    fun viewportChangeAndRestorationDoNotReplaceStoredEndpointsOrElapsedTime() = runTest {
        val bounds = plannerTripBounds(Size(390f, 700f), bundledMapSize, 64f)
        val trip = generatedTrip(bounds)
        val store = TripsStore(nowEpochMillis = { 20_000L })
        assertEquals(TripActionResult.Applied, store.start(trip))
        assertEquals(TripActionResult.Applied, store.updateElapsed(trip.id, 3_500L))
        val restored = assertNotNull(TripsStore.fromSavedStateJson(
            store.toSavedStateJson(), nowEpochMillis = { 30_000L }
        ))
        val active = assertNotNull(restored.activeTrip)
        assertEquals(trip.id, active.id)
        assertEquals(trip.origin, active.origin)
        assertEquals(trip.destination, active.destination)
        assertEquals(3_500L, restored.elapsedMillis)
        assertEquals(0.35f, assertNotNull(restored.progressFor(trip.id)), absoluteTolerance = 0.0001f)
        assertTrue(restored.completedTrips.isEmpty())

        // A different camera changes projected pixels, not the saved Trip.
        val desktopRect = mapImageRect(Size(1000f, 700f), bundledMapSize, crop = true)
        val start = trip.origin.toSampleMapPoint()
        assertTrue(start.toMapPosition(desktopRect) !=
            start.toMapPosition(mapImageRect(Size(390f, 700f), bundledMapSize, true)))
        assertEquals(trip.copy(status = TripStatus.Active), restored.activeTrip)
    }

    private suspend fun generatedTrip(bounds: TripGenerationBounds): Trip =
        assertIs<TripGenerationResult.Success>(
            MockTripGenerator(
                random = Random(7),
                idFactory = { "visible-crop-test" },
                nowEpochMillis = { 1_000L }
            ).generate(
                input = TripGenerationInput(
                    title = "Trip 1",
                    description = "Random mock route with 30 planned minutes.",
                    imageUrl = "",
                    plannedMinutes = 30,
                    selectedTransportIds = listOf(TransportId("walk")),
                    selectedRouteIds = emptyList(),
                    attractionIntensity = 90f
                ),
                transportTypes = listOf(TransportType(TransportId("walk"), "Walk", false)),
                transportRoutes = emptyList(),
                existingTripIds = emptySet(),
                bounds = bounds
            )
        ).trip
}
