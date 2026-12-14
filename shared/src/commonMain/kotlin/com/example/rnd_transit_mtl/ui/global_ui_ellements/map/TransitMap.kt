/*
 * Main author(s): Artiom (88%)
 * AI-generated: ~55% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~10% of the lines
 */

package com.example.rnd_transit_mtl.ui.global_ui_ellements.map

import com.example.rnd_transit_mtl.model.group.GroupMapMarker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.trip.Trip

internal data class TransitMapData(
    val trip: Trip? = null,
    val progress: Float? = null,
    val userPosition: GeoPoint? = null,
    val userUncertaintyMeters: Double? = null,
    val simulatePosition: Boolean = true,
    val recenterRequest: Int = 0,
    val interactive: Boolean = true,
    val topInset: Dp = 0.dp,
    val bottomInset: Dp = 0.dp,
    val sharedTripFlow: Boolean = false,
    val cameraInsetsReady: Boolean = true,
    val browsing: Boolean = false,
    val pickerOpen: Boolean = false,
    val pin: GeoPoint? = null,
    val centerOnPin: Boolean = true,
    val directionLine: List<GeoPoint> = emptyList(),
    val onPick: ((GeoPoint) -> Unit)? = null,
    val followPosition: Boolean = false,
    val onManualCameraMove: () -> Unit = {},
    /** Other group members on the trip (#90); empty for a solo trip. */
    val groupMarkers: List<GroupMapMarker> = emptyList(),
)

internal val LocalTransitMap = staticCompositionLocalOf<(@Composable (TransitMapData, Modifier) -> Unit)?> {
    null
}

// Android hosts the shared map outside navigation so tab transitions never move its surface.
internal val LocalSharedTransitMapHost = staticCompositionLocalOf<(@Composable (Modifier, Boolean) -> Unit)?> { null }

@Composable
internal fun TransitMap(
    data: TransitMapData,
    modifier: Modifier,
    bundledMap: @Composable () -> Unit
) {
    val renderer = LocalTransitMap.current
    if (renderer == null) bundledMap() else renderer(data, modifier)
}
