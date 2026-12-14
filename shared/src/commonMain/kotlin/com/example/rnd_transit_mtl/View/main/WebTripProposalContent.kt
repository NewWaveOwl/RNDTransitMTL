/*
 * Main author(s): Artiom (88%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.DockedTripSheet
import com.example.rnd_transit_mtl.ui.theme.*
import kotlin.math.roundToInt
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat

@Composable
internal fun WebTripProposalContent(
    trip: Trip,
    scheduled: Boolean,
    nowMillis: Long,
    onRename: ((String) -> Unit)?,
    onStart: () -> Unit,
    onAnother: () -> Unit,
    onEdit: () -> Unit,
    error: String?,
    modifier: Modifier,
) {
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
                description = stringResource(Res.string.proposal_recenter))
        }
        key(trip.id.value) {
            DockedTripSheet(
                description = stringResource(Res.string.proposal_panel),
                modifier = Modifier.heightIn(max = 330.dp),
                contentPadding = PaddingValues(horizontal = 24.dp),
                handleColor = TransitComplementary,
            ) { scroll ->
                val textTripName = stringResource(Res.string.proposal_trip_name)
                OutlinedTextField(
                    value = name,
                    onValueChange = { value ->
                        name = value.replace('\n', ' ').replace('\r', ' ')
                        if (name.isNotBlank()) onRename?.invoke(name.trim())
                    },
                    readOnly = onRename == null,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth()
                        .semantics { contentDescription = textTripName }
                        .onFocusChanged { if (!it.isFocused && name.isBlank()) name = trip.title },
                    textStyle = LocalTextStyle.current.copy(
                        fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    stringResource(Res.string.proposal_minutes_dot_distance, resolveProposalDurationMinutes(trip, scheduled), LocalDistanceFormat.current.distance(trip.distanceKm)),
                    Modifier.padding(top = 8.dp),
                )
                Column(
                    Modifier.weight(1f, fill = false).fillMaxWidth()
                        .verticalScroll(scroll).padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(if (trip.routedDurationSeconds == null) Res.string.proposal_sample_route else Res.string.proposal_generated_route))
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Text(trip.origin.label, fontWeight = FontWeight.Bold)
                    TripPreviewRouteLegs(trip, TransitComplementary, nowMillis)
                    Text(trip.destination.label, fontWeight = FontWeight.Bold)
                }
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onAnother) { Text(stringResource(Res.string.proposal_generate_another)) }
                    OutlinedButton(onClick = onEdit) { Text(stringResource(Res.string.proposal_edit_settings)) }
                }

                Button(onClick = onStart, modifier = Modifier.padding(vertical = 6.dp)) { Text(stringResource(Res.string.proposal_start_trip)) }
            }
        }
    }
}
