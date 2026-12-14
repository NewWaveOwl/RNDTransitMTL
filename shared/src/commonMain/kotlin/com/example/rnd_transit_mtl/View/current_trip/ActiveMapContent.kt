/*
 * Main author(s): Artiom (91%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (live group trips #122; OTP routing #75), ~5% of the lines
 */

package com.example.rnd_transit_mtl.View.current_trip

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.data.trips.LocalCloudTrips
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.ViewModels.together.SharingStatus
import com.example.rnd_transit_mtl.model.group.GroupMapMarker
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripJourneyKind
import com.example.rnd_transit_mtl.model.trip.compactGuidanceAt
import com.example.rnd_transit_mtl.model.trip.guidanceAt
import com.example.rnd_transit_mtl.ui.global_ui_ellements.location.LocationAccuracyNotice
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.rememberAnimatedMapPosition
import com.example.rnd_transit_mtl.ui.global_ui_ellements.transitions.tripPanelEntrance
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.TripSheetMinimumHeight
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.rememberTripSheetMotion
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.rememberTripSheetNestedScrollConnection
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.layout.LocalPhoneDirectionsLayout
import com.example.rnd_transit_mtl.layout.PhonePageNavigationClearance
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.rnd_recenter
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.model.trip.GuidanceText

// Layout settings — fraction and dp dimensions for the active map viewport overlays.
// Sheet and directions-banner settings live in ActiveMapBottomSheet.kt and ActiveMapDirectionsBanner.kt.
private const val ActiveMapPanelMaximumHeightFraction = 0.56f
private val ActiveMapRecenterSize = 48.dp
private val ActiveMapBadgePadding = 16.dp
private val ActiveMapBadgeCornerRadius = 16.dp

/**
 * Optional presentation override for provider or preview instructions.
 * With no override, the panel derives guidance from the saved trip legs.
 *
 * @property title Routing instruction heading.
 * @property detail Routing instruction details.
 * @property showLeftTurnIcon Whether to use the exported instruction icon.
 * @property nextAction Upcoming manoeuvre or section transition, when supplied.
 */
data class ActiveMapInstruction(
    val title: String,
    val detail: String,
    val showLeftTurnIcon: Boolean = false,
    val nextAction: String? = null,
)

/** Explicit location availability; NotTracking is a paused route, not a GPS error. */
enum class TripLocationState {
    Sample,
    Stale,
    Missing,
    NotTracking,
    Live,
    LastKnown,
    LowAccuracy,
    MatchedLowAccuracy,
    Waiting,
    PermissionDenied,
}

/**
 * Shared active-trip/overview map with explicit completion and confirmed cancellation.
 *
 * @param trip Stored trip whose identity and route remain unchanged.
 * @param progress Estimated fraction from 0 to 1; invalid values display as zero.
 * @param actionsEnabled Whether lifecycle and navigation permit interaction.
 * @param onFinish Finishes the demo early, or requests review after completion.
 * @param onConfirmCancel Cancels only after confirmation; true when the user chose to save the trip to History.
 * @param modifier Parent layout constraints.
 * @param instruction Real routing instructions, or null for mock routes.
 * @param staleMessage Real location warning, or null when unavailable.
 * @param operationMessage Feedback from a trip operation.
 * @param mainOverview Whether to show the Main resume presentation.
 * @param onResume Opens the same stored trip.
 * @param onShowInformation Opens the existing information dialog.
 * @param locationState Explicit sample, stale, or missing location state.
 * @param sampleStateLabel Optional fixture label, never inferred from provider errors.
 * @param simulationEnabled Whether to label playback and offer the simulated finish action.
 * @param userPosition Measured location or an explicitly labelled estimate along the route.
 * @param onRequestLocation Requests a fresh reading or permission for recentering.
 * @param userUncertaintyMeters Optional uncertainty radius in metres around [userPosition].
 * @param groupMarkers Other group members on the map; empty for a solo trip.
 * @param groupSharing Whether the user's position goes to the group; Off shows no line.
 * @param onStopSharing Stops sharing the user's position.
 * @param onResumeSharing Shares it again.
 */
