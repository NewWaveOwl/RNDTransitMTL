package com.example.rnd_transit_mtl.ui.global_ui_ellements.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.data.assets.SampleMapBounds
import com.example.rnd_transit_mtl.data.location.ForegroundPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.geo.MontrealBrowsingBounds
import com.example.rnd_transit_mtl.model.geo.MontrealCenter
import com.example.rnd_transit_mtl.model.trip.explorationWaypoints
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.tripLegColor
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.imageResource
import org.maplibre.compose.camera.CameraAnimation
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.camera.CameraMoveReason
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.layers.RasterLayer
import org.maplibre.compose.map.CameraConstraints
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.sources.rememberImageSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.util.DpPadding
import org.maplibre.compose.util.PositionQuad
import org.maplibre.compose.util.PreparedImage
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.map_sample

private val browsingBounds = with(MontrealBrowsingBounds) { BoundingBox(west, south, east, north) }
private val sampleCorners = with(SampleMapBounds) {
    PositionQuad(Position(west, north), Position(east, north), Position(east, south), Position(west, south))
}

/** MapLibre renderer for the iOS and Kotlin/JS hosts. */
@Composable
internal fun PortableTransitMap(data: TransitMapData, modifier: Modifier, isOffline: (() -> Boolean)? = null) {
    var offline by remember { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    val location = LocalPlannerLocation.current as? ForegroundPlannerLocation
    val recenter = data.recenterRequest + if (data.browsing) location?.recenterRequest ?: 0 else 0
    key(offline, attempt) {
        var slowLoad by remember { mutableStateOf(false) }
        val trip = data.trip
        val legs = trip?.legs.orEmpty()
        val bounds = remember(legs) { computeRouteBounds(legs) }
        val segments = remember(legs) { legs.flatMap { it.geometry.zipWithNext() } }
        val distances = remember(segments) { segments.map { (from, to) -> from.distanceMetersTo(to) } }
        val browsingFix = location?.fix?.takeIf { data.browsing && !data.pickerOpen && location.containsPoint(it.point) }
        val routePosition = remember(segments, data.progress) {
            data.progress?.let { positionAlongRoute(segments, distances, it) }
        }
        val position = data.userPosition ?: browsingFix?.point ?: routePosition.takeIf { data.simulatePosition }
        val travelled = remember(segments, routePosition, data.progress) {
            computeTravelledSegments(segments, distances, routePosition, data.progress)
        }
        val sampleImage = if (offline) PreparedImage.fromBitmap(imageResource(Res.drawable.map_sample)) else null
        val map = rememberMapState(
            baseStyle = if (offline) BaseStyle.Empty else BaseStyle.Uri("https://tiles.openfreemap.org/styles/liberty"),
            initialCameraPosition = CameraPosition(center = (data.pin ?: MontrealCenter).position(), zoom = 12.0),
        ) {
            if (sampleImage != null) {
                RasterLayer("montreal-offline", rememberImageSource(sampleCorners, sampleImage))
            }
            if (position != null) {
                val accuracy = data.userUncertaintyMeters ?: browsingFix?.accuracyMeters
                accuracy?.takeIf { it.isFinite() && it > 0 }?.let { AccuracyArea(position, it) }
            }
            if (legs.isNotEmpty()) {
                val route = rememberGeoJsonSource(remember(legs) { GeoJsonData.JsonString(routeGeoJson(legs)) })
                LineLayer(id = "trip-route-outline", source = route, color = const(Color.White), width = const(13.dp))
                legs.forEachIndexed { index, leg ->
                    val source = rememberGeoJsonSource(remember(leg) { GeoJsonData.JsonString(routeGeoJson(listOf(leg))) })
                    LineLayer(id = "trip-leg-$index", source = source, color = const(tripLegColor(index)), width = const(7.dp))
                }
                if (travelled.isNotEmpty()) {
                    val source = rememberGeoJsonSource(GeoJsonData.JsonString(linesGeoJson(travelled)))
                    LineLayer(id = "trip-travelled", source = source, color = const(Color.White.copy(alpha = 0.5f)), width = const(2.dp))
                }
            }
            trip?.let { TripDot("trip-start", it.origin.point, TransitMain, 7) }
            if (data.directionLine.size == 2) WildDirectionLine(data.directionLine)
        }
        val style = map.style.loadState
        LaunchedEffect(map, style, data.directionLine, data.cameraInsetsReady) {
            if (style == StyleLoadState.Ready && data.directionLine.size == 2 && data.cameraInsetsReady) {
                map.fitWildDirection(data)
            }
        }
        LaunchedEffect(map, style) {
            if (offline || style == StyleLoadState.Ready) return@LaunchedEffect
            if (style !is StyleLoadState.Failed) delay(10_000)
            if (map.style.loadState != StyleLoadState.Ready) {
                if (style is StyleLoadState.Failed || isOffline?.invoke() != false) offline = true
                else slowLoad = true
            }
        }
        // A late device fix can fulfill a recenter request. Subsequent fixes only move the marker.
        val displayedPin = data.pin.takeIf { data.centerOnPin || data.pickerOpen }
        val recenterTargetAvailable = recenter > 0 && position != null
        val defaultPositionAvailable = data.browsing && !data.pickerOpen && displayedPin == null && position != null
        LaunchedEffect(map, trip?.id, displayedPin, recenter, recenterTargetAvailable, defaultPositionAvailable, data.cameraInsetsReady, data.directionLine) {
            if (!data.cameraInsetsReady || data.directionLine.isNotEmpty()) return@LaunchedEffect
            val viewport = map.awaitViewport()
            val padding = data.visibleMapPadding(viewport.size.height)
            val target = when {
                data.browsing && data.recenterRequest > 0 -> displayedPin ?: position
                recenter > 0 && (trip == null || data.followPosition) -> position ?: displayedPin
                defaultPositionAvailable -> position
                else -> displayedPin
            }
            if (target != null) {
                map.animateCamera(CameraUpdate(center = target.position(), padding = padding), CameraAnimation.Ease.Standard)
            } else if (bounds != null) {
                val margin = minOf(24.dp, viewport.size.width / 4, (viewport.size.height - padding.top - padding.bottom) / 4)
                map.animateCameraToBounds(
                    bounds,
                    CameraFit(fitPadding = DpPadding(margin, padding.top + margin, margin, padding.bottom + margin)),
                    CameraAnimation.Ease.Standard,
                )
            }
        }
        LaunchedEffect(map, position, data.followPosition) {
            if (position != null && data.followPosition) {
                map.awaitViewport()
                map.setCameraPosition(map.cameraPosition.copy(center = position.position()))
            }
        }
        LaunchedEffect(map.cameraMoveReason, map.isCameraMoving, data.followPosition) {
            if (data.followPosition && map.isCameraMoving && map.cameraMoveReason == CameraMoveReason.Gesture) {
                data.onManualCameraMove()
            }
        }
        Box(modifier.clipToBounds()) {
            MaplibreMap(
                modifier = Modifier.fillMaxSize(),
                state = map,
                cameraConstraints = if (data.browsing) CameraConstraints {
                    boundingBox = browsingBounds
                    minZoom = 7.0
                } else CameraConstraints.Standard,
                interactions = if (!data.interactive) MapInteractions.None else MapInteractions {
                    val onPick = data.onPick
                    if (onPick != null) callbacks {
                        click {
                            onEvent { event ->
                                val coordinates = event.position
                                if (coordinates == null || coordinates.longitude !in -180.0..180.0 ||
                                    coordinates.latitude !in -90.0..90.0
                                ) ClickResult.Pass
                                else {
                                    onPick(GeoPoint(coordinates.latitude, coordinates.longitude))
                                    ClickResult.Consume
                                }
                            }
                        }
                    }
                },
                overlay = {
                    displayedPin?.let { OriginMarker(it) }
                    // Other group members on the trip (#90), as on Android.
                    data.groupMarkers.forEach { GroupMemberMarker(it) }
                    if (trip != null) {
                        val waypoints = trip.explorationWaypoints
                        if (waypoints.isEmpty()) DestinationMarker(trip.destination.point)
                        else waypoints.forEach { DestinationMarker(it.point) }
                    }
                    if (position != null && position != displayedPin) {
                        val rotation = if (data.simulatePosition && data.progress != null && trip != null) {
                            simulatedPointerRotation(segments, distances, position, data.progress, map.cameraPosition.bearing)
                        } else (location?.movementHeading?.degrees ?: 0f) - map.cameraPosition.bearing.toFloat()
                        UserPointer(position, rotation)
                    }
                },
            )
            if (!data.attributionHandledByScreen) {
                Surface(modifier = Modifier.align(Alignment.BottomStart)
                    .padding(start = 8.dp, bottom = data.bottomInset + 8.dp).padding(end = 70.dp)) {
                    Text(
                        if (offline) "© OpenStreetMap contributors · Offline map"
                        else "OpenFreeMap · © OpenMapTiles · © OpenStreetMap contributors",
                        fontSize = 9.sp,
                        modifier = Modifier.padding(4.dp),
                    )
                }
            }
            if (offline || slowLoad && style != StyleLoadState.Ready) {
                Surface(Modifier.align(Alignment.TopStart).padding(8.dp)) {
                    TextButton(onClick = { attempt++; offline = false }) {
                        Text(if (offline) "Offline map · Retry" else "Map is loading · Retry")
                    }
                }
            }
        }
    }
}
