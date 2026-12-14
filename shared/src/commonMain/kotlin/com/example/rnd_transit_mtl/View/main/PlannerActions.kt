package com.example.rnd_transit_mtl.View.main

import androidx.compose.ui.input.key.type
import com.example.rnd_transit_mtl.View.main.components.TripSearchSweepMillis
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerState
import com.example.rnd_transit_mtl.ViewModels.together.PlannerGroupGate
import com.example.rnd_transit_mtl.data.generation.TripGenerationBounds
import com.example.rnd_transit_mtl.data.generation.TripGenerationResult
import com.example.rnd_transit_mtl.data.generation.WildExploration
import com.example.rnd_transit_mtl.data.generation.WildModeOffer
import com.example.rnd_transit_mtl.data.trips.suggestTripName
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.navigation.CompassScreenKey
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.TogetherScreenKey
import com.example.rnd_transit_mtl.state.trip.TripActionResult
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val RECENT_DESTINATIONS_HISTORY_LIMIT = 10

/** Invalidate the request before cancelling its job so a late response cannot reopen a preview. */
internal fun PlannerScope.closeProposalFlow() {
    ui.compassGeneration = false
    preview.proposalGuard.cancel()
    ui.generationJob?.cancel()
    ui.generationJob = null
    ui.processingAction = false
    ui.proposalJson = null
    ui.failureName = null
    ui.failureMessage = ""
    ui.wildOfferJson = null
    ui.wildSearch = null
    ui.pickingOrigin = false
    ui.originMode = "planner"
    ui.originMessage = null
    ui.liveDraft = null
    ui.originDraftX = null
    ui.originDraftY = null
    ui.originPickerFromMap = false
}

internal fun PlannerScope.queueTripOpening(tripId: TripId) {
    ui.pendingActionLabel = status.actionLabel
    ui.pendingSummary = status.activeSummary ?: status.completedSummary
    ui.pendingOpenTripId = tripId
}

internal fun PlannerScope.finishPlannerExit() {
    val tripId = ui.pendingOpenTripId ?: return
    if (!latestDestinationActive) return

    // Resolve the current stored record after the actual animation finishes.
    val active = environment.tripsStore.activeTrip?.takeIf { it.id == tripId }
    val completed = environment.tripsStore.findCompleted(tripId)
    val handled = when {
        active != null -> latestOpenCurrentTrip?.invoke(active) == true
        completed != null -> latestOpenCompletedTrip?.invoke(tripId) == true
        else -> false
    }

    ui.pendingOpenTripId = null
    ui.pendingActionLabel = null
    ui.pendingSummary = null
    if (!handled) {
        ui.validationMessage = if (active == null && completed == null) {
            labels.tripGone
        } else {
            labels.tripPreserved
        }
    }
}

internal fun PlannerScope.canChangeInputs(): Boolean =
    latestDestinationActive && !ui.processingAction && ui.pendingOpenTripId == null

internal fun PlannerScope.clearValidation() {
    ui.validationMessage = ""
}

internal fun PlannerScope.startProposal(trip: Trip, openCompass: Boolean) {
    if (status.groupGate != PlannerGroupGate.Open) {
        // Only the group's host starts trips, from the planner or from Compass. This also stops a
        // preview made before joining a group.
        closeProposalFlow()
        ui.validationMessage = labels.hostOnly
        return
    }
    val result = preview.proposalGuard.start(environment.tripsStore, trip)
    ui.proposalJson = null
    if (result != TripActionResult.Applied) {
        ui.validationMessage = describeProposalStartFailure(result, labels.activeTripExists, labels.startFailed)
    } else if (openCompass) {
        environment.navigator.open(CompassScreenKey)
    } else {
        queueTripOpening(trip.id)
        if (environment.liveMap) finishPlannerExit()
    }
}

internal fun PlannerScope.cancelWildSearch() {
    preview.proposalGuard.cancel()
    ui.generationJob?.cancel()
    ui.generationJob = null
    ui.processingAction = false
    ui.wildSearch = null
}

internal fun PlannerScope.startWildMode(offer: WildModeOffer) {
    if (!latestDestinationActive || ui.processingAction || environment.tripsStore.activeTrip != null) return
    val token = preview.proposalGuard.begin()
    ui.processingAction = true
    ui.wildSearch = offer
    ui.generationJob = generationScope.launch {
        try {
            val destination = offer.destinations.random()
            // Show one normal search sweep even when choosing an eligible point locally.
            delay(TripSearchSweepMillis)
            val title = suggestTripName(environment.tripsStore, environment.cloudTrips, preview.proposal?.title)
            if (latestDestinationActive && environment.tripsStore.activeTrip == null &&
                environment.tripsStore.pendingReviewTripId == null && preview.proposalGuard.complete(token, null)
            ) {
                plannerSession.wildExploration = WildExploration(
                    origin = offer.origin,
                    destination = destination,
                    startedAtMillis = Clock.System.now().toEpochMilliseconds(),
                    plannedMinutes = offer.minutes,
                    walkingPreference = offer.walkingPreference,
                    title = title,
                )
                ui.failureName = null
                ui.failureMessage = ""
                ui.wildOfferJson = null
            }
        } finally {
            if (preview.proposalGuard.isCurrent(token)) {
                ui.processingAction = false
                ui.wildSearch = null
            }
        }
    }
}

