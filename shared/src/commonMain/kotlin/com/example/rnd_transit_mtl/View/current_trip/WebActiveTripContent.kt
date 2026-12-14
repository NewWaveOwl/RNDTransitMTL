/*
 * Main author(s): Artiom (86%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.current_trip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlin.math.roundToInt
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.View.main.FigmaRecenterButton
import com.example.rnd_transit_mtl.model.trip.*
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.theme.*
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.language.displayLabel
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat

@Composable
internal fun WebActiveTripContent(trip: Trip, progress: Float, retainedMapProgress: Float, enabled: Boolean,onFinish: () -> Unit,
    onCancel: (Boolean) -> Unit,overview: Boolean,onResume: () -> Unit,onInfo: () -> Unit,
    simulation: Boolean, position: GeoPoint?, onLocation: () -> Unit,
    message: String?, modifier: Modifier, positionAvailable: Boolean, userUncertaintyMeters: Double?,
    positionLabel: String?, mapHeader: @Composable () -> Unit) {
    var recenter by rememberSaveable(trip.id.value) { mutableStateOf(0) }
    val completed = progress >= 1f
    var cancel by rememberSaveable(trip.id.value, completed) { mutableStateOf(false) }
    var finish by rememberSaveable(trip.id.value, completed) { mutableStateOf(false) }
    var followPosition by rememberSaveable(trip.id.value) { mutableStateOf(false) }
    Column(modifier.fillMaxSize().background(TransitWhite)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            ActiveMapSurface(
                liveMap = LocalTransitMap.current != null, trip = trip, retainedMapProgress = retainedMapProgress,
                positionAvailable = positionAvailable, renderedUserPosition = position,
                userUncertaintyMeters = userUncertaintyMeters, simulationEnabled = simulation,
                recenterRequest = recenter, followPosition = followPosition,
                mapInteractive = enabled && (completed || (!cancel && !finish)), topInset = 0.dp, bottomInset = 0.dp,
                onManualCameraMove = { followPosition = false }, cameraInsetsReady = true,
            )
            Column(Modifier.align(Alignment.TopStart).widthIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                mapHeader()
            }
            FigmaRecenterButton(enabled && (positionAvailable || !simulation), {
                followPosition = true
                recenter++
                if (!simulation) onLocation()
            }, Modifier.align(Alignment.BottomEnd).padding(16.dp), description = stringResource(Res.string.recenter_on_position))
        }
        Column(Modifier.fillMaxWidth().heightIn(max = 330.dp)) {
            BoxWithConstraints(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp)) {
                val wide = maxWidth >= 800.dp
                val summary: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(Res.string.web_your_trip),color = TransitMain,fontWeight = FontWeight.Bold)
                        Text(trip.title,fontSize = 32.sp,lineHeight = 38.sp,fontWeight = FontWeight.Bold)
                        Text(stringResource(Res.string.web_trip_summary, trip.plannedMinutes, LocalDistanceFormat.current.distance(trip.distanceKm), trip.selectedTransports.map { it.displayLabel() }.joinToString(" + ")))
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(Res.string.web_travel_time), fontSize = 14.sp)
                                Text(stringResource(Res.string.duration_min, trip.routedDurationSeconds?.let { ((it + 59) / 60).toInt() } ?: trip.plannedMinutes), fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(Res.string.stat_distance), fontSize = 14.sp)
                                Text(LocalDistanceFormat.current.distance(trip.distanceKm), fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(listOfNotNull("${(progress * 100).toInt()}%", stringResource(Res.string.proposal_sample_trip).takeIf { simulation }, positionLabel)
                            .joinToString(" · "), fontSize = 12.sp)
                        LinearProgressIndicator(progress = { progress },color = TransitMain,trackColor = TransitSelected.copy(alpha = 0.3f),modifier = Modifier.fillMaxWidth())
                    }
                }
                val itinerary: @Composable () -> Unit = {
                    Column(Modifier.padding(start = if(wide) 24.dp else 0.dp),verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(trip.origin.label,fontWeight = FontWeight.Bold)
                        com.example.rnd_transit_mtl.View.main.TripRouteLegs(trip, TransitComplementary)
                        Text(trip.destination.label,fontWeight = FontWeight.Bold)
                        message?.let { Text(it,color = MaterialTheme.colorScheme.error) }
                    }
                }
                if(wide) Row { Box(Modifier.weight(1f)) { summary() }; Box(Modifier.weight(1f)) { itinerary() } }
                else Column(verticalArrangement = Arrangement.spacedBy(20.dp)) { summary(); itinerary() }
            }
            FlowRow(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (overview) Button(onClick = onResume, enabled = enabled) { Text(stringResource(Res.string.planner_resume_trip)) }
                else {
                    OutlinedButton(onClick = onInfo, enabled = enabled) { Text(stringResource(Res.string.trip_information)) }
                    if (simulation || trip.journey?.kind == TripJourneyKind.Return || completed) {
                        Button(onClick = { if (completed) onFinish() else finish = true }, enabled = enabled) {
                            Text(stringResource(if (completed) Res.string.web_review_trip else Res.string.trip_finish))
                        }
                    }
                    if (!completed) {
                        OutlinedButton(onClick = { cancel = true }, enabled = enabled) { Text(stringResource(Res.string.web_cancel_trip)) }
                    }
                }
            }
        }
    }
    if (cancel && !completed) CancelTripConfirmationDialog(
        tripTitle = trip.title,
        alwaysSaveCancellation = com.example.rnd_transit_mtl.data.trips.LocalCloudTrips.current != null,
        actionsEnabled = enabled,
        onConfirmCancel = { cancel = false; onCancel(it) },
        onDismiss = { cancel = false },
    )
    if (finish && !completed) FinishTripConfirmationDialog(isReturnTrip = trip.journey?.kind == TripJourneyKind.Return,actionsEnabled = enabled,onConfirmFinish = { finish = false; onFinish() },onDismiss = { finish = false })
}
