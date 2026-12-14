package com.example.rnd_transit_mtl.View.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.rnd_transit_mtl.View.compass.CompassScreen
import com.example.rnd_transit_mtl.View.compass.LocalSetCompassControlsVisible
import com.example.rnd_transit_mtl.View.current_trip.ActiveMapContent
import com.example.rnd_transit_mtl.View.current_trip.TripLocationState
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerViewModel
import com.example.rnd_transit_mtl.data.generation.WildExploration
import com.example.rnd_transit_mtl.data.location.TRIP_LOCATION_MAX_ACCURACY_METERS
import com.example.rnd_transit_mtl.data.trips.LocalWildModeAchievement
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.navigation.AuthScreenKey
import com.example.rnd_transit_mtl.navigation.CompassScreenKey
import com.example.rnd_transit_mtl.state.trip.ActiveTripState
import com.example.rnd_transit_mtl.state.trip.TRIP_SIMULATION_DURATION_MILLIS
import com.example.rnd_transit_mtl.state.trip.TripActionResult
import com.example.rnd_transit_mtl.ui.language.displayLabel
import com.example.rnd_transit_mtl.ui.language.joinWithAnd
import com.example.rnd_transit_mtl.ui.language.stringResource
import com.example.rnd_transit_mtl.ui.language.translatedMessage
import kotlin.time.Clock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import rnd_transit_mtl.shared.generated.resources.*

/** Process browser and navigation requests independently of the visible planner panel. */
@Composable
internal fun PlannerScope.PlannerRequests(consumeRandomTripRequest: (() -> Unit)?) {
    val browserActions = com.example.rnd_transit_mtl.layout.LocalBrowserPlannerActions.current
    // Choosing another section cancels the opening intent, keeping the trip.
    LaunchedEffect(isDestinationActive) {
        if (!isDestinationActive) {
            closeProposalFlow()
            ui.pendingOpenTripId = null
            ui.pendingActionLabel = null
            ui.pendingSummary = null
        }
    }

    LaunchedEffect(consumeRandomTripRequest != null, isDestinationActive) {
        if (!isDestinationActive || consumeRandomTripRequest == null) return@LaunchedEffect
        consumeRandomTripRequest()
        val randomizedPlanner = plannerViewModel.uiState.value.copy(
            minutes = (4..12).random() * 5,
            walkingPreference = MainPlannerViewModel.walkingPreferences.random(),
        )
        performPrimaryAction(randomizedPlanner)
    }

    var handledMapRequest by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(browserActions.mapRequest, isDestinationActive) {
        if (environment.browser && isDestinationActive && browserActions.mapRequest != handledMapRequest) {
            handledMapRequest = browserActions.mapRequest
            closeProposalFlow()
            ui.validationMessage = ""
        }
    }

    LaunchedEffect(browserActions.compassSetupRequested, isDestinationActive) {
        if (environment.browser && isDestinationActive && browserActions.compassSetupRequested) {
            browserActions.compassSetupRequested = false
            when {
                preview.proposal != null && preview.proposalGuard.canStart(preview.proposal.id) -> startProposal(preview.proposal, openCompass = true)
                ui.processingAction -> ui.compassGeneration = true
                else -> environment.navigator.open(CompassScreenKey)
            }
        }
    }

    val copyRequest = environment.navigation.plannerCopyRequest
    var copiedTripToGenerate by remember { mutableStateOf<Trip?>(null) }
    LaunchedEffect(copyRequest, generationBounds, isDestinationActive) {
        if (onReturnToMap == null && copyRequest != null && isDestinationActive && generationBounds != null) {
            val saved = environment.tripsStore.findInHistory(copyRequest.first)
            environment.navigation.consumePlannerCopy()
            if (saved != null) {
                closeProposalFlow()
                plannerViewModel.copyTripPreferences(saved, environment.liveMap, keepGeographicOrigin = environment.liveMap || routeFromSampleMap)
                if (copyRequest.second) copiedTripToGenerate = saved
            }
        }
    }
    LaunchedEffect(planner, copiedTripToGenerate, isDestinationActive) {
        val saved = copiedTripToGenerate
        if (saved != null && isDestinationActive && plannerMatchesSavedTrip(planner, saved, environment.liveMap)) {
            copiedTripToGenerate = null
            performPrimaryAction()
        }
    }

}

