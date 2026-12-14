/*
 * Main author(s): Artiom (67%), Jimmy (20%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.compass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rnd_transit_mtl.View.current_trip.CurrentTripLocationTrackingEffect
import com.example.rnd_transit_mtl.ViewModels.compass.CompassState
import com.example.rnd_transit_mtl.ViewModels.compass.compassFreshnessTicks
import com.example.rnd_transit_mtl.ViewModels.compass.freshDegrees
import com.example.rnd_transit_mtl.ViewModels.current_trip.CurrentTripLocationViewModel
import com.example.rnd_transit_mtl.ViewModels.current_trip.TripLocationAvailability
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocationJumpFilter
import com.example.rnd_transit_mtl.data.location.TRIP_ARRIVAL_TOLERANCE_METERS
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.geo.normalizeBearing
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.ui.theme.*
import com.example.rnd_transit_mtl.layout.LocalBrowserPlannerActions
import kotlinx.coroutines.flow.combine
import kotlin.math.*
import org.jetbrains.compose.resources.StringResource
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat
import kotlin.time.Clock

internal fun compassBearing(from: GeoPoint, to: GeoPoint): Float {
    val a = from.latitude * PI / 180
    val b = to.latitude * PI / 180
    val delta = (to.longitude - from.longitude) * PI / 180
    return ((atan2(sin(delta)*cos(b),cos(a)*sin(b)-sin(a)*cos(b)*cos(delta))*180/PI+360)%360).toFloat()
}
/** The destination is revealed within this straight-line distance. */
internal const val COMPASS_REVEAL_DISTANCE_METERS = 250.0

internal fun compassDestinationRevealed(distanceMeters: Double?): Boolean = distanceMeters != null && distanceMeters.isFinite() && distanceMeters in 0.0..COMPASS_REVEAL_DISTANCE_METERS

internal data class WebCompassGuidance(
    val bearing: Float,
    val withinRevealDistance: Boolean,
    val sourceLabel: StringResource,
) {
    fun proximityLabel(revealed: Boolean) = when {
        withinRevealDistance -> Res.string.compass_within_reveal
        revealed -> Res.string.compass_revealed
        else -> Res.string.compass_reveals_within
    }
}

internal fun webCompassGuidance(trip: Trip, position: GeoPoint?, fresh: Boolean): WebCompassGuidance {
    val distance = position?.takeIf { fresh }?.distanceMetersTo(trip.destination.point)
    val sourceLabel = when {
        position == null -> Res.string.compass_from_start
        !fresh -> Res.string.compass_from_last_known
        else -> Res.string.compass_check_map
    }
    return WebCompassGuidance(
        compassBearing(position ?: trip.origin.point, trip.destination.point),
        compassDestinationRevealed(distance),
        sourceLabel,
    )
}

