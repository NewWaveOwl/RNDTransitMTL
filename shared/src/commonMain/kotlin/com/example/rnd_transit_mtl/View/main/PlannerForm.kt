package com.example.rnd_transit_mtl.View.main

import androidx.compose.runtime.Composable
import com.example.rnd_transit_mtl.ViewModels.together.PlannerGroupGate
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.model.trip.TripPoint
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.SettingsScreenKey
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import com.example.rnd_transit_mtl.ui.language.stringResource
import com.example.rnd_transit_mtl.ui.language.translatedMessage
import rnd_transit_mtl.shared.generated.resources.*

/** Keep the draft pin independent of the committed origin until confirmation. */
@Composable
internal fun PlannerScope.OriginPicker() {
    val draftX = ui.originDraftX
    val draftY = ui.originDraftY
    val draftOrigin = if (draftX != null && draftY != null) {
        TripPoint(stringResource(Res.string.origin_selected_point), draftX, draftY)
    } else {
        null
    }
    OriginSelectionContent(
        origin = if (ui.originMode == "pick") draftOrigin else planner.origin,
        minutes = boundedMinutes,
        locationAccessOff = if (environment.liveMap) environment.location?.currentUpdate == LocationUpdate.PermissionDenied else planner.locationAccessOff,
        picking = ui.originMode == "pick",
        draftLabel = ui.liveDraft?.let { labels.pinned },
        enabled = canChangeInputs(),
        message = ui.originMessage,
        onPick = { point ->
            if (canChangeInputs()) {
                ui.originDraftX = point.x
                ui.originDraftY = point.y
                ui.originMessage = null
                ui.originMode = "pick"
            }
        },
        onChooseMap = {
            ui.liveDraft = null
            ui.originDraftX = null
            ui.originDraftY = null
            ui.originMessage = null
            ui.originMode = "pick"
        },
        onConfirm = {
            val pin = ui.liveDraft
            if (canChangeInputs() && (pin != null || draftOrigin != null)) {
                if (pin != null) plannerViewModel.setOrigin(Place(labels.pinned, pin))
                else if (draftOrigin != null) plannerViewModel.setOrigin(draftOrigin)
                closeProposalFlow()
                clearValidation()
            }
        },
        onSearch = {
            ui.originMessage = labels.searchHint
        },
        onRetryLocation = {
            if (environment.location != null) {
                environment.location.request { fix ->
                    if (ui.originMode == "options" && canChangeInputs()) {
                        if (fix != null && environment.location.containsPoint(fix.point)) {
                            plannerViewModel.useCurrentOrigin(Place(labels.currentLocation, fix.point))
                            ui.proposalJson = null
                            clearValidation()
                            ui.originMode = "planner"
                        } else {
                            ui.originMessage = labels.unavailableOrOutside
                        }
                    }
                }
            } else {
                ui.originMessage = labels.sampleLocation
            }
        },
        onBack = {
            if (!environment.browser) {
                closeProposalFlow()
            } else {
                ui.liveDraft = null
                ui.originDraftX = null
                ui.originDraftY = null
                ui.originMessage = null
                if (pickingLiveOriginFromFailure || ui.originPickerFromMap) {
                    ui.pickingOrigin = false
                    ui.originMode = "planner"
                    ui.originPickerFromMap = false
                } else {
                    ui.originMode = if (ui.originMode == "pick") "options" else "planner"
                }
            }
        },
        liveMapData = if (environment.liveMap) {
            TransitMapData(
                browsing = true,
                pickerOpen = true,
                interactive = canChangeInputs(),
                pin = ui.liveDraft,
                onPick = if (canChangeInputs()) {
                    { point ->
                        if (environment.location?.containsPoint?.invoke(point) == true) {
                            ui.liveDraft = point
                            ui.originMessage = null
                            ui.originMode = "pick"
                        } else {
                            ui.originMessage = labels.chooseInside
                        }
                    }
                } else null,
            )
        } else null,
        modifier = modifier,
    )
}

/** Retain the form's scroll and input state while a proposal covers it. */
@Composable
internal fun PlannerScope.PlannerForm() {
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
            onRouteShapeChange = if (environment.backendGenerator != null) {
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
            validationMessage = translatedMessage(ui.validationMessage),
            actionLabel = ui.pendingActionLabel ?: status.actionLabel,
            actionEnabled = isDestinationActive &&
                !ui.processingAction && !recenterPending && ui.generationJob?.isActive != true &&
                ui.pendingOpenTripId == null &&
                status.actionHasCallback &&
                (
                    status.activeState != null ||
                        status.pendingReviewId != null ||
                        status.groupGate is PlannerGroupGate.JoinSharedTrip ||
                        (
                            status.groupGate == PlannerGroupGate.Open &&
                                (if (environment.liveMap) planner.originPlace != null else generationBounds != null &&
                                    (planner.origin != null || routeFromSampleMap && planner.originPlace != null))
                        )
                ),
            inputsEnabled = canChangeInputs(),
            activeTripSummary = if (ui.pendingOpenTripId != null) ui.pendingSummary else status.activeSummary,
            pendingReviewSummary = if (ui.pendingOpenTripId != null) null else status.completedSummary,
            groupNotice = status.groupNotice.takeIf { status.activeState == null && status.pendingReviewId == null },
            onPrimaryAction = { performPrimaryAction() },
            onOpenDetailedSettings = {
                if (canChangeInputs() && environment.navigator.current == MainScreenKey) {
                    environment.navigation.openSection(SettingsScreenKey)
                }
            },
            controlsVisible = isDestinationActive && ui.pendingOpenTripId == null,
            onControlsHidden = { finishPlannerExit() },
            onMapViewportReady = { plannerSession.generationBounds = it },
            origin = planner.origin,
            liveOrigin = planner.originPlace,
            originIsManual = planner.originIsManual,
            originStatus = if (recenterPending) stringResource(Res.string.origin_finding) else ui.recenterStatus ?: ui.defaultOriginStatus,
            liveRecenterRequest = ui.liveRecenterRequest,
            recenterPending = recenterPending,
            onRecenter = if (!environment.liveMap || environment.location == null) null else ({ recenter(environment.location) }),
            onTapOrigin = { point ->
                if (canChangeInputs()) {
                    cancelRecenter()
                    ui.liveDraft = null
                    ui.originDraftX = point.x
                    ui.originDraftY = point.y
                    ui.originMessage = null
                    ui.originPickerFromMap = true
                    ui.originMode = "pick"
                }
            },
            onTapLiveOrigin = { point ->
                if (canChangeInputs()) {
                    cancelRecenter()
                    ui.originDraftX = null
                    ui.originDraftY = null
                    val supported = environment.location?.containsPoint?.invoke(point) == true
                    ui.liveDraft = point.takeIf { supported }
                    ui.originMessage = if (supported) null else labels.chooseInside
                    ui.originPickerFromMap = true
                    ui.originMode = "pick"
                }
            },
            onEditOrigin = {
                if (canChangeInputs()) {
                    cancelRecenter()
                    ui.liveDraft = null
                    ui.originDraftX = null
                    ui.originDraftY = null
                    ui.originPickerFromMap = false
                    ui.originMessage = null
                    ui.originMode = "options"
                }
            },
            modifier = modifier,
        )
    }
}
