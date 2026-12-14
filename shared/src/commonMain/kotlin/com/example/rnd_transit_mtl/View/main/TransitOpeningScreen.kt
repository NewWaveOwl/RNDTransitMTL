/*
 * Main author(s): Artiom (86%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.main

import com.example.rnd_transit_mtl.data.preferences.LocalPaceSpeeds
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.rnd_transit_mtl.View.current_trip.ActiveMapContent
import com.example.rnd_transit_mtl.View.current_trip.TripLocationState
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerState
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerViewModel
import com.example.rnd_transit_mtl.ViewModels.together.LocalTogetherViewModel
import com.example.rnd_transit_mtl.ViewModels.together.PlannerGroupGate
import com.example.rnd_transit_mtl.ViewModels.together.plannerGroupGate
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.authentication.LocalAccountSession
import com.example.rnd_transit_mtl.View.compass.CompassScreen
import com.example.rnd_transit_mtl.View.compass.LocalSetCompassControlsVisible
import com.example.rnd_transit_mtl.View.main.components.TripSearchSweepMillis
import com.example.rnd_transit_mtl.data.fake.FakeRoutingService
import com.example.rnd_transit_mtl.data.generation.LocalBackendTripGenerator
import com.example.rnd_transit_mtl.data.generation.MockTripGenerator
import com.example.rnd_transit_mtl.data.generation.TripGenerationBounds
import com.example.rnd_transit_mtl.data.generation.TripGenerationResult
import com.example.rnd_transit_mtl.data.generation.WildExploration
import com.example.rnd_transit_mtl.data.generation.WildModeOffer
import com.example.rnd_transit_mtl.data.location.TRIP_LOCATION_MAX_ACCURACY_METERS
import com.example.rnd_transit_mtl.data.location.browserLocationPermissionHint
import com.example.rnd_transit_mtl.data.location.BrowserLocationStart
import com.example.rnd_transit_mtl.data.location.LocalBrowserLocationStart
import com.example.rnd_transit_mtl.ui.global_ui_ellements.TransitConfirmationDialog
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.data.location.awaitFreshFix
import com.example.rnd_transit_mtl.data.location.LOCATION_FIX_MAX_AGE_MILLIS
import com.example.rnd_transit_mtl.data.location.PlannerLocation
import com.example.rnd_transit_mtl.data.trips.LocalCloudTrips
import com.example.rnd_transit_mtl.data.trips.LocalWildModeAchievement
import com.example.rnd_transit_mtl.data.trips.suggestTripName
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.transport.TransportRoute
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripPoint
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.CompassScreenKey
import com.example.rnd_transit_mtl.navigation.AuthScreenKey
import com.example.rnd_transit_mtl.navigation.LocalTripNavigation
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.SettingsScreenKey
import com.example.rnd_transit_mtl.navigation.TogetherScreenKey
import com.example.rnd_transit_mtl.state.NullableTripIdSaver
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.TRIP_SIMULATION_DURATION_MILLIS
import com.example.rnd_transit_mtl.state.trip.TripActionResult
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import com.example.rnd_transit_mtl.ui.language.displayLabel
import com.example.rnd_transit_mtl.ui.language.joinWithAnd
import com.example.rnd_transit_mtl.ui.language.translatedMessage

// Timing settings — milliseconds before surfacing an automatic-origin timeout notice.
private const val AUTOMATIC_ORIGIN_TIMEOUT_MILLIS = 15_000L
private const val RECENT_DESTINATIONS_HISTORY_LIMIT = 10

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
    val browser = com.example.rnd_transit_mtl.layout.LocalBrowserLayout.current
    val webPlatform = com.example.rnd_transit_mtl.layout.LocalBrowserPlatform.current
    val browserActions = com.example.rnd_transit_mtl.layout.LocalBrowserPlannerActions.current
    var compassGeneration by remember { mutableStateOf(false) }
    val tripsStore = LocalTripsStore.current
    val cloudTrips = LocalCloudTrips.current
    val navigator = LocalNavigator.current
    val navigation = LocalTripNavigation.current
    val simulationEnabled = LocalDebugModeState.current?.simulationEnabled == true
    val liveMap = LocalTransitMap.current != null
    val location = LocalPlannerLocation.current
    val browserPermissionHint = browserLocationPermissionHint()
    // Text used in callbacks and coroutines, which cannot look up resources themselves.
    val textHostOnly = stringResource(Res.string.planner_host_only)
    val textActiveTripExists = stringResource(Res.string.start_active_exists)
    val textStartFailed = stringResource(Res.string.start_failed)
    val textTripGone = stringResource(Res.string.planner_trip_gone)
    val textTripPreserved = stringResource(Res.string.planner_trip_preserved)
    val textCurrentNavUnavailable = stringResource(Res.string.planner_current_nav_unavailable)
    val textCompletedNavUnavailable = stringResource(Res.string.planner_completed_nav_unavailable)
    val textChooseStart = stringResource(Res.string.planner_choose_start)
    val textNoNewTrip = stringResource(Res.string.planner_no_new_trip)
    val textIdUnavailable = stringResource(Res.string.planner_id_unavailable)
    val textGuestUnavailable = stringResource(Res.string.planner_guest_unavailable)
    val textRequestFailed = stringResource(Res.string.planner_request_failed)
    val textSampleAddress = stringResource(Res.string.sample_address_unconnected)
    val textPinned = stringResource(Res.string.origin_pinned).ifBlank { "Pinned location" }
    val textSearchHint = stringResource(Res.string.origin_search_hint)
    val textCurrentLocation = stringResource(Res.string.origin_current_location).ifBlank { "Current location" }
    val textUnavailableOrOutside = stringResource(Res.string.origin_unavailable_or_outside)
    val textSampleLocation = stringResource(Res.string.origin_sample_unconnected)
    val textChooseInside = stringResource(Res.string.origin_choose_inside)
    val textPermissionOff = stringResource(Res.string.origin_permission_off)
    val textStale = stringResource(Res.string.origin_stale)
    val textOutside = stringResource(Res.string.origin_outside)
    val backendGenerator = LocalBackendTripGenerator.current
    val routeFromSampleMap = webPlatform && !liveMap && backendGenerator != null
    val generator = remember(location?.containsPoint) {
        MockTripGenerator(routingService = FakeRoutingService(containsPoint = location?.containsPoint))
    }
    val generationBounds = plannerSession.generationBounds
    val plannerViewModel = plannerSession.viewModel
    val planner by plannerViewModel.uiState.collectAsStateWithLifecycle()
    val paceSpeeds = LocalPaceSpeeds.current
    val plannerPresentationState = rememberSaveableStateHolder()

    var originMode by rememberSaveable { mutableStateOf("planner") }
    var liveDraft by remember { mutableStateOf<GeoPoint?>(null) }
    var originPickerFromMap by rememberSaveable { mutableStateOf(false) }
    var originDraftX by rememberSaveable { mutableStateOf<Float?>(null) }
    var originDraftY by rememberSaveable { mutableStateOf<Float?>(null) }
    var originMessage by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(isDestinationActive) {
        if (!isDestinationActive) {
            originMode = "planner"
            originMessage = null
        }
    }
    LaunchedEffect(isDestinationActive, planner.origin == null, planner.locationAccessOff) {
        if (isDestinationActive && planner.origin == null && planner.locationAccessOff) {
            originMode = "options"
        }
    }
    val boundedMinutes = Trip.coercePlannedMinutes(planner.minutes)
    val textBoundedMinutes = pluralStringResource(Res.plurals.minutes_count, boundedMinutes, boundedMinutes)
    val transportNames = transportTypes.associate { it.id to it.displayLabel() }
    val textFailureNoRoute = stringResource(Res.string.failure_no_route)
    val textFailureUnlinked = stringResource(Res.string.failure_unlinked_walking)
    val textFailurePermission = stringResource(Res.string.failure_permission)
    val textFailureLocation = stringResource(Res.string.failure_location_unavailable)
    val textFailureSignIn = stringResource(Res.string.failure_sign_in)
    val textFailureProvider = stringResource(Res.string.failure_provider)
    val textFailureInvalid = stringResource(Res.string.failure_invalid)
    val selectedTransportIds = planner.selectedTransportIds
    var validationMessage by rememberSaveable { mutableStateOf("") }

    // Blocks overlapping GO actions; the store also prevents another active trip.
    var processingAction by remember { mutableStateOf(false) }
    val generationScope = rememberCoroutineScope()
    var generationJob by remember { mutableStateOf<Job?>(null) }
    var recenterJob by remember { mutableStateOf<Job?>(null) }
    val recenterPending = recenterJob != null
    var recenterStatus by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(planner.originPlace) { recenterStatus = null }
    var liveRecenterRequest by remember { mutableStateOf(0) }

    fun cancelRecenter() {
        val previous = recenterJob
        recenterJob = null
        previous?.cancel()
    }

    LaunchedEffect(isDestinationActive) {
        if (!isDestinationActive) cancelRecenter()
    }

    // Store a proposal separately. It becomes an active trip only after Start Trip.
    var proposalJson by rememberSaveable { mutableStateOf<String?>(null) }
    val proposal = remember(proposalJson) { proposalJson?.let { Json.decodeFromString<Trip>(it) } }
    var failureName by rememberSaveable { mutableStateOf<String?>(null) }
    var failureMessage by rememberSaveable { mutableStateOf("") }
    var wildOfferJson by rememberSaveable { mutableStateOf<String?>(null) }
    val wildOffer = remember(wildOfferJson) { wildOfferJson?.let { Json.decodeFromString<WildModeOffer>(it) } }
    var wildSearch by remember { mutableStateOf<WildModeOffer?>(null) }
    val wildExploration = plannerSession.wildExploration
    var requestSummary by rememberSaveable { mutableStateOf("") }
    var pickingOrigin by rememberSaveable { mutableStateOf(false) }
    val failure = Trip33Failure.entries.firstOrNull { it.name == failureName }
    val proposalGuard = remember {
        ProposalGuard(initialProposalId = proposal?.id)
    }

    fun closeProposalFlow() {
        compassGeneration = false
        proposalGuard.cancel()
        generationJob?.cancel()
        generationJob = null
        processingAction = false
        proposalJson = null
        failureName = null
        failureMessage = ""
        wildOfferJson = null
        wildSearch = null
        pickingOrigin = false
        originMode = "planner"
        originMessage = null
        liveDraft = null
        originDraftX = null
        originDraftY = null
        originPickerFromMap = false
    }

    // Save only the opening intent and temporary labels, not a second Trip.
    var pendingOpenTripId by rememberSaveable(stateSaver = NullableTripIdSaver) { mutableStateOf<TripId?>(null) }
    var pendingActionLabel by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingSummary by rememberSaveable { mutableStateOf<String?>(null) }

    val latestDestinationActive by rememberUpdatedState(isDestinationActive)
    val latestOpenCurrentTrip by rememberUpdatedState(onOpenCurrentTrip)
    val latestOpenCompletedTrip by rememberUpdatedState(onOpenCompletedTrip)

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

    // Choosing another section cancels the opening intent, keeping the trip.
    LaunchedEffect(isDestinationActive) {
        if (!isDestinationActive) {
            closeProposalFlow()
            pendingOpenTripId = null
            pendingActionLabel = null
            pendingSummary = null
        }
    }

    fun queueTripOpening(tripId: TripId) {
        pendingActionLabel = actionLabel
        pendingSummary = activeSummary ?: completedSummary
        pendingOpenTripId = tripId
    }

    fun finishPlannerExit() {
        val tripId = pendingOpenTripId ?: return
        if (!latestDestinationActive) return

        // Resolve the current stored record after the actual animation finishes.
        val active = tripsStore.activeTrip?.takeIf { it.id == tripId }
        val completed = tripsStore.findCompleted(tripId)
        val handled = when {
            active != null -> latestOpenCurrentTrip?.invoke(active) == true
            completed != null -> latestOpenCompletedTrip?.invoke(tripId) == true
            else -> false
        }

        pendingOpenTripId = null
        pendingActionLabel = null
        pendingSummary = null
        if (!handled) {
            validationMessage = if (active == null && completed == null) {
                textTripGone
            } else {
                textTripPreserved
            }
        }
    }

    fun canChangeInputs(): Boolean =
        latestDestinationActive && !processingAction && pendingOpenTripId == null

    var defaultOriginStatus by remember { mutableStateOf<String?>(null) }
    var requestedBrowserLocation by rememberSaveable { mutableStateOf(false) }
    val browserStart = LocalBrowserLocationStart.current
    if (webPlatform && onReturnToMap == null && (liveMap || routeFromSampleMap) && isDestinationActive && location != null &&
        !requestedBrowserLocation && !planner.originIsManual && planner.originPlace == null && canChangeInputs()
    ) {
        when (browserStart?.value ?: BrowserLocationStart.Automatic) {
            BrowserLocationStart.Checking, BrowserLocationStart.Skipped -> Unit
            BrowserLocationStart.Ask -> TransitConfirmationDialog(
                title = stringResource(Res.string.location_prompt_title),
                message = stringResource(Res.string.location_prompt_body),
                confirm = stringResource(Res.string.location_prompt_allow),
                dismiss = stringResource(Res.string.location_prompt_skip),
                onConfirm = {
                    requestedBrowserLocation = true
                    browserStart?.value = BrowserLocationStart.Automatic
                    location.request()
                },
                onDismiss = { browserStart?.value = BrowserLocationStart.Skipped },
            )
            BrowserLocationStart.Automatic -> LaunchedEffect(location) {
                requestedBrowserLocation = true
                location.request()
            }
        }
    }
    AutomaticOriginUpdatesEffect(
        location = location,
        enabled = onReturnToMap == null && isDestinationActive && canChangeInputs() && !recenterPending &&
            originMode == "planner" && !planner.originIsManual,
        canApplyFix = { canChangeInputs() && recenterJob == null && originMode == "planner" },
        onStatusChanged = { defaultOriginStatus = it },
        onDefaultOriginFound = plannerViewModel::setDefaultOrigin,
    )

    fun clearValidation() {
        validationMessage = ""
    }

    fun startProposal(trip: Trip, openCompass: Boolean) {
        if (groupGate != PlannerGroupGate.Open) {
            // Only the group's host starts trips, from the planner or from Compass. This also stops a
            // preview made before joining a group.
            closeProposalFlow()
            validationMessage = textHostOnly
            return
        }
        val result = proposalGuard.start(tripsStore, trip)
        proposalJson = null
        if (result != TripActionResult.Applied) {
            validationMessage = describeProposalStartFailure(result, textActiveTripExists, textStartFailed)
        } else if (openCompass) {
            navigator.open(CompassScreenKey)
        } else {
            queueTripOpening(trip.id)
            if (liveMap) finishPlannerExit()
        }
    }

    fun cancelWildSearch() {
        proposalGuard.cancel()
        generationJob?.cancel()
        generationJob = null
        processingAction = false
        wildSearch = null
    }

    fun startWildMode(offer: WildModeOffer) {
        if (!latestDestinationActive || processingAction || tripsStore.activeTrip != null) return
        val token = proposalGuard.begin()
        processingAction = true
        wildSearch = offer
        generationJob = generationScope.launch {
            try {
                val destination = offer.destinations.random()
                // Show one normal search sweep even when choosing an eligible point locally.
                delay(TripSearchSweepMillis)
                val title = suggestTripName(tripsStore, cloudTrips, proposal?.title)
                if (latestDestinationActive && tripsStore.activeTrip == null &&
                    tripsStore.pendingReviewTripId == null && proposalGuard.complete(token, null)
                ) {
                    plannerSession.wildExploration = WildExploration(
                        origin = offer.origin,
                        destination = destination,
                        startedAtMillis = Clock.System.now().toEpochMilliseconds(),
                        plannedMinutes = offer.minutes,
                        walkingPreference = offer.walkingPreference,
                        title = title,
                    )
                    failureName = null
                    failureMessage = ""
                    wildOfferJson = null
                }
            } finally {
                if (proposalGuard.isCurrent(token)) {
                    processingAction = false
                    wildSearch = null
                }
            }
        }
    }

    // A browser submit can commit a focused input in the same event, before recomposition.
    fun performPrimaryAction(planner: MainPlannerState = plannerViewModel.uiState.value) {
        val boundedMinutes = Trip.coercePlannedMinutes(planner.minutes)
        if (!latestDestinationActive || processingAction || recenterJob != null || generationJob?.isActive == true || pendingOpenTripId != null) {
            return
        }
        if (onReturnToMap != null && navigator.current != CompassScreenKey) return
        tripsStore.activeTrip?.let { active ->
            if (latestOpenCurrentTrip != null) {
                queueTripOpening(active.id)
                if (liveMap) finishPlannerExit()
            } else {
                validationMessage = textCurrentNavUnavailable
            }
            return
        }
        tripsStore.pendingReviewTripId?.let { completedId ->
            if (latestOpenCompletedTrip != null) {
                queueTripOpening(completedId)
            } else {
                validationMessage = textCompletedNavUnavailable
            }
            return
        }
        when (groupGate) {
            PlannerGroupGate.Open -> Unit
            is PlannerGroupGate.WaitForHost, PlannerGroupGate.WaitForOthersToFinish -> return
            is PlannerGroupGate.JoinSharedTrip -> {
                if (navigator.current == MainScreenKey) navigator.open(TogetherScreenKey)
                return
            }
        }

        val token = proposalGuard.begin()
        failureName = null
        failureMessage = ""
        wildOfferJson = null
        validationMessage = ""
        processingAction = true

        val modes = transportTypes
            .filter { it.id in planner.selectedTransportIds }
            .joinToString(" + ") { type -> transportNames[type.id] ?: type.label }
        requestSummary = "$textBoundedMinutes · $modes · " +
            (planner.originPlace?.label ?: planner.origin?.label ?: textChooseStart)

        generationJob = generationScope.launch {
            fun fail(kind: Trip33Failure, message: String = "", offer: WildModeOffer? = null) {
                if (proposalGuard.complete(token, null)) {
                    failureName = kind.name
                    wildOfferJson = offer?.takeIf { liveMap }?.let { Json.encodeToString(it) }
                    failureMessage = if (proposal != null) {
                        message.ifBlank { textNoNewTrip }
                    } else message
                }
            }

            try {
                when (
                    val prepared = prepareTripGenerationInput(
                        planner = planner,
                        boundedMinutes = boundedMinutes,
                        liveMap = liveMap,
                        generationBounds = generationBounds ?: if (onReturnToMap != null) TripGenerationBounds() else null,
                        location = location,
                        transportTypes = transportTypes,
                        suggestTitle = { suggestTripName(tripsStore, cloudTrips, proposal?.title) },
                        sampleOutcome = sampleOutcome,
                        onDefaultOriginResolved = {
                            plannerViewModel.setDefaultOrigin(it)
                            liveRecenterRequest += 1
                        },
                        routeFromSampleMap = routeFromSampleMap,
                        paceSpeeds = paceSpeeds,
                    )
                ) {
                    is PreparedTripGeneration.Failed -> fail(prepared.kind, prepared.message)
                    is PreparedTripGeneration.Ready -> {
                        val generated = executeTripGeneration(
                            ready = prepared,
                            liveMap = liveMap,
                            backendGenerator = backendGenerator,
                            mockGenerator = generator,
                            tripsStore = tripsStore,
                            transportTypes = transportTypes,
                            transportRoutes = transportRoutes,
                            previousDestinations = plannerSession.previousDestinations,
                        )
                        when (generated) {
                            is TripGenerationResult.Success -> {
                                val stillOnCompass = onReturnToMap == null || navigator.current == CompassScreenKey
                                if (latestDestinationActive && stillOnCompass &&
                                    proposalGuard.complete(token, generated.trip.id)
                                ) {
                                    plannerSession.previousDestinations = (
                                        plannerSession.previousDestinations +
                                            Json.encodeToString(generated.trip.destination.point)
                                    ).takeLast(RECENT_DESTINATIONS_HISTORY_LIMIT)
                                    if (onReturnToMap != null || compassGeneration) {
                                        startProposal(generated.trip, openCompass = true)
                                    } else {
                                        proposalJson = Json.encodeToString(generated.trip)
                                    }
                                }
                            }

                            is TripGenerationResult.InvalidInput -> fail(Trip33Failure.InvalidInput, generated.message)
                            TripGenerationResult.IdUnavailable -> fail(
                                Trip33Failure.InvalidInput,
                                textIdUnavailable,
                            )
                            TripGenerationResult.NoRoute -> fail(Trip33Failure.NoRoute)
                            is TripGenerationResult.UnlinkedWalkingOrigin -> fail(
                                Trip33Failure.UnlinkedWalkingOrigin, offer = generated.offer,
                            )
                            TripGenerationResult.GuestSignInUnavailable -> fail(
                                Trip33Failure.SignInRequired, textGuestUnavailable,
                            )
                            is TripGenerationResult.RoutingUnavailable -> fail(
                                Trip33Failure.ProviderUnavailable,
                                generated.message,
                            )
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                fail(Trip33Failure.ProviderUnavailable, textRequestFailed)
            } finally {
                if (proposalGuard.isCurrent(token) || compassGeneration) {
                    processingAction = false
                    compassGeneration = false
                }
            }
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
        if (browser && isDestinationActive && browserActions.mapRequest != handledMapRequest) {
            handledMapRequest = browserActions.mapRequest
            closeProposalFlow()
            validationMessage = ""
        }
    }

    LaunchedEffect(browserActions.compassSetupRequested, isDestinationActive) {
        if (browser && isDestinationActive && browserActions.compassSetupRequested) {
            browserActions.compassSetupRequested = false
            when {
                proposal != null && proposalGuard.canStart(proposal.id) -> startProposal(proposal, openCompass = true)
                processingAction -> compassGeneration = true
                else -> navigator.open(CompassScreenKey)
            }
        }
    }

    val actionHasCallback = if (activeState == null && pendingReviewId != null) {
        onOpenCompletedTrip != null
    } else {
        onOpenCurrentTrip != null
    }

    val copyRequest = navigation.plannerCopyRequest
    var copiedTripToGenerate by remember { mutableStateOf<Trip?>(null) }
    LaunchedEffect(copyRequest, generationBounds, isDestinationActive) {
        if (onReturnToMap == null && copyRequest != null && isDestinationActive && generationBounds != null) {
            val saved = tripsStore.findInHistory(copyRequest.first)
            navigation.consumePlannerCopy()
            if (saved != null) {
                closeProposalFlow()
                plannerViewModel.copyTripPreferences(saved, liveMap, keepGeographicOrigin = liveMap || routeFromSampleMap)
                if (copyRequest.second) copiedTripToGenerate = saved
            }
        }
    }
    LaunchedEffect(planner, copiedTripToGenerate, isDestinationActive) {
        val saved = copiedTripToGenerate
        if (saved != null && isDestinationActive && plannerMatchesSavedTrip(planner, saved, liveMap)) {
            copiedTripToGenerate = null
            performPrimaryAction()
        }
    }

    fun closeCurrentProposalScreen() {
        when {
            !browser -> {
                closeProposalFlow()
                onReturnToMap?.invoke()
            }
            wildSearch != null -> cancelWildSearch()
            pickingOrigin -> pickingOrigin = false
            else -> closeProposalFlow()
        }
    }

    val proposalScreenVisible = processingAction || proposal != null || failure != null
    val pickingLiveOriginFromFailure = liveMap && failure != null && pickingOrigin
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

    val restoredWildTrip = wildExploration?.tripId?.let(tripsStore::findCompleted)
    LaunchedEffect(restoredWildTrip?.id, isDestinationActive) {
        if (restoredWildTrip != null && latestDestinationActive) {
            plannerSession.wildExploration = null
            if (tripsStore.pendingReviewTripId == restoredWildTrip.id) navigation.openCompletedTrip(restoredWildTrip.id)
        }
    }

    if (wildExploration != null && restoredWildTrip == null && activeState == null && pendingReviewId == null) {
        val wildAchievement = LocalWildModeAchievement.current
        fun finishExploration(simulated: Boolean) {
            if (!latestDestinationActive || plannerSession.wildExploration != wildExploration) return
            val trip = wildExploration.asTrip(boundedMinutes, planner.walkingPreference, Clock.System.now().toEpochMilliseconds(), paceSpeeds?.speedFor(wildExploration.walkingPreference ?: planner.walkingPreference))
            if (tripsStore.recordCompletedExploration(trip) == TripActionResult.Applied) {
                plannerSession.wildExploration = null
                if (!simulated) wildAchievement?.unlock(trip.id)
                navigation.openCompletedTrip(trip.id)
            }
        }

        if (isDestinationActive && !simulationEnabled) ObserveWildModeArrival(wildExploration) { finishExploration(false) }
        val end = { if (latestDestinationActive) plannerSession.wildExploration = null }
        val simulation = plannerSession.wildSimulation.takeIf { simulationEnabled }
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
        return
    }

    if (onReturnToMap != null) {
        val setControlsVisible = LocalSetCompassControlsVisible.current
        CompassScreen(
            onOpenMap = { onReturnToMap() },
            onOpenPresets = { onReturnToMap() },
            plannedMinutes = wildSearch?.minutes ?: boundedMinutes,
            transportLabels = transportLabels,
            onGenerate = if (isDestinationActive) {
                {
                    setControlsVisible?.invoke(false)
                    performPrimaryAction()
                }
            } else null,
            searching = processingAction,
            onCancelSearch = { closeCurrentProposalScreen() },
            wildWalkingPreference = wildSearch?.walkingPreference,
            onChooseNewStart = onReturnToMap.takeIf { failure == Trip33Failure.UnlinkedWalkingOrigin },
            onWildMode = wildOffer?.let { offer -> { startWildMode(offer) } },
            searchError = failure?.let {
                failureMessage.ifBlank {
                    when (it) {
                        Trip33Failure.NoRoute -> textFailureNoRoute
                        Trip33Failure.UnlinkedWalkingOrigin -> textFailureUnlinked
                        Trip33Failure.PermissionDenied -> browserPermissionHint ?: textFailurePermission
                        Trip33Failure.LocationUnavailable -> textFailureLocation
                        Trip33Failure.SignInRequired -> textFailureSignIn
                        Trip33Failure.ProviderUnavailable -> textFailureProvider
                        Trip33Failure.InvalidInput -> textFailureInvalid
                    }
                }
            } ?: validationMessage.takeIf { it.isNotBlank() }?.let { translatedMessage(it) },
            onSignIn = if (failure == Trip33Failure.SignInRequired) {
                { closeProposalFlow(); navigator.navigate(AuthScreenKey()) }
            } else null,
            modifier = proposalModifier,
        )
        return
    }

    if (failure != null && proposal == null && isDestinationActive && !pickingLiveOriginFromFailure && wildSearch == null) {
        Trip33FallbackContent(
            failure = failure,
            detail = failureMessage,
            requestSummary = requestSummary,
            originPoint = planner.originPlace?.point,
            pickingOrigin = pickingOrigin,
            enabled = !processingAction,
            onChooseMap = {
                pickingOrigin = true
                if (liveMap) {
                    liveDraft = null
                    originMessage = null
                    originMode = "pick"
                } else {
                    failureMessage = ""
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
                if (liveMap) {
                    closeProposalFlow()
                    performPrimaryAction()
                } else {
                    failureMessage = textSampleAddress
                }
            },
            onCancelPicking = { closeCurrentProposalScreen() },
            onSignIn = { closeProposalFlow(); navigator.navigate(AuthScreenKey()) },
            onWildMode = wildOffer?.let { offer -> { startWildMode(offer) } },
            sampleLabel = if (sampleOutcome != Trip33Sample.Normal) stringResource(Res.string.sample_label, sampleOutcome.name) else null,
            modifier = proposalModifier,
        )
        return
    }

    if (processingAction && activeState == null && pendingReviewId == null) {
        TripLoadingContent(
            liveRecenterRequest = liveRecenterRequest,
            origin = planner.origin,
            liveOrigin = wildSearch?.origin ?: planner.originPlace,
            originIsManual = wildSearch != null || planner.originIsManual,
            minutes = wildSearch?.minutes ?: boundedMinutes,
            transportSummary = joinWithAnd(transportLabels),
            onCancel = { closeCurrentProposalScreen() },
            wildWalkingPreference = wildSearch?.walkingPreference,
            modifier = proposalModifier,
        )
        return
    }

    if (proposal != null) {
        TripProposalContent(
            trip = proposal,
            generationError = failureMessage.takeIf { failure != null }?.let { translatedMessage(it) },
            scheduled = proposal.routedDurationSeconds != null,
            onRename = { name ->
                if (latestDestinationActive && !processingAction && proposalGuard.canStart(proposal.id) && name.isNotBlank()) {
                    proposalJson = Json.encodeToString(proposal.copy(title = name.trim()))
                }
            },
            onStart = {
                if (latestDestinationActive && !processingAction &&
                    proposalGuard.canStart(proposal.id) && pendingOpenTripId == null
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
        return
    }

    if (activeState != null && pendingOpenTripId == null) {
        ActiveMapContent(
            trip = activeState.trip,
            progress = (
                activeState.routeProgress ?: (activeState.elapsedMillis.toFloat() / TRIP_SIMULATION_DURATION_MILLIS)
            ).coerceIn(0f, 1f),
            actionsEnabled = isDestinationActive && !processingAction,
            mainOverview = true,
            onResume = { performPrimaryAction() },
            onFinish = {},
            onConfirmCancel = { _ -> },
            simulationEnabled = simulationEnabled,
            userPosition = if (simulationEnabled) null else location?.fix?.point,
            onRequestLocation = { location?.request() },
            locationState = when {
                simulationEnabled -> TripLocationState.Sample
                webPlatform && location?.fix?.accuracyMeters?.let {
                    it > TRIP_LOCATION_MAX_ACCURACY_METERS
                } == true -> TripLocationState.LowAccuracy
                location?.fix != null -> TripLocationState.Live
                else -> TripLocationState.NotTracking
            },
            modifier = modifier,
        )
        return
    }

    if (originMode != "planner" && isDestinationActive && activeState == null && pendingOpenTripId == null) {
        val draftX = originDraftX
        val draftY = originDraftY
        val draftOrigin = if (draftX != null && draftY != null) {
            TripPoint(stringResource(Res.string.origin_selected_point), draftX, draftY)
        } else {
            null
        }
        OriginSelectionContent(
            origin = if (originMode == "pick") draftOrigin else planner.origin,
            minutes = boundedMinutes,
            locationAccessOff = if (liveMap) location?.currentUpdate == LocationUpdate.PermissionDenied else planner.locationAccessOff,
            picking = originMode == "pick",
            draftLabel = liveDraft?.let { textPinned },
            enabled = canChangeInputs(),
            message = originMessage,
            onPick = { point ->
                if (canChangeInputs()) {
                    originDraftX = point.x
                    originDraftY = point.y
                    originMessage = null
                    originMode = "pick"
                }
            },
            onChooseMap = {
                liveDraft = null
                originDraftX = null
                originDraftY = null
                originMessage = null
                originMode = "pick"
            },
            onConfirm = {
                val pin = liveDraft
                if (canChangeInputs() && (pin != null || draftOrigin != null)) {
                    if (pin != null) plannerViewModel.setOrigin(Place(textPinned, pin))
                    else if (draftOrigin != null) plannerViewModel.setOrigin(draftOrigin)
                    closeProposalFlow()
                    clearValidation()
                }
            },
            onSearch = {
                originMessage = textSearchHint
            },
            onRetryLocation = {
                if (location != null) {
                    location.request { fix ->
                        if (originMode == "options" && canChangeInputs()) {
                            if (fix != null && location.containsPoint(fix.point)) {
                                plannerViewModel.useCurrentOrigin(Place(textCurrentLocation, fix.point))
                                proposalJson = null
                                clearValidation()
                                originMode = "planner"
                            } else {
                                originMessage = textUnavailableOrOutside
                            }
                        }
                    }
                } else {
                    originMessage = textSampleLocation
                }
            },
            onBack = {
                if (!browser) {
                    closeProposalFlow()
                } else {
                    liveDraft = null
                    originDraftX = null
                    originDraftY = null
                    originMessage = null
                    if (pickingLiveOriginFromFailure || originPickerFromMap) {
                        pickingOrigin = false
                        originMode = "planner"
                        originPickerFromMap = false
                    } else {
                        originMode = if (originMode == "pick") "options" else "planner"
                    }
                }
            },
            liveMapData = if (liveMap) {
                TransitMapData(
                    browsing = true,
                    pickerOpen = true,
                    interactive = canChangeInputs(),
                    pin = liveDraft,
                    onPick = if (canChangeInputs()) {
                        { point ->
                            if (location?.containsPoint?.invoke(point) == true) {
                                liveDraft = point
                                originMessage = null
                                originMode = "pick"
                            } else {
                                originMessage = textChooseInside
                            }
                        }
                    } else null,
                )
            } else null,
            modifier = modifier,
        )
        return
    }

    plannerPresentationState.SaveableStateProvider("main-planner") {
        MainPlannerContent(
            minutes = boundedMinutes,
            onMinutesChange = {
                if (canChangeInputs()) {
                    plannerViewModel.setMinutes(it)
                    clearValidation()
                }
            },
            transportTypes = transportTypes,
            selectedTransportIds = selectedTransportIds,
            selectedZonesByTransport = transportTypes
                .filter { it.usesRoutes }
                .associate { it.id to planner.zonesForTransport(it.id) },
            onToggleTransport = { id ->
                if (canChangeInputs()) {
                    plannerViewModel.toggleTransport(id, transportTypes.map { it.id }.toSet())
                    clearValidation()
                }
            },
            onToggleZone = { transportId, id ->
                if (canChangeInputs()) {
                    plannerViewModel.toggleZone(transportId, id)
                    clearValidation()
                }
            },
            walkingPreference = planner.walkingPreference,
            routeShape = planner.routeShape,
            onRouteShapeChange = if (backendGenerator != null) {
                { value -> if (canChangeInputs()) plannerViewModel.setRouteShape(value) }
            } else null,
            roundTrip = planner.roundTrip,
            onRoundTripChange = {
                if (canChangeInputs()) {
                    plannerViewModel.setRoundTrip(it)
                    clearValidation()
                }
            },
            bikeSpeedKmh = planner.bikeSpeedKmh,
            onBikeSpeedChange = { if (canChangeInputs()) plannerViewModel.setBikeSpeedKmh(it) },
            selectedAttractionIds = planner.selectedAttractionIds,
            onWalkingPreferenceChange = { if (canChangeInputs()) plannerViewModel.setWalkingPreference(it) },
            onToggleAttraction = { if (canChangeInputs()) plannerViewModel.toggleAttraction(it) },
            validationMessage = translatedMessage(validationMessage),
            actionLabel = pendingActionLabel ?: actionLabel,
            actionEnabled = isDestinationActive &&
                !processingAction && !recenterPending && generationJob?.isActive != true &&
                pendingOpenTripId == null &&
                actionHasCallback &&
                (
                    activeState != null ||
                        pendingReviewId != null ||
                        groupGate is PlannerGroupGate.JoinSharedTrip ||
                        (
                            groupGate == PlannerGroupGate.Open &&
                                (if (liveMap) planner.originPlace != null else generationBounds != null &&
                                    (planner.origin != null || routeFromSampleMap && planner.originPlace != null))
                        )
                ),
            inputsEnabled = canChangeInputs(),
            activeTripSummary = if (pendingOpenTripId != null) pendingSummary else activeSummary,
            pendingReviewSummary = if (pendingOpenTripId != null) null else completedSummary,
            groupNotice = groupNotice.takeIf { activeState == null && pendingReviewId == null },
            onPrimaryAction = { performPrimaryAction() },
            onOpenDetailedSettings = {
                if (canChangeInputs() && navigator.current == MainScreenKey) {
                    navigation.openSection(SettingsScreenKey)
                }
            },
            controlsVisible = isDestinationActive && pendingOpenTripId == null,
            onControlsHidden = { finishPlannerExit() },
            onMapViewportReady = { plannerSession.generationBounds = it },
            origin = planner.origin,
            liveOrigin = planner.originPlace,
            originIsManual = planner.originIsManual,
            originStatus = if (recenterPending) stringResource(Res.string.origin_finding) else recenterStatus ?: defaultOriginStatus,
            liveRecenterRequest = liveRecenterRequest,
            recenterPending = recenterPending,
            onRecenter = if (!liveMap || location == null) null else ({
                if (canChangeInputs() && recenterJob == null) {
                    recenterStatus = null
                    validationMessage = ""
                    recenterJob = generationScope.launch(start = CoroutineStart.LAZY) {
                        try {
                            val fix = location.awaitFreshFix()
                            if (latestDestinationActive && originMode == "planner") {
                                val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
                                val fresh = fix?.timestampEpochMillis?.let {
                                    now - it in 0L..LOCATION_FIX_MAX_AGE_MILLIS
                                } == true
                                when {
                                    !fresh -> recenterStatus = if (location.currentUpdate == LocationUpdate.PermissionDenied) {
                                        browserPermissionHint ?: textPermissionOff
                                    } else textStale
                                    !location.containsPoint(fix.point) -> recenterStatus = textOutside
                                    else -> {
                                        plannerViewModel.useCurrentOrigin(Place(textCurrentLocation, fix.point))
                                        liveRecenterRequest += 1
                                    }
                                }
                            }
                        } finally {
                            if (recenterJob === coroutineContext[Job]) recenterJob = null
                        }
                    }
                    recenterJob?.start()
                }
            }),
            onTapOrigin = { point ->
                if (canChangeInputs()) {
                    cancelRecenter()
                    liveDraft = null
                    originDraftX = point.x
                    originDraftY = point.y
                    originMessage = null
                    originPickerFromMap = true
                    originMode = "pick"
                }
            },
            onTapLiveOrigin = { point ->
                if (canChangeInputs()) {
                    cancelRecenter()
                    originDraftX = null
                    originDraftY = null
                    val supported = location?.containsPoint?.invoke(point) == true
                    liveDraft = point.takeIf { supported }
                    originMessage = if (supported) null else textChooseInside
                    originPickerFromMap = true
                    originMode = "pick"
                }
            },
            onEditOrigin = {
                if (canChangeInputs()) {
                    cancelRecenter()
                    liveDraft = null
                    originDraftX = null
                    originDraftY = null
                    originPickerFromMap = false
                    originMessage = null
                    originMode = "options"
                }
            },
            modifier = modifier,
        )
    }
}

/**
 * Collects automatic location updates for the planner's default origin and surfaces a timeout notice
 * when no reading arrives within [AUTOMATIC_ORIGIN_TIMEOUT_MILLIS].
 */
