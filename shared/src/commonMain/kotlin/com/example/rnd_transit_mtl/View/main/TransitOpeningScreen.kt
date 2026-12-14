/*
 * Main author(s): Artiom (86%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerState
import com.example.rnd_transit_mtl.ViewModels.together.LocalTogetherViewModel
import com.example.rnd_transit_mtl.ViewModels.together.PlannerGroupGate
import com.example.rnd_transit_mtl.ViewModels.together.plannerGroupGate
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.authentication.LocalAccountSession
import com.example.rnd_transit_mtl.data.fake.FakeRoutingService
import com.example.rnd_transit_mtl.data.generation.BackendTripGenerator
import com.example.rnd_transit_mtl.data.generation.LocalBackendTripGenerator
import com.example.rnd_transit_mtl.data.generation.MockTripGenerator
import com.example.rnd_transit_mtl.data.generation.TripGenerationBounds
import com.example.rnd_transit_mtl.data.generation.WildExploration
import com.example.rnd_transit_mtl.data.generation.WildModeOffer
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.data.location.PlannerLocation
import com.example.rnd_transit_mtl.data.location.browserLocationPermissionHint
import com.example.rnd_transit_mtl.data.preferences.LocalPaceSpeeds
import com.example.rnd_transit_mtl.data.preferences.PaceSpeedPreference
import com.example.rnd_transit_mtl.data.trips.CloudTrips
import com.example.rnd_transit_mtl.data.trips.LocalCloudTrips
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.transport.TransportRoute
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.LocalTripNavigation
import com.example.rnd_transit_mtl.navigation.Navigator
import com.example.rnd_transit_mtl.navigation.TripNavigation
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.state.trip.ActiveTripState
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.TRIP_SIMULATION_DURATION_MILLIS
import com.example.rnd_transit_mtl.state.trip.TripsStore
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.language.displayLabel
import com.example.rnd_transit_mtl.ui.language.stringResource
import com.example.rnd_transit_mtl.ui.language.translatedMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.json.Json
import rnd_transit_mtl.shared.generated.resources.*

/**
 * Saves planner selections and coordinates trip generation, proposals, origin picking, and active-trip resume.
 *
 * @param transportTypes Supported mode catalogue.
 * @param transportRoutes Supported route catalogue.
 * @param onOpenCurrentTrip Requests active-trip navigation after the planner exit.
 * @param onOpenCompletedTrip Requests saved completion navigation.
 * @param isDestinationActive Whether this destination accepts actions.
 * @param modifier Parent layout constraints.
 * @param sampleOutcome Explicit preview/test fixture; [Trip33Sample.Normal] is used by the application.
 */
@Composable
internal fun TransitOpeningScreen(
    transportTypes: List<TransportType>,
    transportRoutes: List<TransportRoute>,
    onOpenCurrentTrip: ((Trip) -> Boolean)? = null,
    onOpenCompletedTrip: ((TripId) -> Boolean)? = null,
    isDestinationActive: Boolean = true,
    modifier: Modifier = Modifier,
    sampleOutcome: Trip33Sample = Trip33Sample.Normal,
    plannerSession: MainPlannerSession = rememberMainPlannerSession(),
    onReturnToMap: (() -> Unit)? = null,
    consumeRandomTripRequest: (() -> Unit)? = null,
) {
    val ui = rememberPlannerUiState()
    val environment = plannerEnvironment()
    val generationBounds = plannerSession.generationBounds
    val plannerViewModel = plannerSession.viewModel
    val planner by plannerViewModel.uiState.collectAsStateWithLifecycle()
    val plannerPresentationState = rememberSaveableStateHolder()
    val boundedMinutes = Trip.coercePlannedMinutes(planner.minutes)
    val transportNames = transportTypes.associate { it.id to it.displayLabel() }
    val generationScope = rememberCoroutineScope()
    val scope = PlannerScope(
        environment = environment,
        status = plannerStatus(environment.tripsStore, environment.browser, onOpenCurrentTrip != null, onOpenCompletedTrip != null),
        preview = plannerPreview(ui, plannerSession),
        ui = ui,
        labels = plannerLabels(boundedMinutes),
        plannerSession = plannerSession,
        planner = planner,
        transportTypes = transportTypes,
        transportRoutes = transportRoutes,
        isDestinationActive = isDestinationActive,
        modifier = modifier,
        sampleOutcome = sampleOutcome,
        onReturnToMap = onReturnToMap,
        generationBounds = generationBounds,
        plannerPresentationState = plannerPresentationState,
        transportNames = transportNames,
        generationScope = generationScope,
        destinationActive = rememberUpdatedState(isDestinationActive),
        openCurrent = rememberUpdatedState(onOpenCurrentTrip),
        openCompleted = rememberUpdatedState(onOpenCompletedTrip),
    )
    scope.OriginEffects()
    scope.PlannerRequests(consumeRandomTripRequest)
    scope.PlannerDestination()
}

