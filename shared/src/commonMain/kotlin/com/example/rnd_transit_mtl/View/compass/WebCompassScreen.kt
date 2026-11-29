package com.example.rnd_transit_mtl.View.compass

import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.web_vector_compass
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
import com.example.rnd_transit_mtl.ViewModels.current_trip.CurrentTripLocationViewModel
import com.example.rnd_transit_mtl.ViewModels.current_trip.TripLocationAvailability
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocationJumpFilter
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.pointAlongRoute
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.state.trip.TRIP_SIMULATION_DURATION_MILLIS
import com.example.rnd_transit_mtl.ui.theme.*
import com.example.rnd_transit_mtl.layout.BrandedGo
import com.example.rnd_transit_mtl.layout.LocalBrowserPlannerActions
import kotlin.math.*

internal fun compassBearing(from: GeoPoint, to: GeoPoint): Float {
    val a = from.latitude * PI / 180
    val b = to.latitude * PI / 180
    val delta = (to.longitude - from.longitude) * PI / 180
    return ((atan2(sin(delta)*cos(b),cos(a)*sin(b)-sin(a)*cos(b)*cos(delta))*180/PI+360)%360).toFloat()
}
internal fun compassDestinationRevealed(distanceMeters: Double?): Boolean = distanceMeters != null && distanceMeters.isFinite() && distanceMeters in 0.0..250.0

internal data class WebCompassGuidance(
    val bearing: Float,
    val withinRevealDistance: Boolean,
    val sourceLabel: String,
) {
    fun proximityLabel(revealed: Boolean) = when {
        withinRevealDistance -> "You’re within 250 m"
        revealed -> "Destination revealed"
        else -> "Destination reveals within 250 m"
    }
}

internal fun webCompassGuidance(trip: Trip, position: GeoPoint?, fresh: Boolean): WebCompassGuidance {
    val distance = position?.takeIf { fresh }?.distanceMetersTo(trip.destination.point)
    val sourceLabel = when {
        position == null -> "Showing the direction from your starting point"
        !fresh -> "Showing the direction from your last known location"
        else -> "Check the map for a walkable route"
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
        val actions = LocalBrowserPlannerActions.current
        BoxWithConstraints(Modifier.fillMaxSize().background(TransitComplementary)) {
            val wide = maxWidth >= 760.dp
            if (wide) {
                Image(painterResource(Res.drawable.web_vector_compass), null,
                    Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.42f).padding(32.dp)
                        .widthIn(max = 320.dp).aspectRatio(1f).background(TransitWhite, CircleShape).padding(28.dp))
            }
            Column(Modifier.fillMaxWidth(if (wide) 0.55f else 1f).fillMaxHeight()
                .verticalScroll(rememberScrollState()).padding(if (wide) 48.dp else 24.dp),
                verticalArrangement = Arrangement.Center) {
                Text("Compass", color = TransitWhite, fontSize = 40.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                if (onReview != null) {
                    Text("Finish your trip review before starting a new trip.", color = TransitWhite)
                    Button(onClick = onReview) { Text("Continue review") }
                } else {
                    Text("Follow the arrow to a surprise destination. Its name appears within 250 m.",
                        modifier = Modifier.widthIn(max = 440.dp), color = TransitWhite, fontSize = 18.sp, lineHeight = 26.sp)
                    Spacer(Modifier.height(24.dp))
                    BrandedGo("Generate compass trip", onClick = {
                        actions.compassRequested = true
                        onOpenMap()
                    }, showLabel = true)
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = {
                        actions.compassPreferencesRequested = true
                        onOpenMap()
                    }, colors = ButtonDefaults.outlinedButtonColors(containerColor = TransitWhite, contentColor = TransitComplementary)) {
                        Text("Trip preferences")
                    }
                }
            }
        }
        return
    }
    val store = LocalTripsStore.current
    val snapshot by store.state
    val active = snapshot.activeTrip?.takeIf { it.trip.id == trip.id }
    val location = LocalPlannerLocation.current
    val simulated = LocalDebugModeState.current?.simulationEnabled == true
    val model = viewModel(key = "compass-location:${trip.id.value}") {
        CurrentTripLocationViewModel(trip,store,location?.fix,location?.jumpFilter ?: LocationJumpFilter())
    }
    val state by model.state.collectAsStateWithLifecycle()
    var requested by rememberSaveable(trip.id.value) { mutableStateOf(false) }
    CurrentTripLocationTrackingEffect(location,model,simulated,LocalNavigator.current.current == CompassScreenKey,true,active != null,requested,{ requested = true })
    val progress = active?.let { if (simulated) it.elapsedMillis.toFloat()/TRIP_SIMULATION_DURATION_MILLIS else it.routeProgress ?: 0f } ?: 0f
    val position = if (simulated) trip.pointAlongRoute(progress) else state.trustedPosition
    val fresh = simulated || state.availability == TripLocationAvailability.Available
    val guidance = webCompassGuidance(trip, position, fresh)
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
                Text("Compass mode",color = TransitWhite)
                Text(if (revealed) trip.destination.label else "Mystery destination", fontSize = if (wide) 44.sp else 36.sp,
                    lineHeight = if (wide) 50.sp else 42.sp, fontWeight = FontWeight.Bold, color = TransitWhite)
                Text(guidance.proximityLabel(revealed),color = TransitWhite,fontSize = 23.sp,lineHeight = 28.sp)
                Text("${bearing.roundToInt()}°",fontSize = 44.sp,lineHeight = 50.sp,color = TransitWhite)
                Text(guidance.sourceLabel,color = TransitWhite)
                OutlinedButton(onClick = onOpenMap,colors = ButtonDefaults.outlinedButtonColors(containerColor = TransitWhite,contentColor = TransitMain)) { Text("Back to map") }
            }
        }
        if (wide) Row(Modifier.fillMaxSize().padding(40.dp),verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { copy() }
            Box(Modifier.weight(1f),contentAlignment = Alignment.Center) { CompassDial(bearing,Modifier.widthIn(max = 400.dp).fillMaxWidth().aspectRatio(1f)) }
        } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            copy()
            CompassDial(bearing,Modifier.widthIn(max = 330.dp).fillMaxWidth().aspectRatio(1f))
        }
    }
}