@Composable
fun ActiveMapContent(
    trip: Trip,
    progress: Float,
    actionsEnabled: Boolean,
    onFinish: () -> Unit,
    onConfirmCancel: (keepInHistory: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    instruction: ActiveMapInstruction? = null,
    staleMessage: String? = null,
    operationMessage: String? = null,
    mainOverview: Boolean = false,
    onResume: () -> Unit = {},
    onShowInformation: () -> Unit = {},
    locationState: TripLocationState = TripLocationState.Sample,
    sampleStateLabel: String? = null,
    simulationEnabled: Boolean = true,
    userPosition: GeoPoint? = null,
    onRequestLocation: () -> Unit = {},
    userUncertaintyMeters: Double? = null,
    groupMarkers: List<GroupMapMarker> = emptyList(),
    groupSharing: SharingStatus = SharingStatus.Off,
    onStopSharing: () -> Unit = {},
    onResumeSharing: () -> Unit = {},
) {
    val fraction = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    val completed = fraction >= 1f
    val renderedUserPosition = rememberAnimatedMapPosition(userPosition.takeUnless { simulationEnabled })
    val positionAvailable = if (simulationEnabled) {
        locationState == TripLocationState.Sample || locationState == TripLocationState.Stale
    } else {
        userPosition != null
    }
    val browser = com.example.rnd_transit_mtl.layout.LocalBrowserPlatform.current
    val density = LocalDensity.current
    val directionsLayout = LocalPhoneDirectionsLayout.current?.takeIf { !mainOverview && it.tripId == trip.id }
    val positionLabel = resolvePositionLabel(sampleStateLabel, simulationEnabled, locationState, userPosition, browser)

    var followPosition by rememberSaveable(trip.id) { mutableStateOf(false) }
    var retainedMapProgress by rememberSaveable(trip.id) { mutableFloatStateOf(fraction) }

    LaunchedEffect(fraction, locationState, simulationEnabled) {
        if (locationState == TripLocationState.Sample || !simulationEnabled) {
            retainedMapProgress = fraction
        }
    }

    val guidanceText = rememberGuidanceText()
    val guidance = trip.guidanceAt(retainedMapProgress, guidanceText)
    val currentInstruction = instruction ?: ActiveMapInstruction(
        title = guidance.section,
        detail = guidance.currentAction,
        showLeftTurnIcon = guidance.nextIsLeftTurn,
        nextAction = guidance.nextAction,
    )
    var directionsExpanded by rememberSaveable(trip.id.value) { mutableStateOf(false) }
    val compactInstruction = resolveCompactInstruction(
        instruction = instruction,
        trip = trip,
        retainedMapProgress = retainedMapProgress,
        simulationEnabled = simulationEnabled,
        locationState = locationState,
        userPosition = userPosition,
        guidanceText = guidanceText,
    )

    val directions: @Composable () -> Unit = {
        if (!mainOverview) {
            ActiveMapDirectionsBanner(
                legIndex = guidance.legIndex,
                compactInstruction = compactInstruction,
                currentInstruction = currentInstruction,
                expanded = directionsExpanded,
                actionsEnabled = actionsEnabled,
                onToggleExpanded = { directionsExpanded = !directionsExpanded },
                flushToTop = directionsLayout != null,
                modifier = if (directionsLayout == null) Modifier else Modifier.onSizeChanged {
                    directionsLayout.height = with(density) { it.height.toDp() }
                },
            )
        }
    }
    if (com.example.rnd_transit_mtl.layout.LocalBrowserLayout.current) {
        WebActiveTripContent(
            trip = trip, progress = fraction, retainedMapProgress = retainedMapProgress,
            enabled = actionsEnabled, onFinish = onFinish,
            onCancel = onConfirmCancel, overview = mainOverview, onResume = onResume, onInfo = onShowInformation,
            simulation = simulationEnabled, position = renderedUserPosition, onLocation = onRequestLocation,
            message = operationMessage, modifier = modifier, positionAvailable = positionAvailable,
            userUncertaintyMeters = userUncertaintyMeters, positionLabel = positionLabel,
            mapHeader = {
                directions()
                if (!mainOverview) ActiveMapLocationWarning(locationState, staleMessage)
            },
        )
        return
    }

    var confirmingFinish by rememberSaveable(trip.id) { mutableStateOf(false) }
    LaunchedEffect(completed, simulationEnabled) {
        if (completed || !simulationEnabled && trip.journey?.kind != TripJourneyKind.Return) {
            confirmingFinish = false
        }
    }

    var confirmingCancel by rememberSaveable(trip.id) { mutableStateOf(false) }
    // Completion can happen while confirmation is open.
    LaunchedEffect(completed) {
        if (completed) confirmingCancel = false
    }

    val liveMap = LocalTransitMap.current != null
    var headerHeight by remember { mutableIntStateOf(0) }
    var panelHeight by remember { mutableIntStateOf(0) }
    var recenterRequest by remember(trip.id) { mutableIntStateOf(0) }
    // Save the continuous position independently for each trip.
    var panelExpansion by rememberSaveable(trip.id.value) { mutableFloatStateOf(1f) }
    val panelScroll = rememberScrollState()

    BoxWithConstraints(modifier.fillMaxSize()) {
        val panelMaxHeight = maxHeight * ActiveMapPanelMaximumHeightFraction
        val panelMinHeight = TripSheetMinimumHeight.coerceAtMost(panelMaxHeight)
        val panelRangePx = with(density) { (panelMaxHeight - panelMinHeight).toPx() }
        val panelVisibleHeight = panelMinHeight + (panelMaxHeight - panelMinHeight) * panelExpansion
        val mapInteractive = actionsEnabled && !confirmingCancel && !confirmingFinish
        val motion = key(trip.id) { rememberTripSheetMotion(mapInteractive, panelRangePx) }
        val resizePanel: (Float) -> Float = { delta ->
            if (mapInteractive && panelRangePx > 0f) {
                motion.stop()
                val previous = panelExpansion
                panelExpansion = (previous - delta / panelRangePx).coerceIn(0f, 1f)
                (previous - panelExpansion) * panelRangePx
            } else 0f
        }
        val flingPanel: (Float) -> Unit = { velocity ->
            motion.fling(panelExpansion, velocity) { panelExpansion = it }
        }
        val latestResizePanel by rememberUpdatedState(resizePanel)
        val panelNestedScroll = rememberTripSheetNestedScrollConnection(
            canScrollBackward = { panelScroll.canScrollBackward },
            dragEnabled = mapInteractive,
            panelExpansion = panelExpansion,
            resizePanel = resizePanel,
            flingPanel = flingPanel,
        )

        ActiveMapSurface(
            liveMap = liveMap,
            trip = trip,
            retainedMapProgress = retainedMapProgress,
            positionAvailable = positionAvailable,
            renderedUserPosition = renderedUserPosition,
            userUncertaintyMeters = userUncertaintyMeters,
            simulationEnabled = simulationEnabled,
            recenterRequest = recenterRequest,
            followPosition = followPosition,
            mapInteractive = mapInteractive,
            topInset = with(density) { headerHeight.toDp() },
            bottomInset = with(density) { panelHeight.toDp() },
            onManualCameraMove = { followPosition = false },
            groupMarkers = groupMarkers,
        )

        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                Column(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .onSizeChanged { headerHeight = it.height }
                        .tripPanelEntrance(liveMap, fromBottom = false),
                ) {
                    directions()
                    if (directionsLayout != null) Spacer(Modifier.height(PhonePageNavigationClearance))

                    // The trip sheet owns the live trip name. Only show map-specific status here.
                    val badge = if (simulationEnabled) {
                        stringResource(Res.string.trip_sample_reference, trip.title) +
                            positionLabel?.let { " · $it" }.orEmpty()
                    } else positionLabel
                    if (badge != null) {
                        Surface(
                            modifier = Modifier.padding(ActiveMapBadgePadding),
                            color = TransitWhite,
                            shape = RoundedCornerShape(ActiveMapBadgeCornerRadius),
                        ) {
                            Text(
                                badge,
                                color = TransitMain,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }

                    if (!simulationEnabled) {
                        LocationAccuracyNotice(
                            modifier = Modifier.padding(horizontal = ActiveMapBadgePadding),
                            enabled = actionsEnabled,
                        )
                    }
                    if (!mainOverview) {
                        ActiveMapLocationWarning(locationState = locationState, staleMessage = staleMessage)
                        GroupSharingNotice(
                            status = groupSharing,
                            enabled = actionsEnabled,
                            onStop = onStopSharing,
                            onResume = onResumeSharing,
                        )
                    }
                }

                Image(
                    painterResource(Res.drawable.rnd_recenter),
                    contentDescription = stringResource(Res.string.recenter_on_position),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 12.dp)
                        .size(ActiveMapRecenterSize)
                        .clickable(
                            enabled = mapInteractive && (positionAvailable || !simulationEnabled),
                            role = Role.Button,
                        ) {
                            followPosition = true
                            recenterRequest++
                            if (!simulationEnabled) onRequestLocation()
                        },
                )

                if (!liveMap) {
                    Text(
                        stringResource(Res.string.map_attribution_sample),
                        color = TransitComplementary,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .background(TransitWhite, RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
            }

            ActiveMapBottomSheet(
                trip = trip,
                fraction = fraction,
                completed = completed,
                mainOverview = mainOverview,
                simulationEnabled = simulationEnabled,
                locationState = locationState,
                operationMessage = operationMessage,
                actionsEnabled = actionsEnabled,
                mapInteractive = mapInteractive,
                liveMap = liveMap,
                panelVisibleHeight = panelVisibleHeight,
                panelMaxHeight = panelMaxHeight,
                panelExpansion = panelExpansion,
                panelScroll = panelScroll,
                panelNestedScroll = panelNestedScroll,
                onResizePanel = { latestResizePanel(it) },
                onPanelDragStart = motion::stop,
                onPanelDragStop = flingPanel,
                onPanelHeightChanged = { panelHeight = it },
                onResume = onResume,
                onPrimaryFinishAction = {
                    if (completed) onFinish()
                    else {
                        confirmingCancel = false
                        confirmingFinish = true
                    }
                },
                onRequestCancel = {
                    confirmingFinish = false
                    confirmingCancel = true
                },
                onShowInformation = onShowInformation,
            )
        }
    }

    val alwaysSaveCancellation = LocalCloudTrips.current != null
    if (confirmingCancel && !completed) {
        CancelTripConfirmationDialog(
            tripTitle = trip.title,
            alwaysSaveCancellation = alwaysSaveCancellation,
            actionsEnabled = actionsEnabled,
            onConfirmCancel = { keepInHistory ->
                confirmingCancel = false
                onConfirmCancel(keepInHistory)
            },
            onDismiss = { confirmingCancel = false },
        )
    }

    if (confirmingFinish && !completed && (simulationEnabled || trip.journey?.kind == TripJourneyKind.Return)) {
        FinishTripConfirmationDialog(
            isReturnTrip = trip.journey?.kind == TripJourneyKind.Return,
            actionsEnabled = actionsEnabled,
            onConfirmFinish = {
                confirmingFinish = false
                onFinish()
            },
            onDismiss = { confirmingFinish = false },
        )
    }
}

/** Resolves the status suffix shown on the top-left trip badge for live location states. */
@Composable
private fun resolvePositionLabel(
    sampleStateLabel: String?,
    simulationEnabled: Boolean,
    locationState: TripLocationState,
    userPosition: GeoPoint?,
    browser: Boolean,
): String? = sampleStateLabel ?: when {
    !simulationEnabled && browser && (locationState == TripLocationState.LowAccuracy ||
        locationState == TripLocationState.MatchedLowAccuracy) -> if (userPosition == null) {
        stringResource(Res.string.location_low_accuracy)
    } else {
        stringResource(Res.string.location_approximate_low)
    }
    !simulationEnabled && locationState == TripLocationState.LastKnown -> stringResource(Res.string.location_last_known)
    !simulationEnabled && locationState == TripLocationState.LowAccuracy -> stringResource(Res.string.location_low_gps)
    !simulationEnabled && locationState == TripLocationState.MatchedLowAccuracy -> stringResource(Res.string.location_estimated_low_gps)
    !simulationEnabled && locationState == TripLocationState.PermissionDenied && userPosition != null -> stringResource(Res.string.location_last_known)
    !simulationEnabled && locationState == TripLocationState.Stale && userPosition != null -> stringResource(Res.string.location_paused)
    else -> null
}

/** Resolves the compact single-line instruction displayed in the directions banner header. */
@Composable
private fun resolveCompactInstruction(
    instruction: ActiveMapInstruction?,
    trip: Trip,
    retainedMapProgress: Float,
    simulationEnabled: Boolean,
    locationState: TripLocationState,
    userPosition: GeoPoint?,
    guidanceText: GuidanceText,
): String = instruction?.detail ?: when {
    !simulationEnabled && userPosition == null -> when (locationState) {
        TripLocationState.PermissionDenied -> stringResource(Res.string.location_allow_for_directions)
        TripLocationState.NotTracking -> stringResource(Res.string.trip_route)
        else -> stringResource(Res.string.trip_finding_location)
    }
    else -> trip.compactGuidanceAt(retainedMapProgress, userPosition, guidanceText)
}
