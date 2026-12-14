/*
 * Main author(s): Artiom (94%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.current_trip

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.data.assets.toSampleMapPoint
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.geo.uncertaintyRing
import com.example.rnd_transit_mtl.model.group.GroupMapMarker
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.explorationWaypoints
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.MockTripMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TripMapProjection
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.fullMapImage
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.mapLegs

// Layout settings — fills the parent viewport; camera insets are supplied in dp by ActiveMapContent.kt.

/**
 * Renders either the live platform [TransitMap] or the calibrated fallback [MockTripMap] for an active trip.
 *
 * @param liveMap Whether a platform live map host is provided.
 * @param trip Active trip supplying origin, destination, waypoints, and route legs.
 * @param retainedMapProgress Route progress fraction (`0f..1f`) shown on the map.
 * @param positionAvailable Whether a simulated or measured user position can be displayed.
 * @param renderedUserPosition Smoothed WGS84 user coordinate (`latitude`, `longitude`), when available.
 * @param userUncertaintyMeters Optional horizontal GPS uncertainty radius in metres around [renderedUserPosition].
 * @param simulationEnabled Whether position playback is simulated along the route.
 * @param recenterRequest Monotonic counter incremented when the user taps recenter.
 * @param followPosition Whether the camera tracks the moving user position.
 * @param mapInteractive Whether pan/zoom gestures are enabled on the map.
 * @param topInset Measured top overlay height in dp reserved for camera framing.
 * @param bottomInset Measured bottom sheet height in dp reserved for camera framing.
 * @param onManualCameraMove Callback invoked when a user gesture detaches follow-position tracking.
 * @param groupMarkers Other group members on the trip; empty for a solo trip.
 */
@Composable
internal fun ActiveMapSurface(
    liveMap: Boolean,
    trip: Trip,
    retainedMapProgress: Float,
    positionAvailable: Boolean,
    renderedUserPosition: GeoPoint?,
    userUncertaintyMeters: Double?,
    simulationEnabled: Boolean,
    recenterRequest: Int,
    followPosition: Boolean,
    mapInteractive: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onManualCameraMove: () -> Unit,
    groupMarkers: List<GroupMapMarker> = emptyList(),
    cameraInsetsReady: Boolean = topInset > 0.dp && bottomInset > 0.dp,
) {
    val browser = com.example.rnd_transit_mtl.layout.LocalBrowserPlatform.current
    val uncertaintyRadius = userUncertaintyMeters.takeUnless { browser }
    if (liveMap) {
        TransitMap(
            data = TransitMapData(
                trip = trip,
                progress = retainedMapProgress.takeIf { positionAvailable },
                userPosition = renderedUserPosition.takeIf { !simulationEnabled && positionAvailable },
                userUncertaintyMeters = uncertaintyRadius.takeIf { !simulationEnabled && positionAvailable },
                simulatePosition = simulationEnabled,
                recenterRequest = recenterRequest,
                followPosition = followPosition,
                onManualCameraMove = onManualCameraMove,
                interactive = mapInteractive,
                topInset = topInset,
                bottomInset = bottomInset,
                sharedTripFlow = true,
                cameraInsetsReady = cameraInsetsReady,
                groupMarkers = groupMarkers,
            ),
            modifier = Modifier.fillMaxSize(),
        ) {}
    } else {
        val projection = remember(browser, trip) {
            if (browser && trip.legs.any { it.isRouted }) TripMapProjection(trip) else null
        }
        val imageBounds = projection?.imageBounds ?: fullMapImage
        fun mapPoint(point: GeoPoint, label: String) = projection?.point(point, label) ?: point.toSampleMapPoint(label)
        // Keep the bundled map's viewport fixed just like Android's shared map.
        // The panel and directions are overlays, never map-size constraints.
        MockTripMap(
            start = mapPoint(trip.origin.point, trip.origin.label),
            destination = mapPoint(trip.destination.point, trip.destination.label),
            waypoints = trip.explorationWaypoints.map { mapPoint(it.point, it.label) },
            legs = remember(trip, projection) { trip.mapLegs { mapPoint(it, "Route") } },
            progress = retainedMapProgress,
            interactive = mapInteractive,
            matchPlannerBackground = imageBounds == fullMapImage,
            followPosition = followPosition,
            onManualCameraMove = onManualCameraMove,
            showControls = false,
            showPosition = positionAvailable,
            userPosition = renderedUserPosition?.let { mapPoint(it, "Your location") }
                .takeIf { !simulationEnabled && positionAvailable },
            userUncertaintyRing = remember(renderedUserPosition, uncertaintyRadius, simulationEnabled, projection) {
                if (simulationEnabled) emptyList()
                else renderedUserPosition?.let { point ->
                    uncertaintyRadius?.let { radius -> point.uncertaintyRing(radius).map { mapPoint(it, "Location uncertainty") } }
                }.orEmpty()
            },
            recenterRequest = recenterRequest,
            topInset = topInset,
            bottomInset = bottomInset,
            groupMarkers = groupMarkers,
            imageBounds = imageBounds,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