/** One composition's planner inputs. Long-running actions read current navigation
 * callbacks through State and write only to the shared [ui] holder.
 */
internal class PlannerScope(
    val preview: PlannerPreview,
    val status: PlannerStatus,
    val environment: PlannerEnvironment,
    val ui: PlannerUiState,
    val labels: PlannerLabels,
    val plannerSession: MainPlannerSession,
    val planner: MainPlannerState,
    val transportTypes: List<TransportType>,
    val transportRoutes: List<TransportRoute>,
    val isDestinationActive: Boolean,
    val modifier: Modifier,
    val sampleOutcome: Trip33Sample,
    val onReturnToMap: (() -> Unit)?,
    val generationBounds: TripGenerationBounds?,
    val plannerPresentationState: SaveableStateHolder,
    val transportNames: Map<TransportId, String>,
    val generationScope: CoroutineScope,
    destinationActive: State<Boolean>,
    openCurrent: State<((Trip) -> Boolean)?>,
    openCompleted: State<((TripId) -> Boolean)?>,
) {
    val latestDestinationActive by destinationActive
    val latestOpenCurrentTrip by openCurrent
    val latestOpenCompletedTrip by openCompleted
    val plannerViewModel = plannerSession.viewModel
    val routeFromSampleMap = environment.webPlatform && !environment.liveMap && environment.backendGenerator != null
    val boundedMinutes = Trip.coercePlannedMinutes(planner.minutes)
    val selectedTransportIds = planner.selectedTransportIds
    val recenterPending get() = ui.recenterJob != null
    val pickingLiveOriginFromFailure get() = environment.liveMap && preview.failure != null && ui.pickingOrigin
}

internal class PlannerEnvironment(
    val browser: Boolean,
    val webPlatform: Boolean,
    val tripsStore: TripsStore,
    val cloudTrips: CloudTrips?,
    val navigator: Navigator,
    val navigation: TripNavigation,
    val simulationEnabled: Boolean,
    val liveMap: Boolean,
    val location: PlannerLocation?,
    val browserPermissionHint: String?,
    val backendGenerator: BackendTripGenerator?,
    val generator: MockTripGenerator,
    val paceSpeeds: PaceSpeedPreference?,
)

internal class PlannerStatus(
    val activeState: ActiveTripState?,
    val pendingReviewId: TripId?,
    val groupGate: PlannerGroupGate,
    val groupNotice: String?,
    val actionLabel: String,
    val activeSummary: String?,
    val completedSummary: String?,
    val actionHasCallback: Boolean,
)

internal class PlannerPreview(
    val proposal: Trip?,
    val wildOffer: WildModeOffer?,
    val wildExploration: WildExploration?,
    val failure: Trip33Failure?,
    val proposalGuard: ProposalGuard,
)

/** Read platform dependencies in composition so a changed provider reaches the next action. */
@Composable
private fun plannerEnvironment(): PlannerEnvironment {
    val browser = com.example.rnd_transit_mtl.layout.LocalBrowserLayout.current
    val webPlatform = com.example.rnd_transit_mtl.layout.LocalBrowserPlatform.current
    val tripsStore = LocalTripsStore.current
    val cloudTrips = LocalCloudTrips.current
    val navigator = LocalNavigator.current
    val navigation = LocalTripNavigation.current
    val simulationEnabled = LocalDebugModeState.current?.simulationEnabled == true
    val liveMap = LocalTransitMap.current != null
    val location = LocalPlannerLocation.current
    val browserPermissionHint = browserLocationPermissionHint()
    val backendGenerator = LocalBackendTripGenerator.current
    val generator = remember(location?.containsPoint) {
        MockTripGenerator(routingService = FakeRoutingService(containsPoint = location?.containsPoint))
    }
    val paceSpeeds = LocalPaceSpeeds.current
    return PlannerEnvironment(
        browser, webPlatform, tripsStore, cloudTrips, navigator, navigation, simulationEnabled,
        liveMap, location, browserPermissionHint, backendGenerator, generator, paceSpeeds,
    )
}

