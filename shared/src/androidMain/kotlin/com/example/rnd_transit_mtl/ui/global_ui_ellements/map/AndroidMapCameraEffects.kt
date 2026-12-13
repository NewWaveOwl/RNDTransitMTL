package com.example.rnd_transit_mtl.ui.global_ui_ellements.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.data.assets.SampleMapBounds
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.trip.Trip
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.maplibre.compose.camera.CameraAnimation
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.camera.CameraMoveReason
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.map.MapState
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.util.DpPadding
import org.maplibre.spatialk.geojson.BoundingBox

// Keep camera motion separate from style retries and map rendering.
private val TripFitMaxMargin = 24.dp
private val BrowsingRegionalFitPadding = 24.dp
private const val BrowsingFocusMinZoom = 13.0
private const val ActiveTripRecenterMinZoom = 16.0
private const val AUTO_CENTER_SETTLE_DELAY_MILLIS = 1_200L
private const val AUTO_CENTER_EASE_DURATION_MILLIS = 1_800
private val OfflineBounds = with(SampleMapBounds) {
    BoundingBox(west = west, south = south, east = east, north = north)
}

/** Coordinates route-bounds fitting, explicit recentering, and follow-position camera tracking for trips. */
@Composable
internal fun AndroidTripCameraEffects(
    map: MapState,
    data: TransitMapData,
    trip: Trip?,
    bounds: BoundingBox?,
    marker: GeoPoint?,
) {
    val latestData by rememberUpdatedState(data)
    var fittedTripId by remember { mutableStateOf<TripId?>(null) }
    LaunchedEffect(map, trip?.id, data.recenterRequest) {
        if (trip == null) {
            fittedTripId = null
            return@LaunchedEffect
        }
        if (bounds == null || data.followPosition || (fittedTripId == trip.id && data.recenterRequest == 0)) {
            return@LaunchedEffect
        }
        snapshotFlow { latestData.cameraInsetsReady }.first { it }
        val viewport = map.awaitViewport()
        val padding = latestData.visibleMapPadding(viewport.size.height)
        val margin = minOf(
            TripFitMaxMargin,
            viewport.size.width / 4,
            (viewport.size.height - padding.top - padding.bottom) / 4,
        )
        fittedTripId = trip.id
        map.animateCameraToBounds(
            bounds,
            CameraFit(
                cameraPadding = DpPadding.Zero,
                fitPadding = DpPadding(margin, padding.top + margin, margin, padding.bottom + margin),
            ),
            CameraAnimation.Ease.Standard,
        )
    }

    val onManualCameraMove by rememberUpdatedState(data.onManualCameraMove)
    LaunchedEffect(map, data.followPosition) {
        if (!data.followPosition) return@LaunchedEffect
        snapshotFlow { map.isCameraMoving && map.cameraMoveReason == CameraMoveReason.Gesture }
            .collect { moving -> if (moving) onManualCameraMove() }
    }

    var handledRecenterRequest by remember(map, trip?.id) { mutableIntStateOf(0) }
    var recenterAnimating by remember(map, trip?.id) { mutableStateOf(false) }
    val latestMarker by rememberUpdatedState(marker)
    // A moving GPS marker must not cancel and restart an explicit recenter animation.
    LaunchedEffect(map, trip?.id, data.recenterRequest, marker != null) {
        val request = data.recenterRequest
        if (request <= 0 || request == handledRecenterRequest || marker == null) return@LaunchedEffect
        snapshotFlow { latestData.cameraInsetsReady }.first { it }
        val viewport = map.awaitViewport()
        val target = latestMarker ?: return@LaunchedEffect
        handledRecenterRequest = request
        recenterAnimating = true
        try {
            map.animateCamera(
                CameraUpdate(
                    center = target.position(),
                    zoom = maxOf(ActiveTripRecenterMinZoom, map.cameraPosition.zoom),
                    padding = latestData.visibleMapPadding(viewport.size.height),
                ),
                CameraAnimation.Ease.Standard,
            )
        } finally {
            recenterAnimating = false
        }
    }

    // Overlay resizing only reveals/hides the map. Keep the last camera padding
    // until the user explicitly recenters, including on subsequent GPS updates.
    LaunchedEffect(map, trip?.id, data.followPosition, marker, recenterAnimating, handledRecenterRequest) {
        if (data.followPosition && marker != null && !recenterAnimating && data.recenterRequest == handledRecenterRequest) {
            map.setCameraPosition(map.cameraPosition.copy(center = marker.position()))
        }
    }
}