/** Preserve the priority of full-screen states when multiple asynchronous results arrive. */
@Composable
internal fun PlannerScope.PlannerDestination() {
    val proposalScreenVisible = ui.processingAction || preview.proposal != null || preview.failure != null
    val proposalBackState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = proposalBackState,
        isBackEnabled = isDestinationActive && proposalScreenVisible && !pickingLiveOriginFromFailure,
        onBackCompleted = { closeCurrentProposalScreen() },
    )

    val proposalModifier = modifier.onPreviewKeyEvent {
        if (isDestinationActive && proposalScreenVisible && it.type == KeyEventType.KeyDown && it.key == Key.Escape) {
            closeCurrentProposalScreen()
            true
        } else {
            false
        }
    }

    val transportLabels = transportTypes
        .filter { it.id in selectedTransportIds }
        .map { it.displayLabel() }

    val restoredWildTrip = preview.wildExploration?.tripId?.let(environment.tripsStore::findCompleted)
    LaunchedEffect(restoredWildTrip?.id, isDestinationActive) {
        if (restoredWildTrip != null && latestDestinationActive) {
            plannerSession.wildExploration = null
            if (environment.tripsStore.pendingReviewTripId == restoredWildTrip.id) environment.navigation.openCompletedTrip(restoredWildTrip.id)
        }
    }

    if (preview.wildExploration != null && restoredWildTrip == null && status.activeState == null && status.pendingReviewId == null) return WildDestination(preview.wildExploration)
    if (onReturnToMap != null) return CompassDestination(onReturnToMap, transportLabels, proposalModifier)
    if (preview.failure != null && preview.proposal == null && isDestinationActive && !pickingLiveOriginFromFailure && ui.wildSearch == null) return FailureDestination(preview.failure, proposalModifier)
    if (ui.processingAction && status.activeState == null && status.pendingReviewId == null) return LoadingDestination(transportLabels, proposalModifier)
    if (preview.proposal != null) return ProposalDestination(preview.proposal, proposalModifier)
    if (status.activeState != null && ui.pendingOpenTripId == null) return ActiveDestination(status.activeState)
    if (ui.originMode != "planner" && isDestinationActive && status.activeState == null && ui.pendingOpenTripId == null) {
        OriginPicker()
        return
    }
    PlannerForm()
}

@Composable
private fun PlannerScope.WildDestination(wildExploration: WildExploration) {
    val wildAchievement = LocalWildModeAchievement.current
    fun finishExploration(simulated: Boolean) {
        if (!latestDestinationActive || plannerSession.wildExploration != wildExploration) return
        val trip = wildExploration.asTrip(boundedMinutes, planner.walkingPreference, Clock.System.now().toEpochMilliseconds(), environment.paceSpeeds?.speedFor(wildExploration.walkingPreference ?: planner.walkingPreference))
        if (environment.tripsStore.recordCompletedExploration(trip) == TripActionResult.Applied) {
            plannerSession.wildExploration = null
            if (!simulated) wildAchievement?.unlock(trip.id)
            environment.navigation.openCompletedTrip(trip.id)
        }
    }

    if (isDestinationActive && !environment.simulationEnabled) ObserveWildModeArrival(wildExploration) { finishExploration(false) }
    val end = { if (latestDestinationActive) plannerSession.wildExploration = null }
    val simulation = plannerSession.wildSimulation.takeIf { environment.simulationEnabled }
    val simulationFinished = simulation?.finished == true
    LaunchedEffect(wildExploration, simulationFinished, isDestinationActive) {
        if (simulationFinished && isDestinationActive) finishExploration(true)
    }
    val simulatedPosition = simulation?.position(wildExploration)
    val simulationActionLabel = simulation?.label ?: stringResource(Res.string.planner_simulate_trip)
    val onToggleSimulation = simulation?.let { playback ->
        { if (latestDestinationActive) playback.toggle() }
    }
    if (onReturnToMap == null) {
        WildExplorationMap(
            exploration = wildExploration,
            onEnd = end,
            modifier = modifier,
            simulatedPosition = simulatedPosition,
            simulationActionLabel = simulationActionLabel,
            onToggleSimulation = onToggleSimulation,
        )
    } else {
        CompassScreen(
            wildExploration = wildExploration,
            onOpenMap = onReturnToMap,
            onEndWildMode = end,
            modifier = modifier,
            simulatedPosition = simulatedPosition,
            simulationActionLabel = simulationActionLabel,
            onToggleSimulation = onToggleSimulation,
        )
    }
}

@Composable
private fun PlannerScope.CompassDestination(onReturnToMap: () -> Unit, transportLabels: List<String>, proposalModifier: Modifier) {
    val setControlsVisible = LocalSetCompassControlsVisible.current
    CompassScreen(
        onOpenMap = { onReturnToMap() },
        onOpenPresets = { onReturnToMap() },
        plannedMinutes = ui.wildSearch?.minutes ?: boundedMinutes,
        transportLabels = transportLabels,
        onGenerate = if (isDestinationActive) {
            {
                setControlsVisible?.invoke(false)
                performPrimaryAction()
            }
        } else null,
        searching = ui.processingAction,
        onCancelSearch = { closeCurrentProposalScreen() },
        wildWalkingPreference = ui.wildSearch?.walkingPreference,
        onChooseNewStart = onReturnToMap.takeIf { preview.failure == Trip33Failure.UnlinkedWalkingOrigin },
        onWildMode = preview.wildOffer?.let { offer -> { startWildMode(offer) } },
        searchError = preview.failure?.let {
            ui.failureMessage.ifBlank {
                when (it) {
                    Trip33Failure.NoRoute -> labels.failureNoRoute
                    Trip33Failure.UnlinkedWalkingOrigin -> labels.failureUnlinked
                    Trip33Failure.PermissionDenied -> environment.browserPermissionHint ?: labels.failurePermission
                    Trip33Failure.LocationUnavailable -> labels.failureLocation
                    Trip33Failure.SignInRequired -> labels.failureSignIn
                    Trip33Failure.ProviderUnavailable -> labels.failureProvider
                    Trip33Failure.InvalidInput -> labels.failureInvalid
                }
            }
        } ?: ui.validationMessage.takeIf { it.isNotBlank() }?.let { translatedMessage(it) },
        onSignIn = if (preview.failure == Trip33Failure.SignInRequired) {
            { closeProposalFlow(); environment.navigator.navigate(AuthScreenKey()) }
        } else null,
        modifier = proposalModifier,
    )
}