@Composable
private fun plannerPreview(ui: PlannerUiState, plannerSession: MainPlannerSession): PlannerPreview {
    // Store a proposal separately. It becomes an active trip only after Start Trip.
    val proposal = remember(ui.proposalJson) { ui.proposalJson?.let { Json.decodeFromString<Trip>(it) } }
    val wildOffer = remember(ui.wildOfferJson) { ui.wildOfferJson?.let { Json.decodeFromString<WildModeOffer>(it) } }
    val wildExploration = plannerSession.wildExploration
    val failure = Trip33Failure.entries.firstOrNull { it.name == ui.failureName }
    val proposalGuard = remember {
        ProposalGuard(initialProposalId = proposal?.id)
    }
    return PlannerPreview(proposal, wildOffer, wildExploration, failure, proposalGuard)
}

/** Resolve the action and label from the same trip and group snapshots. */
@Composable
private fun plannerStatus(
    tripsStore: TripsStore,
    browser: Boolean,
    canOpenCurrent: Boolean,
    canOpenCompleted: Boolean,
): PlannerStatus {
    val currentState by tripsStore.state
    val activeState = currentState.activeTrip
    val pendingReviewId = currentState.pendingReviewTripId
    val pendingReviewTrip = pendingReviewId?.let { id ->
        currentState.completedTrips.firstOrNull { it.id == id }
    }

    // Only the host plans a group's trips; members wait for the trip the host shares.
    val togetherState = LocalTogetherViewModel.current?.state?.collectAsStateWithLifecycle()?.value
    val signedInUser = (LocalAccountSession.current as? AccountSession.SignedIn)?.userId?.let(::UserId)
    val groupGate = plannerGroupGate(
        group = togetherState?.group,
        userId = signedInUser,
        pastTrips = currentState.completedTrips + currentState.cancelledTrips,
        finishedTripId = togetherState?.finishedTripId,
    )
    val groupNotice = when (groupGate) {
        PlannerGroupGate.Open -> null
        is PlannerGroupGate.WaitForHost ->
            stringResource(Res.string.group_wait_for_host, translatedMessage(groupGate.hostName))
        is PlannerGroupGate.JoinSharedTrip ->
            stringResource(Res.string.group_join_shared, translatedMessage(groupGate.hostName))
        PlannerGroupGate.WaitForOthersToFinish ->
            stringResource(Res.string.group_wait_others)
    }

    val actionLabel = when {
        activeState != null -> stringResource(Res.string.planner_resume_trip)
        pendingReviewId != null -> "100%"
        groupGate is PlannerGroupGate.WaitForHost || groupGate == PlannerGroupGate.WaitForOthersToFinish ->
            stringResource(Res.string.planner_waiting)
        groupGate is PlannerGroupGate.JoinSharedTrip -> stringResource(Res.string.planner_join_trip)
        else -> "GO"
    }
    val activeSummary = activeState?.let {
        val percentage = (it.elapsedMillis.toFloat() / TRIP_SIMULATION_DURATION_MILLIS * 100f)
            .toInt().coerceIn(0, 99)
        stringResource(Res.string.planner_unfinished, it.trip.title, percentage)
    }
    val completedSummary = pendingReviewTrip?.let {
        if (browser) stringResource(Res.string.planner_completed_short, it.title)
        else stringResource(Res.string.planner_completed, it.title)
    }

    val actionHasCallback = if (activeState == null && pendingReviewId != null) {
        canOpenCompleted
    } else {
        canOpenCurrent
    }
    return PlannerStatus(
        activeState, pendingReviewId, groupGate, groupNotice, actionLabel,
        activeSummary, completedSummary, actionHasCallback,
    )
}
