package com.example.rnd_transit_mtl.View.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.rnd_transit_mtl.data.generation.WildModeOffer
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.state.NullableTripIdSaver
import kotlinx.coroutines.Job

/** Save drafts and opening intent across recreation. Jobs and live GPS fixes belong
 * to the current composition and must never resume in a new one.
 */
internal class PlannerUiState(
    originMode: MutableState<String>,
    originPickerFromMap: MutableState<Boolean>,
    originDraftX: MutableState<Float?>,
    originDraftY: MutableState<Float?>,
    originMessage: MutableState<String?>,
    validationMessage: MutableState<String>,
    proposalJson: MutableState<String?>,
    failureName: MutableState<String?>,
    failureMessage: MutableState<String>,
    wildOfferJson: MutableState<String?>,
    requestSummary: MutableState<String>,
    pickingOrigin: MutableState<Boolean>,
    pendingOpenTripId: MutableState<TripId?>,
    pendingActionLabel: MutableState<String?>,
    pendingSummary: MutableState<String?>,
) {
    var compassGeneration by mutableStateOf(false)
    var originMode by originMode
    var liveDraft by mutableStateOf<GeoPoint?>(null)
    var originPickerFromMap by originPickerFromMap
    var originDraftX by originDraftX
    var originDraftY by originDraftY
    var originMessage by originMessage
    var validationMessage by validationMessage
    var processingAction by mutableStateOf(false)
    var generationJob by mutableStateOf<Job?>(null)
    var recenterJob by mutableStateOf<Job?>(null)
    var recenterStatus by mutableStateOf<String?>(null)
    var liveRecenterRequest by mutableStateOf(0)
    var proposalJson by proposalJson
    var failureName by failureName
    var failureMessage by failureMessage
    var wildOfferJson by wildOfferJson
    var wildSearch by mutableStateOf<WildModeOffer?>(null)
    var requestSummary by requestSummary
    var pickingOrigin by pickingOrigin
    var pendingOpenTripId by pendingOpenTripId
    var pendingActionLabel by pendingActionLabel
    var pendingSummary by pendingSummary
    var defaultOriginStatus by mutableStateOf<String?>(null)
}

/** Compose restores each field with its own saver before the UI state is assembled. */
@Composable
internal fun rememberPlannerUiState(): PlannerUiState {
    val originMode = rememberSaveable { mutableStateOf("planner") }
    val originPickerFromMap = rememberSaveable { mutableStateOf(false) }
    val originDraftX = rememberSaveable { mutableStateOf<Float?>(null) }
    val originDraftY = rememberSaveable { mutableStateOf<Float?>(null) }
    val originMessage = rememberSaveable { mutableStateOf<String?>(null) }
    val validationMessage = rememberSaveable { mutableStateOf("") }
    val proposalJson = rememberSaveable { mutableStateOf<String?>(null) }
    val failureName = rememberSaveable { mutableStateOf<String?>(null) }
    val failureMessage = rememberSaveable { mutableStateOf("") }
    val wildOfferJson = rememberSaveable { mutableStateOf<String?>(null) }
    val requestSummary = rememberSaveable { mutableStateOf("") }
    val pickingOrigin = rememberSaveable { mutableStateOf(false) }
    val pendingOpenTripId = rememberSaveable(stateSaver = NullableTripIdSaver) { mutableStateOf<TripId?>(null) }
    val pendingActionLabel = rememberSaveable { mutableStateOf<String?>(null) }
    val pendingSummary = rememberSaveable { mutableStateOf<String?>(null) }
    return remember {
        PlannerUiState(
            originMode,
            originPickerFromMap,
            originDraftX,
            originDraftY,
            originMessage,
            validationMessage,
            proposalJson,
            failureName,
            failureMessage,
            wildOfferJson,
            requestSummary,
            pickingOrigin,
            pendingOpenTripId,
            pendingActionLabel,
            pendingSummary,
        )
    }
}