@Composable
private fun PlannerScope.FailureDestination(failure: Trip33Failure, proposalModifier: Modifier) {
    Trip33FallbackContent(
        failure = failure,
        detail = ui.failureMessage,
        requestSummary = ui.requestSummary,
        originPoint = planner.originPlace?.point,
        pickingOrigin = ui.pickingOrigin,
        enabled = !ui.processingAction,
        onChooseMap = {
            ui.pickingOrigin = true
            if (environment.liveMap) {
                ui.liveDraft = null
                ui.originMessage = null
                ui.originMode = "pick"
            } else {
                ui.failureMessage = ""
            }
        },
        onConfirmOrigin = { point ->
            plannerViewModel.setOrigin(point)
            closeProposalFlow()
        },
        onRetry = {
            closeProposalFlow()
            performPrimaryAction()
        },
        onEditSettings = { closeProposalFlow() },
        onUnavailableAction = {
            if (environment.liveMap) {
                closeProposalFlow()
                performPrimaryAction()
            } else {
                ui.failureMessage = labels.sampleAddress
            }
        },
        onCancelPicking = { closeCurrentProposalScreen() },
        onSignIn = { closeProposalFlow(); environment.navigator.navigate(AuthScreenKey()) },
        onWildMode = preview.wildOffer?.let { offer -> { startWildMode(offer) } },
        sampleLabel = if (sampleOutcome != Trip33Sample.Normal) stringResource(Res.string.sample_label, sampleOutcome.name) else null,
        modifier = proposalModifier,
    )
}

@Composable
private fun PlannerScope.LoadingDestination(transportLabels: List<String>, proposalModifier: Modifier) {
    TripLoadingContent(
        liveRecenterRequest = ui.liveRecenterRequest,
        origin = planner.origin,
        liveOrigin = ui.wildSearch?.origin ?: planner.originPlace,
        originIsManual = ui.wildSearch != null || planner.originIsManual,
        minutes = ui.wildSearch?.minutes ?: boundedMinutes,
        transportSummary = joinWithAnd(transportLabels),
        onCancel = { closeCurrentProposalScreen() },
        wildWalkingPreference = ui.wildSearch?.walkingPreference,
        modifier = proposalModifier,
    )
}

@Composable
private fun PlannerScope.ProposalDestination(proposal: Trip, proposalModifier: Modifier) {
    TripProposalContent(
        trip = proposal,
        generationError = ui.failureMessage.takeIf { preview.failure != null }?.let { translatedMessage(it) },
        scheduled = proposal.routedDurationSeconds != null,
        onRename = { name ->
            if (latestDestinationActive && !ui.processingAction && preview.proposalGuard.canStart(proposal.id) && name.isNotBlank()) {
                ui.proposalJson = Json.encodeToString(proposal.copy(title = name.trim()))
            }
        },
        onStart = {
            if (latestDestinationActive && !ui.processingAction &&
                preview.proposalGuard.canStart(proposal.id) && ui.pendingOpenTripId == null
            ) {
                startProposal(proposal, openCompass = false)
            }
        },
        onGenerateAnother = {
            performPrimaryAction()
        },
        onEditSettings = { closeProposalFlow() },
        modifier = proposalModifier,
    )
}

@Composable
private fun PlannerScope.ActiveDestination(activeState: ActiveTripState) {
    ActiveMapContent(
        trip = activeState.trip,
        progress = (
            activeState.routeProgress ?: (activeState.elapsedMillis.toFloat() / TRIP_SIMULATION_DURATION_MILLIS)
        ).coerceIn(0f, 1f),
        actionsEnabled = isDestinationActive && !ui.processingAction,
        mainOverview = true,
        onResume = { performPrimaryAction() },
        onFinish = {},
        onConfirmCancel = { _ -> },
        simulationEnabled = environment.simulationEnabled,
        userPosition = if (environment.simulationEnabled) null else environment.location?.fix?.point,
        onRequestLocation = { environment.location?.request() },
        locationState = when {
            environment.simulationEnabled -> TripLocationState.Sample
            environment.webPlatform && environment.location?.fix?.accuracyMeters?.let {
                it > TRIP_LOCATION_MAX_ACCURACY_METERS
            } == true -> TripLocationState.LowAccuracy
            environment.location?.fix != null -> TripLocationState.Live
            else -> TripLocationState.NotTracking
        },
        modifier = modifier,
    )
}
