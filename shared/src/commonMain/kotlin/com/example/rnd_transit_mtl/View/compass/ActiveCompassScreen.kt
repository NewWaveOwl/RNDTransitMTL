/*
 * Main author(s): Artiom (96%)
 * AI-generated: [to confirm]
 */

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
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.layout.LocalBrowserPlatform
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.trip.TripRouteGeometry
import com.example.rnd_transit_mtl.simulation.ActiveTripSimulation
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.state.trip.ActiveTripState
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.TRIP_SIMULATION_DURATION_MILLIS
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

/** Runs the shared debug playback from Compass without switching to Map. */
@Composable
internal fun ActiveCompassScreen(
    active: ActiveTripState,
    isDestinationActive: Boolean,
    onOpenMap: () -> Unit,
) {
    val playback = rememberCompassSimulation(active, isDestinationActive)
    val location = LocalPlannerLocation.current
    val browser = LocalBrowserPlatform.current
    val usesLiveLocation = playback == null
    LaunchedEffect(browser, isDestinationActive, usesLiveLocation, location) {
        if (browser && isDestinationActive && usesLiveLocation && location?.currentUpdate == null) {
            location?.request()
        }
    }
    CompassScreen(
        activeTrip = active.trip,
        onOpenMap = onOpenMap,
        simulatedPosition = playback?.position,
        simulationActionLabel = playback?.actionLabel ?: stringResource(Res.string.compass_simulate_trip),
        onToggleSimulation = playback?.onToggle,
    )
}

internal class CompassSimulation(
    val position: GeoPoint,
    val actionLabel: String,
    val onToggle: (() -> Unit)?,
)

@Composable
internal fun rememberCompassSimulation(
    active: ActiveTripState,
    isDestinationActive: Boolean,
): CompassSimulation? {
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

    if (!canSimulate) return null
    val geometry = remember(trip) { TripRouteGeometry(trip) }
    val progress = maxOf(
        active.elapsedMillis.toFloat() / TRIP_SIMULATION_DURATION_MILLIS,
        active.routeProgress ?: 0f,
    )
    return CompassSimulation(
        position = geometry.pointAt(progress),
        actionLabel = stringResource(if (playing) Res.string.compass_pause_simulation else Res.string.compass_simulate_trip),
        onToggle = if (isDestinationActive) ({ playing = !playing }) else null,
    )
}
