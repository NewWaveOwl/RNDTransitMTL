/*
 * Main author(s): Artiom (76%), Caio (23%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (live group trips #122; OTP routing #75), ~13% of the lines
 */

package com.example.rnd_transit_mtl.View.current_trip

import com.example.rnd_transit_mtl.data.preferences.LocalPaceSpeeds
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.rnd_transit_mtl.ViewModels.current_trip.CurrentTripLocationViewModel
import com.example.rnd_transit_mtl.ViewModels.current_trip.ReturnPhase
import com.example.rnd_transit_mtl.ViewModels.current_trip.ReturnTransportCatalogue
import com.example.rnd_transit_mtl.ViewModels.current_trip.ReturnTripViewModel
import com.example.rnd_transit_mtl.ViewModels.current_trip.liveGroupSection
import com.example.rnd_transit_mtl.ViewModels.together.LocalGroupLocations
import com.example.rnd_transit_mtl.ViewModels.together.SharingStatus
import com.example.rnd_transit_mtl.model.group.groupMapMarkers
import androidx.compose.runtime.produceState
import kotlin.time.Clock
import kotlinx.coroutines.delay
import com.example.rnd_transit_mtl.ViewModels.together.LocalTogetherViewModel
import com.example.rnd_transit_mtl.ViewModels.together.PlannerGroupGate
import com.example.rnd_transit_mtl.ViewModels.together.plannerGroupGate
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.authentication.LocalAccountSession
import com.example.rnd_transit_mtl.data.generation.LocalBackendTripGenerator
import com.example.rnd_transit_mtl.data.generation.TripGenerationResult
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocationJumpFilter
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripJourneyKind
import com.example.rnd_transit_mtl.navigation.HistoryScreenKey
import com.example.rnd_transit_mtl.navigation.LocalTripNavigation
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.simulation.ActiveTripSimulation
import com.example.rnd_transit_mtl.simulation.GROUP_TRIP_PLAYBACK_MILLIS
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.data.trips.LocalCloudTrips
import com.example.rnd_transit_mtl.data.trips.suggestTripName
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.TRIP_SIMULATION_DURATION_MILLIS
import com.example.rnd_transit_mtl.state.trip.TripActionResult
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.language.translatedMessage

// Layout settings — delegated to CurrentTripContent, TripReturnFlowContent, BackAtStartContent, and CurrentTripUnavailableContent.
// Timing settings — how often other members' markers are rechecked for staleness, in milliseconds.
private const val GROUP_MARKER_REFRESH_MILLIS = 5_000L

/**
 * Coordinates one active or completed trip, with playback only after an explicit debug choice.
 *
 * [trip] supplies the navigation ID used to resolve the authoritative record from [LocalTripsStore].
 * It is never used to reconstruct missing state or restart a completed trip.
 *
 * @param trip Navigation parameter identifying the trip to track or display.
 * @param isDestinationActive True only for the current navigation entry, including while outgoing entries stay composed.
 * @param onReviewRequested Synchronously navigates to or focuses the review destination, returning true once handled.
 * @param onLeave Navigates away after pausing without cancelling the trip.
 * @param onReturnToPlanner Handles successful cancellation or missing-trip recovery.
 * @param modifier Parent layout constraints.
 */
