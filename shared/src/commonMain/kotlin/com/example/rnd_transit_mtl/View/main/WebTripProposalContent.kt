package com.example.rnd_transit_mtl.View.main
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.View.current_trip.ActiveMapSurface
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.theme.*
import kotlin.math.roundToInt

@Composable
internal fun WebTripProposalContent(trip: Trip,scheduled: Boolean,nowMillis: Long,onRename: ((String) -> Unit)?,
    onStart: () -> Unit,onAnother: () -> Unit,onEdit: () -> Unit,error: String?,modifier: Modifier) {
    var name by rememberSaveable(trip.id.value) { mutableStateOf(trip.title) }
    var recenter by rememberSaveable(trip.id.value) { mutableStateOf(0) }
    Column(modifier.fillMaxSize().background(TransitWhite)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            ActiveMapSurface(
                liveMap = LocalTransitMap.current != null, trip = trip, retainedMapProgress = 0f,
                positionAvailable = true, renderedUserPosition = null, userUncertaintyMeters = null,
                simulationEnabled = true, recenterRequest = recenter, followPosition = false,
                mapInteractive = true, topInset = 0.dp, bottomInset = 0.dp,
                onManualCameraMove = {}, cameraInsetsReady = true,
            )
            FigmaRecenterButton(true, { recenter++ }, Modifier.align(Alignment.BottomEnd).padding(16.dp),
                description = "Recenter on route preview")
        }
        Column(Modifier.fillMaxWidth().heightIn(max = 330.dp)) {
            BoxWithConstraints(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp)) {
                val wide = maxWidth >= 800.dp
                val summary: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Your trip",color = TransitMain,fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = name,
                            onValueChange = { value ->
                                name = value.replace('\n', ' ').replace('\r', ' ')
                                if (name.isNotBlank()) onRename?.invoke(name.trim())
                            },
                            readOnly = onRename == null,
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            modifier = Modifier.fillMaxWidth()
                                .semantics { contentDescription = "Trip name" }
                                .onFocusChanged { if (!it.isFocused && name.isBlank()) name = trip.title },
                            textStyle = LocalTextStyle.current.copy(
                                fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text("${resolveProposalDurationMinutes(trip, scheduled)} min · ${(trip.distanceKm * 10).roundToInt() / 10.0} km")
                        Text(if(trip.routedDurationSeconds == null) "Sample route · straight-line preview" else "Generated route")
                        error?.let { Text(it,color = MaterialTheme.colorScheme.error) }
                    }
                }
                val itinerary: @Composable () -> Unit = {
                    Column(Modifier.padding(start = if(wide) 24.dp else 0.dp),verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(trip.origin.label,fontWeight = FontWeight.Bold)
                        TripRouteLegs(trip, TransitComplementary, nowMillis)
                        Text(trip.destination.label,fontWeight = FontWeight.Bold)
                    }
                }
                if(wide) Row { Box(Modifier.weight(1f)) { summary() }; Box(Modifier.weight(1f)) { itinerary() } }
                else Column(verticalArrangement = Arrangement.spacedBy(20.dp)) { summary(); itinerary() }
            }
            FlowRow(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onStart) { Text("Start Trip") }
                OutlinedButton(onClick = onAnother) { Text("Generate another") }
                OutlinedButton(onClick = onEdit) { Text("Edit settings") }
            }
        }
    }
}