@Composable
internal fun WebCompassScreen(trip: Trip?, onReview: (() -> Unit)?, onOpenMap: () -> Unit) {
    if (trip == null) {
        Column(
            Modifier.fillMaxSize().background(TransitComplementary)
                .verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(Res.string.title_compass), color = TransitWhite, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            if (LocalShowCompassArrivalDial.current) {
                CompassDial(null, Modifier.widthIn(max = 330.dp).fillMaxWidth().aspectRatio(1f))
            }
            if (onReview != null) {
                Text(stringResource(Res.string.compass_finish_review), color = TransitWhite)
                Button(onClick = onReview) { Text(stringResource(Res.string.compass_continue_review)) }
            }
        }
        return
    }
    val store = LocalTripsStore.current
    val snapshot by store.state
    val active = snapshot.activeTrip?.takeIf { it.trip.id == trip.id }
    val location = LocalPlannerLocation.current
    val isDestinationActive = LocalNavigator.current.current == CompassScreenKey
    val playback = active?.let { rememberCompassSimulation(it, isDestinationActive) }
    val simulated = playback != null
    val model = viewModel(key = "compass-location:${trip.id.value}") {
        CurrentTripLocationViewModel(trip,store,location?.fix,location?.jumpFilter ?: LocationJumpFilter())
    }
    val state by model.state.collectAsStateWithLifecycle()
    var requested by rememberSaveable(trip.id.value) { mutableStateOf(false) }
    CurrentTripLocationTrackingEffect(location,model,simulated,isDestinationActive,true,active != null,requested,{ requested = true })
    val position = playback?.position ?: state.trustedPosition
    val fresh = simulated || state.availability == TripLocationAvailability.Available
    val guidance = webCompassGuidance(trip, position, fresh)
    val distance = position?.takeIf { fresh }?.distanceMetersTo(trip.destination.point)
    val headings = LocalCompassHeadings.current
    val freshHeadings = remember(headings) {
        combine(headings, compassFreshnessTicks()) { heading, _ ->
            heading.freshDegrees(Clock.System.now().toEpochMilliseconds())
        }
    }
    val heading by freshHeadings.collectAsStateWithLifecycle(initialValue = null)
    val northUp = heading == null
    val dialDirection = normalizeBearing(guidance.bearing - (heading ?: 0.0)).toFloat()
    ReportCompassFeedbackState(when {
        distance == null -> CompassState.WaitingForLocation
        distance <= TRIP_ARRIVAL_TOLERANCE_METERS -> CompassState.Arrived(distance)
        else -> CompassState.Direction(distance, dialDirection, northUp = northUp)
    })
    val browserActions = LocalBrowserPlannerActions.current
    val revealed = guidance.withinRevealDistance || trip.id.value in browserActions.revealedTripIds
    LaunchedEffect(trip.id, guidance.withinRevealDistance) {
        if (guidance.withinRevealDistance) browserActions.revealedTripIds += trip.id.value
    }
    val bearing = guidance.bearing
    BoxWithConstraints(Modifier.fillMaxSize().background(TransitMain)) {
        val wide = maxWidth >= 800.dp
        val copy: @Composable () -> Unit = {
            Column(Modifier.padding(16.dp).then(if (wide) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                verticalArrangement = Arrangement.spacedBy(26.dp)) {
                Text(trip.title, color = TransitWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(if (revealed) trip.destination.label else stringResource(Res.string.compass_mystery_destination), fontSize = if (wide) 44.sp else 36.sp,
                    lineHeight = if (wide) 50.sp else 42.sp, fontWeight = FontWeight.Bold, color = TransitWhite)
                Text(stringResource(guidance.proximityLabel(revealed), LocalDistanceFormat.current.shortDistance(COMPASS_REVEAL_DISTANCE_METERS)),color = TransitWhite,fontSize = 23.sp,lineHeight = 28.sp)
                Text("${bearing.roundToInt()}°",fontSize = 44.sp,lineHeight = 50.sp,color = TransitWhite)
                val sourceLabel = if (!simulated && state.availability == TripLocationAvailability.LowAccuracy) {
                    stringResource(Res.string.location_approximate_low)
                } else stringResource(guidance.sourceLabel)
                Text(sourceLabel, color = TransitWhite)
                BrowserCompassPermissionButton(visible = northUp)
                playback?.onToggle?.let { toggle ->
                    Button(onClick = toggle) { Text(playback.actionLabel) }
                }
                OutlinedButton(onClick = onOpenMap,colors = ButtonDefaults.outlinedButtonColors(containerColor = TransitWhite,contentColor = TransitMain)) { Text(stringResource(Res.string.compass_back_to_map)) }
            }
        }
        if (wide) Row(Modifier.fillMaxSize().padding(40.dp),verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { copy() }
            Box(Modifier.weight(1f),contentAlignment = Alignment.Center) {
                CompassDial(dialDirection, Modifier.widthIn(max = 400.dp).fillMaxWidth().aspectRatio(1f), northUp = northUp)
            }
        } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            copy()
            CompassDial(dialDirection, Modifier.widthIn(max = 330.dp).fillMaxWidth().aspectRatio(1f), northUp = northUp)
        }
    }
}