@Composable
private fun AutomaticOriginUpdatesEffect(
    location: PlannerLocation?,
    enabled: Boolean,
    canApplyFix: () -> Boolean,
    onStatusChanged: (String?) -> Unit,
    onDefaultOriginFound: (Place) -> Unit,
) {
    val browserPermissionHint = browserLocationPermissionHint()
    val textUnavailable = stringResource(Res.string.origin_unavailable)
    val textPermissionOff = stringResource(Res.string.origin_permission_off)
    val textOutside = stringResource(Res.string.origin_outside)
    val textCurrentLocation = stringResource(Res.string.origin_current_location)
    val latestCanApply by rememberUpdatedState(canApplyFix)
    val latestOnStatus by rememberUpdatedState(onStatusChanged)
    val latestOnFound by rememberUpdatedState(onDefaultOriginFound)

    // Web resources can be empty on the first frame. Collect the latest fix once
    // the labels are ready, and restart with fresh text after a language change.
    LaunchedEffect(location, enabled, browserPermissionHint, textCurrentLocation,
        textUnavailable, textPermissionOff, textOutside) {
        latestOnStatus(null)
        if (!enabled || location == null) return@LaunchedEffect
        if (textCurrentLocation.isBlank() || textUnavailable.isBlank() ||
            textPermissionOff.isBlank() || textOutside.isBlank()) return@LaunchedEffect
        val updates = location.automaticOriginUpdates ?: return@LaunchedEffect
        var resolvedStatus: String? = null
        val timeout = launch {
            delay(AUTOMATIC_ORIGIN_TIMEOUT_MILLIS)
            if (resolvedStatus == null) {
                resolvedStatus = textUnavailable
                latestOnStatus(resolvedStatus)
            }
        }
        try {
            updates.collect { update ->
                val usable = update is LocationUpdate.Fix && location.containsPoint(update.point)
                resolvedStatus = when (update) {
                    LocationUpdate.PermissionDenied -> browserPermissionHint ?: textPermissionOff
                    LocationUpdate.Unavailable -> textUnavailable
                    is LocationUpdate.Fix -> if (usable) null else textOutside
                }
                latestOnStatus(resolvedStatus)
                if (usable && latestCanApply()) {
                    timeout.cancel()
                    latestOnFound(Place(textCurrentLocation, update.point))
                }
            }
        } finally {
            timeout.cancel()
        }
    }
}
