package com.example.rnd_transit_mtl.View.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerState
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerViewModel
import com.example.rnd_transit_mtl.data.generation.LocalBackendTripGenerator
import com.example.rnd_transit_mtl.data.generation.TripGenerationBounds
import com.example.rnd_transit_mtl.data.generation.WildExploration
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import kotlinx.serialization.json.Json

/** Keeps the same draft and recent destinations across the Map and Compass tabs. */
internal class MainPlannerSession(
    val viewModel: MainPlannerViewModel,
    recentDestinations: MutableState<List<String>>,
    private val savedExploration: MutableState<String?>,
) {
    var previousDestinations by recentDestinations
    var generationBounds by mutableStateOf<TripGenerationBounds?>(null)
    var wildExploration: WildExploration?
        get() = savedExploration.value?.let { Json.decodeFromString<WildExploration>(it) }
        set(value) { savedExploration.value = value?.let { Json.encodeToString(it) } }
}

@Composable
internal fun rememberMainPlannerSession(): MainPlannerSession {
    val liveMap = LocalTransitMap.current != null
    val browserSampleMap = LocalBrowserLayout.current && LocalBackendTripGenerator.current != null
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
        MainPlannerViewModel(
            initialState = runCatching { Json.decodeFromString<MainPlannerState>(savedDraft) }
                .getOrDefault(MainPlannerState()),
        )
    }
    LaunchedEffect(model) {
        model.uiState.collect { savedDraft = Json.encodeToString(it) }
    }
    val destinations = rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    val exploration = rememberSaveable { mutableStateOf<String?>(null) }
    return remember(model, destinations, exploration) { MainPlannerSession(model, destinations, exploration) }
}
