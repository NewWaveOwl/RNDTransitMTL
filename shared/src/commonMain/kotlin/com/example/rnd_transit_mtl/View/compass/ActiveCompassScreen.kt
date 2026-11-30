package com.example.rnd_transit_mtl.View.compass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.rnd_transit_mtl.View.current_trip.CurrentTripLifecycleEffect
import com.example.rnd_transit_mtl.View.current_trip.CurrentTripSimulationLoopEffect
import com.example.rnd_transit_mtl.model.trip.TripRouteGeometry
import com.example.rnd_transit_mtl.simulation.ActiveTripSimulation
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.state.trip.ActiveTripState
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.TRIP_SIMULATION_DURATION_MILLIS

/** Runs the shared debug playback from Compass without switching to Map. */
@Composable
internal fun ActiveCompassScreen(
    active: ActiveTripState,
    isDestinationActive: Boolean,
    onOpenMap: () -> Unit,
) {
    val debugMode = LocalDebugModeState.current
    val canSimulate = debugMode?.simulationEnabled == true
    val trip = active.trip
    val store = LocalTripsStore.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val simulation = remember(store, trip.id) { ActiveTripSimulation(store, trip.id) }
    var playing by remember(trip.id) { mutableStateOf(false) }
    var resumed by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    val runningAllowed = canSimulate && playing && debugMode.isModeChooserVisible == false
    LaunchedEffect(canSimulate, isDestinationActive) {
        if (!canSimulate || !isDestinationActive) playing = false
    }
    CurrentTripLifecycleEffect(simulation, lifecycle, isDestinationActive, runningAllowed) { resumed = it }
    CurrentTripSimulationLoopEffect(
        simulation = simulation,
        lifecycle = lifecycle,
        isDestinationActive = isDestinationActive,
        isAppResumed = resumed,
        hasActiveTrip = true,
        simulationRunningAllowed = runningAllowed,
    )

    val simulatedPosition = if (canSimulate) {
        val geometry = remember(trip) { TripRouteGeometry(trip) }
        val progress = maxOf(
            active.elapsedMillis.toFloat() / TRIP_SIMULATION_DURATION_MILLIS,
            active.routeProgress ?: 0f,
        )
        geometry.pointAt(progress)
    } else null
    CompassScreen(
        activeTrip = trip,
        onOpenMap = onOpenMap,
        simulatedPosition = simulatedPosition,
        simulationActionLabel = if (playing) "Pause simulation" else "Simulate trip",
        onToggleSimulation = if (canSimulate && isDestinationActive) {
            { playing = !playing }
        } else null,
    )
}