/** Coordinates initial regional fit, saved camera persistence, and auto/manual recentering in browsing mode. */
@Composable
internal fun AndroidBrowsingCameraEffects(
    map: MapState,
    data: TransitMapData,
    session: AndroidPlannerMapSession,
    savedCamera: CameraPosition?,
    confirmedPin: GeoPoint?,
    fix: com.example.rnd_transit_mtl.data.location.LocationUpdate.Fix?,
    offline: Boolean,
    regionalBounds: BoundingBox,
    styleLoadState: StyleLoadState,
) {
    val latestData by rememberUpdatedState(data)
    val localFix = fix?.takeIf { session.containsPoint(it.point) }
    val latestLocalFix by rememberUpdatedState(localFix)
    val hasLocalFix = localFix != null
    var centeredPin by remember { mutableStateOf(confirmedPin.takeIf { savedCamera != null }) }
    var handledPlannerRecenter by remember { mutableIntStateOf(0) }
    var cameraReady by remember { mutableStateOf(false) }

    LaunchedEffect(map) {
        val viewport = map.awaitViewport()
        if (savedCamera == null && confirmedPin == null && map.cameraMoveReason != CameraMoveReason.Gesture) {
            val fit = if (offline) {
                CameraFit(cameraPadding = latestData.visibleMapPadding(viewport.size.height))
            } else {
                CameraFit(
                    fitPadding = DpPadding(
                        BrowsingRegionalFitPadding,
                        BrowsingRegionalFitPadding,
                        BrowsingRegionalFitPadding,
                        BrowsingRegionalFitPadding,
                    ),
                )
            }
            map.fitCameraToBounds(if (offline) OfflineBounds else regionalBounds, fit)
        }
        cameraReady = true
        snapshotFlow { if (!map.isCameraMoving) map.cameraPosition else null }
            .collect { position -> if (position != null) session.saveCamera(position) }
    }

    LaunchedEffect(map, cameraReady, offline, data.pickerOpen) {
        if (!cameraReady || !offline || !data.pickerOpen) return@LaunchedEffect
        snapshotFlow { latestData.cameraInsetsReady }.first { it }
        val viewport = map.awaitViewport()
        val visible = viewport.visibleBounds
        // Preserve a usable saved view, but bring the bundled image back when it is off screen.
        val overlapsOfflineMap = visible.west < OfflineBounds.east &&
            visible.east > OfflineBounds.west &&
            visible.south < OfflineBounds.north &&
            visible.north > OfflineBounds.south
        if (!overlapsOfflineMap) {
            map.fitCameraToBounds(
                OfflineBounds,
                CameraFit(cameraPadding = latestData.visibleMapPadding(viewport.size.height)),
            )
        }
    }

    LaunchedEffect(map) {
        snapshotFlow { map.cameraMoveReason }.collect { reason ->
            if (reason == CameraMoveReason.Gesture) session.autoCenterPending = false
        }
    }

    LaunchedEffect(map, cameraReady, styleLoadState, hasLocalFix, session.recenter, data.recenterRequest, data.pickerOpen, data.interactive, confirmedPin, data.directionLine) {
        if (data.directionLine.isNotEmpty()) return@LaunchedEffect
        if (data.pickerOpen) {
            centeredPin = null
            return@LaunchedEffect
        }
        if (data.recenterRequest == 0) handledPlannerRecenter = 0
        val plannerRecenter = data.recenterRequest != 0 && data.recenterRequest != handledPlannerRecenter
        // A GO transition must not cancel centering on its confirmed request origin.
        if (!cameraReady || styleLoadState != StyleLoadState.Ready || (!data.interactive && !plannerRecenter)) return@LaunchedEffect
        val request = session.recenter
        val recenterOnFix = hasLocalFix && request != 0
        // The planner confirms the origin and camera target together after a fresh measurement.
        val targetPin = if (plannerRecenter) data.pin else confirmedPin?.takeIf { it != centeredPin && !recenterOnFix }
        val centeringOnFix = recenterOnFix || (hasLocalFix && session.autoCenterPending)
        if (targetPin == null && !centeringOnFix) return@LaunchedEffect

        snapshotFlow { latestData.cameraInsetsReady }.first { it }
        val viewport = map.awaitViewport()
        val automatic = targetPin == null && request == 0
        if (automatic && savedCamera != null) delay(AUTO_CENTER_SETTLE_DELAY_MILLIS)

        val point = targetPin ?: latestLocalFix?.point ?: return@LaunchedEffect
        if (automatic && (!session.autoCenterPending || map.cameraMoveReason == CameraMoveReason.Gesture)) {
            return@LaunchedEffect
        }
        centeredPin = confirmedPin
        session.autoCenterPending = false
        val camera = map.cameraPosition
        val center = GeoPoint(camera.center.latitude, camera.center.longitude)
        if (automatic && savedCamera != null &&
            center.distanceMetersTo(point) <= maxOf(50.0, latestLocalFix?.accuracyMeters ?: 0.0)
        ) {
            return@LaunchedEffect
        }

        map.animateCamera(
            CameraUpdate(
                center = point.position(),
                zoom = if (automatic && savedCamera != null) camera.zoom else maxOf(BrowsingFocusMinZoom, camera.zoom),
                padding = latestData.visibleMapPadding(viewport.size.height),
            ),
            if (automatic) CameraAnimation.Ease { duration = AUTO_CENTER_EASE_DURATION_MILLIS.milliseconds }
            else CameraAnimation.Ease.Standard,
        )
        handledPlannerRecenter = data.recenterRequest
        if (session.recenter == request) session.recenter = 0
    }
}