// A browser submit can commit a focused input in the same event, before recomposition.
internal fun PlannerScope.performPrimaryAction(planner: MainPlannerState = plannerViewModel.uiState.value) {
    val boundedMinutes = Trip.coercePlannedMinutes(planner.minutes)
    if (!latestDestinationActive || ui.processingAction || ui.recenterJob != null || ui.generationJob?.isActive == true || ui.pendingOpenTripId != null) {
        return
    }
    if (onReturnToMap != null && environment.navigator.current != CompassScreenKey) return
    environment.tripsStore.activeTrip?.let { active ->
        if (latestOpenCurrentTrip != null) {
            queueTripOpening(active.id)
            if (environment.liveMap) finishPlannerExit()
        } else {
            ui.validationMessage = labels.currentNavUnavailable
        }
        return
    }
    environment.tripsStore.pendingReviewTripId?.let { completedId ->
        if (latestOpenCompletedTrip != null) {
            queueTripOpening(completedId)
        } else {
            ui.validationMessage = labels.completedNavUnavailable
        }
        return
    }
    when (status.groupGate) {
        PlannerGroupGate.Open -> Unit
        is PlannerGroupGate.WaitForHost, PlannerGroupGate.WaitForOthersToFinish -> return
        is PlannerGroupGate.JoinSharedTrip -> {
            if (environment.navigator.current == MainScreenKey) environment.navigator.open(TogetherScreenKey)
            return
        }
    }

    val token = preview.proposalGuard.begin()
    ui.failureName = null
    ui.failureMessage = ""
    ui.wildOfferJson = null
    ui.validationMessage = ""
    ui.processingAction = true

    val modes = transportTypes
        .filter { it.id in planner.selectedTransportIds }
        .joinToString(" + ") { type -> transportNames[type.id] ?: type.label }
    ui.requestSummary = "${labels.boundedMinutes} · $modes · " +
        (planner.originPlace?.label ?: planner.origin?.label ?: labels.chooseStart)

    ui.generationJob = generationScope.launch {
        generateProposal(planner, boundedMinutes, token)
    }
}

/** Only the request that owns the guard may publish an error or dismiss the loading UI. */
private suspend fun PlannerScope.generateProposal(planner: MainPlannerState, boundedMinutes: Int, token: Long) {
    fun fail(kind: Trip33Failure, message: String = "", offer: WildModeOffer? = null) {
        if (preview.proposalGuard.complete(token, null)) {
            ui.failureName = kind.name
            ui.wildOfferJson = offer?.takeIf { environment.liveMap }?.let { Json.encodeToString(it) }
            ui.failureMessage = if (preview.proposal != null) {
                message.ifBlank { labels.noNewTrip }
            } else message
        }
    }

    try {
        when (
            val prepared = prepareTripGenerationInput(
                planner = planner,
                boundedMinutes = boundedMinutes,
                liveMap = environment.liveMap,
                generationBounds = generationBounds ?: if (onReturnToMap != null) TripGenerationBounds() else null,
                location = environment.location,
                transportTypes = transportTypes,
                suggestTitle = { suggestTripName(environment.tripsStore, environment.cloudTrips, preview.proposal?.title) },
                sampleOutcome = sampleOutcome,
                onDefaultOriginResolved = {
                    plannerViewModel.setDefaultOrigin(it)
                    ui.liveRecenterRequest += 1
                },
                routeFromSampleMap = routeFromSampleMap,
                paceSpeeds = environment.paceSpeeds,
            )
        ) {
            is PreparedTripGeneration.Failed -> fail(prepared.kind, prepared.message)
            is PreparedTripGeneration.Ready -> {
                val generated = executeTripGeneration(
                    ready = prepared,
                    liveMap = environment.liveMap,
                    backendGenerator = environment.backendGenerator,
                    mockGenerator = environment.generator,
                    tripsStore = environment.tripsStore,
                    transportTypes = transportTypes,
                    transportRoutes = transportRoutes,
                    previousDestinations = plannerSession.previousDestinations,
                )
                when (generated) {
                    is TripGenerationResult.Success -> {
                        acceptProposal(token, generated.trip)
                    }

                    is TripGenerationResult.InvalidInput -> fail(Trip33Failure.InvalidInput, generated.message)
                    TripGenerationResult.IdUnavailable -> fail(
                        Trip33Failure.InvalidInput,
                        labels.idUnavailable,
                    )
                    TripGenerationResult.NoRoute -> fail(Trip33Failure.NoRoute)
                    is TripGenerationResult.UnlinkedWalkingOrigin -> fail(
                        Trip33Failure.UnlinkedWalkingOrigin, offer = generated.offer,
                    )
                    TripGenerationResult.GuestSignInUnavailable -> fail(
                        Trip33Failure.SignInRequired, labels.guestUnavailable,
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
        fail(Trip33Failure.ProviderUnavailable, labels.requestFailed)
    } finally {
        if (preview.proposalGuard.isCurrent(token) || ui.compassGeneration) {
            ui.processingAction = false
            ui.compassGeneration = false
        }
    }
}

/** Record a destination only if its request still belongs to the visible tab. */
private fun PlannerScope.acceptProposal(token: Long, trip: Trip) {
    val stillOnCompass = onReturnToMap == null || environment.navigator.current == CompassScreenKey
    if (latestDestinationActive && stillOnCompass &&
        preview.proposalGuard.complete(token, trip.id)
    ) {
        plannerSession.previousDestinations = (
            plannerSession.previousDestinations +
                Json.encodeToString(trip.destination.point)
        ).takeLast(RECENT_DESTINATIONS_HISTORY_LIMIT)
        if (onReturnToMap != null || ui.compassGeneration) {
            startProposal(trip, openCompass = true)
        } else {
            ui.proposalJson = Json.encodeToString(trip)
        }
    }
}

internal fun PlannerScope.closeCurrentProposalScreen() {
    when {
        !environment.browser -> {
            closeProposalFlow()
            onReturnToMap?.invoke()
        }
        ui.wildSearch != null -> cancelWildSearch()
        ui.pickingOrigin -> ui.pickingOrigin = false
        else -> closeProposalFlow()
    }
}