@Composable
fun CurrentTripScreen(
    trip: Trip,
    isDestinationActive: Boolean,
    onReviewRequested: (tripId: TripId) -> Boolean,
    onLeave: () -> Unit,
    onReturnToPlanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tripsStore = LocalTripsStore.current
    val navigation = LocalTripNavigation.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val uriHandler = LocalUriHandler.current
    val debugMode = LocalDebugModeState.current
    val simulationEnabled = debugMode?.simulationEnabled == true
    val simulationRunningAllowed = simulationEnabled && !debugMode.isModeChooserVisible
    val location = LocalPlannerLocation.current
    val locationModel = viewModel(key = "trip-location:${trip.id.value}") {
        CurrentTripLocationViewModel(
            trip = trip,
            tripsStore = tripsStore,
            initialFix = location?.fix.takeUnless { simulationEnabled },
            jumpFilter = location?.jumpFilter ?: LocationJumpFilter(),
        )
    }
    val locationState by locationModel.state.collectAsStateWithLifecycle()
    var locationRequested by rememberSaveable(trip.id.value) { mutableStateOf(false) }

    val currentState by tripsStore.state
    val textReturnNotConfigured = stringResource(Res.string.msg_return_not_configured)
    val textGroupNoReturn = stringResource(Res.string.msg_group_no_return)
    val textHostOnlyReturn = stringResource(Res.string.msg_host_only_return)
    val textCompletedGone = stringResource(Res.string.msg_completed_gone)
    val textRemovedBeforeReview = stringResource(Res.string.msg_removed_before_review)
    val textReviewNotAcknowledged = stringResource(Res.string.msg_review_not_acknowledged)
    val textTryNavigating = stringResource(Res.string.msg_try_navigating)
    val textCloseFailed = stringResource(Res.string.msg_close_failed)
    val textReopenReview = stringResource(Res.string.msg_reopen_review)
    val textReturnReady = stringResource(Res.string.msg_return_ready)
    val textReturnFailed = stringResource(Res.string.msg_return_failed)
    val textFinishedContinue = stringResource(Res.string.msg_finished_continue)
    val textCancelFailed = stringResource(Res.string.msg_cancel_failed)
    val textOtherActive = stringResource(Res.string.msg_other_active)
    val textFinishFailed = stringResource(Res.string.msg_finish_failed)
    val textReviewNotOpened = stringResource(Res.string.msg_review_not_opened)
    val textImageFailed = stringResource(Res.string.msg_image_failed)
    val activeState = currentState.activeTrip?.takeIf { it.trip.id == trip.id }
    val completedTrip = currentState.completedTrips.firstOrNull { it.id == trip.id }

    val backend = LocalBackendTripGenerator.current
    val cloudTrips = LocalCloudTrips.current
    val paceSpeeds = LocalPaceSpeeds.current
    val returnModel = viewModel(key = "trip-return:${trip.id.value}") {
        ReturnTripViewModel(tripsStore, trip.id, generate = { input, existingIds ->
            backend?.generate(
                input.copy(title = suggestTripName(tripsStore, cloudTrips)),
                ReturnTransportCatalogue,
                existingIds,
            )
                ?: TripGenerationResult.RoutingUnavailable(
                    textReturnNotConfigured,
                )
        }, paceSpeeds = paceSpeeds)
    }
    val returnState by returnModel.state.collectAsStateWithLifecycle()
    val phoneLayout = !LocalBrowserLayout.current
    val latestReturnToPlanner by rememberUpdatedState(onReturnToPlanner)
    fun cancelReturn() {
        returnModel.cancelReturn()
        if (phoneLayout && isDestinationActive) latestReturnToPlanner()
    }
    // Only the group's host starts trips, and a group trip ends with the group.
    val togetherViewModel = LocalTogetherViewModel.current
    val togetherState = togetherViewModel?.state?.collectAsStateWithLifecycle()?.value
    val signedInUser = (LocalAccountSession.current as? AccountSession.SignedIn)?.userId?.let(::UserId)
    // Other members' live positions (#90); recomputed every few seconds so markers turn stale on time.
    val groupLocations = LocalGroupLocations.current
    val locationsState = groupLocations?.state?.collectAsStateWithLifecycle()?.value
    val clockMillis by produceState(Clock.System.now().toEpochMilliseconds()) {
        while (true) {
            delay(GROUP_MARKER_REFRESH_MILLIS)
            value = Clock.System.now().toEpochMilliseconds()
        }
    }
    val groupMarkers = run {
        val group = togetherState?.group
        if (group == null || signedInUser == null || locationsState == null) emptyList()
        else groupMapMarkers(locationsState.locations, group, signedInUser, clockMillis)
    }
    val returnUnavailableMessage = when {
        completedTrip?.groupTripId != null ->
            textGroupNoReturn
        plannerGroupGate(togetherState?.group, signedInUser, emptyList(), togetherState?.finishedTripId) != PlannerGroupGate.Open ->
            textHostOnlyReturn
        else -> null
    }
    LaunchedEffect(isDestinationActive) { if (!isDestinationActive) returnModel.cancelReturn() }
    val returnBackState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = returnBackState,
        isBackEnabled = isDestinationActive && completedTrip != null && returnState.phase != ReturnPhase.Arrival,
        onBackCompleted = { cancelReturn() },
    )

    val storedTrip = activeState?.trip ?: completedTrip
    val elapsedMillis = when {
        completedTrip != null -> TRIP_SIMULATION_DURATION_MILLIS
        activeState != null -> activeState.elapsedMillis
        else -> 0L
    }
    val progress = if (!simulationEnabled && activeState != null) {
        locationState.displayedProgress ?: activeState.routeProgress ?: 0f
    } else {
        (elapsedMillis.toFloat() / TRIP_SIMULATION_DURATION_MILLIS.toFloat()).coerceIn(0f, 1f)
    }
    val hasActiveTrip = activeState != null
    // Group trips play slowly so the other members see the simulated position move (#90).
    val groupTrip = (currentState.activeTrip?.trip?.takeIf { it.id == trip.id } ?: trip).groupTripId != null
    val simulation = remember(tripsStore, trip.id, groupTrip) {
        ActiveTripSimulation(
            tripsStore = tripsStore,
            tripId = trip.id,
            playbackDurationMillis = if (groupTrip) GROUP_TRIP_PLAYBACK_MILLIS else TRIP_SIMULATION_DURATION_MILLIS,
        )
    }
    var isAppResumed by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var operationMessage by remember(trip.id) { mutableStateOf<String?>(null) }

    CurrentTripLocationTrackingEffect(
        location = location,
        locationModel = locationModel,
        simulationEnabled = simulationEnabled,
        isDestinationActive = isDestinationActive,
        isAppResumed = isAppResumed,
        hasActiveTrip = hasActiveTrip,
        locationRequested = locationRequested,
        onMarkLocationRequested = { locationRequested = true },
    )
    CurrentTripLifecycleEffect(
        simulation = simulation,
        lifecycle = lifecycle,
        isDestinationActive = isDestinationActive,
        simulationRunningAllowed = simulationRunningAllowed,
        onAppResumedChanged = { isAppResumed = it },
    )
    CurrentTripSimulationLoopEffect(
        simulation = simulation,
        lifecycle = lifecycle,
        isDestinationActive = isDestinationActive,
        isAppResumed = isAppResumed,
        hasActiveTrip = hasActiveTrip,
        simulationRunningAllowed = simulationRunningAllowed,
    )

    val latestDestinationActive by rememberUpdatedState(isDestinationActive)
    val latestSimulationRunningAllowed by rememberUpdatedState(simulationRunningAllowed)
    val latestReviewRequest by rememberUpdatedState(onReviewRequested)
    val latestLeave by rememberUpdatedState(onLeave)

    fun isInteractiveNow(): Boolean =
        latestDestinationActive && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

    fun requestReview() {
        if (!isInteractiveNow()) return
        if (tripsStore.findCompleted(trip.id) == null) {
            operationMessage = textCompletedGone
            return
        }
        if (!latestReviewRequest(trip.id)) {
            operationMessage = textReviewNotOpened
            return
        }
        // Only acknowledge a pending review event when it still matches this trip.
        operationMessage = if (tripsStore.pendingReviewTripId == trip.id) {
            when (tripsStore.acknowledgeReviewNavigation(trip.id)) {
                TripActionResult.Applied -> null
                is TripActionResult.MissingTrip -> textRemovedBeforeReview
                else -> textReviewNotAcknowledged
            }
        } else {
            null
        }
    }

    fun skipCompletion(toHistory: Boolean) {
        if (!isInteractiveNow()) return
        when (val result = tripsStore.skipReview(trip.id)) {
            TripActionResult.Applied -> {
                val handled = if (toHistory) navigation.openSection(HistoryScreenKey) else navigation.returnToPlanner()
                if (!handled) operationMessage = textTryNavigating
            }
            is TripActionResult.InvalidInput -> operationMessage = result.message
            else -> operationMessage = textCloseFailed
        }
    }

    when {
        completedTrip != null -> {
            val actionsEnabled = isDestinationActive && isAppResumed
            if (completedTrip.journey != null) {
                BackAtStartContent(
                    trip = completedTrip,
                    onReview = {
                        if (actionsEnabled) {
                            val originalId = completedTrip.journey.outboundTripId
                            if (originalId == null) {
                                requestReview()
                            } else if (
                                tripsStore.skipReview(completedTrip.id) == TripActionResult.Applied &&
                                navigation.openCompletedTrip(originalId) &&
                                navigation.openInitialReview(originalId)
                            ) {
                                operationMessage = null
                            } else {
                                operationMessage = textReopenReview
                            }
                        }
                    },
                    onSkip = { skipCompletion(false) },
                    enabled = actionsEnabled,
                    modifier = modifier,
                    errorMessage = operationMessage?.let { translatedMessage(it) },
                    tripTitle = completedTrip.journey.outboundTripId
                        ?.let(tripsStore::findTrip)?.title ?: completedTrip.title,
                )
            } else {
                TripReturnFlowContent(
                    outbound = completedTrip,
                    state = returnState,
                    enabled = actionsEnabled,
                    onFind = { option ->
                        if (actionsEnabled && returnUnavailableMessage == null) {
                            operationMessage = null
                            val fix = if (simulationEnabled) null else location?.fix?.takeIf { location.containsPoint(it.point) }
                            returnModel.findReturn(option, fix)
                        }
                    },
                    onCancel = {
                        cancelReturn()
                        operationMessage = null
                    },
                    onChangeOption = {
                        returnModel.cancelReturn()
                        operationMessage = null
                    },
                    onStart = {
                        if (actionsEnabled && returnUnavailableMessage != null) {
                            returnModel.cancelReturn()
                            operationMessage = returnUnavailableMessage
                        } else if (actionsEnabled) {
                            when (val result = returnModel.startReturn()) {
                                TripActionResult.Applied -> if (!navigation.resumeActiveTrip()) {
                                    operationMessage = textReturnReady
                                }
                                is TripActionResult.InvalidInput -> operationMessage = result.message
                                else -> operationMessage = textReturnFailed
                            }
                        }
                    },
                    onReview = { requestReview() },
                    onSkip = { skipCompletion(true) },
                    onPlanAnother = { skipCompletion(false) },
                    modifier = modifier,
                    syncPending = trip.id in currentState.pendingFinalTripIds,
                    errorMessage = operationMessage?.let { translatedMessage(it) },
                    returnUnavailableMessage = returnUnavailableMessage,
                )
            }
        }

        storedTrip == null -> CurrentTripUnavailableContent(
            enabled = isDestinationActive && isAppResumed && trip.id !in currentState.pendingFinalTripIds,
            onReturnToPlanner = {
                if (latestDestinationActive) {
                    simulation.pause()
                    latestReturnToPlanner()
                }
            },
            modifier = modifier,
        )

        else -> CurrentTripContent(
            trip = storedTrip,
            progress = progress,
            actionsEnabled = isDestinationActive && isAppResumed,
            message = operationMessage?.let { translatedMessage(it) },
            onLeave = {
                if (isInteractiveNow()) {
                    simulation.pause()
                    latestLeave()
                }
            },
            onCancel = { keepInHistory ->
                if (isInteractiveNow()) {
                    // Flush actual elapsed time first so a completed final frame is not deleted.
                    simulation.pause()
                    when (tripsStore.cancel(trip.id, keepInHistory || tripsStore.queueFinalTrips)) {
                        TripActionResult.Applied -> {
                            operationMessage = null
                            latestReturnToPlanner()
                        }
                        TripActionResult.AlreadyCompleted -> {
                            operationMessage = textFinishedContinue
                        }
                        is TripActionResult.MissingTrip -> latestReturnToPlanner()
                        is TripActionResult.InvalidInput -> operationMessage = textCancelFailed
                        is TripActionResult.ActiveTripExists -> operationMessage = textOtherActive
                    }
                }
            },
            onFinishRequested = {
                if ((latestSimulationRunningAllowed || trip.journey?.kind == TripJourneyKind.Return) && isInteractiveNow()) {
                    simulation.pause()
                    val result = if (!simulationEnabled && trip.journey?.kind == TripJourneyKind.Return) {
                        tripsStore.updateRouteProgress(trip.id, 1f)
                    } else {
                        tripsStore.updateElapsed(trip.id, TRIP_SIMULATION_DURATION_MILLIS)
                    }
                    operationMessage = when (result) {
                        TripActionResult.Applied,
                        TripActionResult.AlreadyCompleted,
                        -> null
                        else -> textFinishFailed
                    }
                }
            },
            onRequestReview = { requestReview() },
            onOpenImageReference = {
                if (isInteractiveNow()) {
                    try {
                        uriHandler.openUri(storedTrip.imageUrl)
                        operationMessage = null
                    } catch (_: Exception) {
                        operationMessage = textImageFailed
                    }
                }
            },
            showTripInformation = isDestinationActive && navigation.informationTripId == trip.id,
            onDismissInformation = { navigation.dismissTripInformation(trip.id) },
            onShowInformation = { if (latestDestinationActive) navigation.requestTripInformation() },
            simulationEnabled = simulationEnabled,
            userPosition = if (simulationEnabled) null else location?.fix?.point ?: locationState.trustedPosition,
            userUncertaintyMeters = if (simulationEnabled) null else locationState.uncertaintyRadiusMeters,
            onRequestLocation = { location?.request() },
            locationState = mapTripLocationState(simulationEnabled, locationState),
            staleMessage = resolveTripStaleMessage(simulationEnabled, locationState),
            groupSection = liveGroupSection(storedTrip, togetherState, signedInUser),
            onRetryGroup = togetherViewModel?.let { it::reload },
            groupMarkers = groupMarkers.takeIf { storedTrip.groupTripId != null }.orEmpty(),
            groupSharing = locationsState?.sharing ?: SharingStatus.Off,
            onStopSharing = { groupLocations?.stopSharing() },
            onResumeSharing = { groupLocations?.resumeSharing() },
            modifier = modifier,
        )
    }
}
