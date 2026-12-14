/*
 * Main author(s): Artiom (99%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rnd_transit_mtl.ViewModels.main.DEFAULT_ROUTE_SHAPE
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerState
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerViewModel
import com.example.rnd_transit_mtl.data.generation.LocalBackendTripGenerator
import com.example.rnd_transit_mtl.data.generation.TripGenerationBounds
import com.example.rnd_transit_mtl.data.generation.WildExploration
import com.example.rnd_transit_mtl.layout.LocalBrowserPlatform
import com.example.rnd_transit_mtl.simulation.WildModeSimulation
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.russhwolf.settings.Settings
import kotlinx.serialization.json.Json

private const val ROUTE_SHAPE_KEY = "planner.routeShape"

/** Keeps the same draft and recent destinations across the Map and Compass tabs. */
internal class MainPlannerSession(
    val viewModel: MainPlannerViewModel,
    recentDestinations: MutableState<List<String>>,
    private val savedExploration: MutableState<String?>,
) {
    var previousDestinations by recentDestinations
    var generationBounds by mutableStateOf<TripGenerationBounds?>(null)
    var wildSimulation by mutableStateOf(WildModeSimulation())
        private set
    var wildExploration: WildExploration?
        get() = savedExploration.value?.let { Json.decodeFromString<WildExploration>(it) }
        set(value) {
            savedExploration.value = value?.let { Json.encodeToString(it.withTripId()) }
            wildSimulation = WildModeSimulation()
        }

    init {
        // Explorations saved by the older app did not have a trip ID yet.
        wildExploration?.takeIf { it.tripId == null }?.let { wildExploration = it }
    }
}

@Composable
internal fun rememberMainPlannerSession(isExplorationVisible: Boolean = true): MainPlannerSession {
    val liveMap = LocalTransitMap.current != null
    val browserSampleMap = LocalBrowserPlatform.current && LocalBackendTripGenerator.current != null
    var savedDraft by rememberSaveable {
        val defaults = MainPlannerState()
        val origin = when {
            liveMap -> null
            browserSampleMap -> defaults.origin?.copy(label = "Montréal")
            else -> defaults.origin
        }
        mutableStateOf(Json.encodeToString(defaults.copy(origin = origin)))
    }
    val model = viewModel<MainPlannerViewModel> {
        val settings = Settings()
        val restored = runCatching { Json.decodeFromString<MainPlannerState>(savedDraft) }
            .getOrDefault(MainPlannerState())
        MainPlannerViewModel(
            initialState = restored.copy(routeShape = settings.getInt(ROUTE_SHAPE_KEY, DEFAULT_ROUTE_SHAPE)),
            onRouteShapeChanged = { settings.putInt(ROUTE_SHAPE_KEY, it) },
        )
    }
    LaunchedEffect(model) {
        model.uiState.collect { savedDraft = Json.encodeToString(it) }
    }
    val destinations = rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    val exploration = rememberSaveable { mutableStateOf<String?>(null) }
    val session = remember(model, destinations, exploration) { MainPlannerSession(model, destinations, exploration) }
    val debugMode = LocalDebugModeState.current
    val simulationEnabled = debugMode?.simulationEnabled == true
    val simulation = session.wildSimulation
    val play = simulationEnabled && debugMode.isModeChooserVisible == false &&
        isExplorationVisible && exploration.value != null && simulation.isPlaying
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(simulation, simulationEnabled, play, lifecycle) {
        if (!simulationEnabled) simulation.pause()
        if (play) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (simulation.isPlaying) simulation.play()
        }
    }
    return session
}
