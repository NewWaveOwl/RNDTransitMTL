package com.example.rnd_transit_mtl.View.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.rnd_transit_mtl.View.current_trip.TripActionButton
import com.example.rnd_transit_mtl.data.generation.WildExploration
import com.example.rnd_transit_mtl.data.location.LOCATION_FIX_MAX_AGE_MILLIS
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.data.location.TRIP_ARRIVAL_TOLERANCE_METERS
import com.example.rnd_transit_mtl.data.location.TRIP_LOCATION_MAX_ACCURACY_METERS
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitSelected
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.wild_pine
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat

@Composable
internal fun ObserveWildModeArrival(exploration: WildExploration, onArrival: () -> Unit) {
    val location = LocalPlannerLocation.current ?: return
    val latestArrival by rememberUpdatedState(onArrival)
    val debugMode = LocalDebugModeState.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(exploration, location, debugMode, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            snapshotFlow {
                location.fix.takeIf { debugMode?.simulationEnabled != true && location.currentUpdate is LocationUpdate.Fix }
            }.first { fix ->
                val measuredAt = fix?.timestampEpochMillis ?: return@first false
                measuredAt >= exploration.startedAtMillis &&
                    Clock.System.now().toEpochMilliseconds() - measuredAt in 0L..LOCATION_FIX_MAX_AGE_MILLIS &&
                    fix.accuracyMeters <= TRIP_LOCATION_MAX_ACCURACY_METERS &&
                    fix.point.distanceMetersTo(exploration.destination) <= TRIP_ARRIVAL_TOLERANCE_METERS
            }
            latestArrival()
        }
    }
}

@Composable
internal fun WildModeLabel(fontSize: TextUnit = 24.sp) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        WildPine()
        Text(stringResource(Res.string.wild_mode), color = TransitSelected, fontSize = fontSize, fontWeight = FontWeight.Bold)
        WildPine()
    }
}

@Composable
private fun WildPine() {
    Image(
        painterResource(Res.drawable.wild_pine), contentDescription = null,
        modifier = Modifier.size(20.dp), colorFilter = ColorFilter.tint(TransitSelected),
    )
}

@Composable
internal fun WildModeRecovery(onChooseStart: () -> Unit, onExplore: (() -> Unit)?, enabled: Boolean = true) {
    TripActionButton(stringResource(Res.string.wild_choose_new_start), onChooseStart, enabled = enabled)
    if (onExplore != null) {
        Text(
            stringResource(Res.string.wild_use_compass),
            color = TransitWhite, fontSize = 14.sp,
        )
        Button(
            onClick = onExplore,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(2.dp, TransitSelected),
            colors = ButtonDefaults.buttonColors(containerColor = TransitComplementary),
        ) { WildModeLabel(14.sp) }
    }
}

@Composable
internal fun WildExplorationMap(
    exploration: WildExploration,
    onEnd: () -> Unit,
    modifier: Modifier = Modifier,
    simulatedPosition: GeoPoint?,
    simulationActionLabel: String,
    onToggleSimulation: (() -> Unit)?,
) {
    var panelHeight by remember { mutableIntStateOf(0) }
    var originFieldHeight by remember { mutableIntStateOf(0) }
    val origin = exploration.origin
    val distance = LocalDistanceFormat.current.shortDistance((simulatedPosition ?: origin.point).distanceMetersTo(exploration.destination))
    val distanceLabel = when (simulatedPosition) {
        null -> stringResource(Res.string.wild_distance_from_start, distance)
        exploration.destination -> stringResource(Res.string.wild_arrived)
        else -> stringResource(Res.string.wild_distance_remaining, distance)
    }
    Box(modifier.fillMaxSize()) {
        TransitMap(
            data = TransitMapData(
                browsing = true, sharedTripFlow = true, pin = origin.point,
                directionLine = listOf(origin.point, exploration.destination),
                userPosition = simulatedPosition,
                topInset = with(LocalDensity.current) { originFieldHeight.toDp() },
                bottomInset = with(LocalDensity.current) { panelHeight.toDp() },
                cameraInsetsReady = originFieldHeight > 0 && panelHeight > 0,
            ),
            modifier = Modifier.fillMaxSize(),
            bundledMap = { FigmaOriginMap(origin = null, enabled = false, modifier = Modifier.fillMaxSize()) },
        )
        TripLabelValueField(
            label = stringResource(Res.string.label_starting_point), value = origin.label, showLocationIcon = true,
            modifier = Modifier.align(Alignment.TopCenter).onSizeChanged { originFieldHeight = it.height }
                .padding(16.dp).widthIn(max = ProposalPanelMaxWidth),
        )
        Column(
            Modifier.align(Alignment.BottomCenter).widthIn(max = ProposalPanelMaxWidth).fillMaxWidth()
                .onSizeChanged { panelHeight = it.height }
                .background(TransitComplementary).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WildModeLabel()
            Text(distanceLabel, color = TransitWhite, fontSize = 16.sp)
            Text(stringResource(Res.string.wild_direction_only), color = TransitWhite, fontSize = 14.sp)
            if (onToggleSimulation != null) {
                ProposalButton(simulationActionLabel, primary = true, onClick = onToggleSimulation)
            }
            ProposalButton(stringResource(Res.string.wild_end_exploration), primary = false, onClick = onEnd)
        }
    }
}
