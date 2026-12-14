/*
 * Main author(s): Artiom (53%), Jimmy (34%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (compass #116) and mockup-based UI (#79), ~20% of the lines
 */

package com.example.rnd_transit_mtl.View.compass

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rnd_transit_mtl.ViewModels.compass.CompassHeading
import com.example.rnd_transit_mtl.ViewModels.compass.CompassState
import com.example.rnd_transit_mtl.ViewModels.compass.CompassViewModel
import com.example.rnd_transit_mtl.data.location.browserLocationPermissionHint
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.math.roundToInt
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.View.main.ProposalButton
import com.example.rnd_transit_mtl.View.main.TripSearchPanel
import com.example.rnd_transit_mtl.View.main.WildModeLabel
import com.example.rnd_transit_mtl.View.main.WildModeRecovery
import com.example.rnd_transit_mtl.ViewModels.compass.compassFreshnessTicks
import com.example.rnd_transit_mtl.ViewModels.compass.freshDegrees
import com.example.rnd_transit_mtl.data.generation.WildExploration
import com.example.rnd_transit_mtl.data.location.LocalBrowserLocationPermissionHint
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.layout.LocalBrowserPlatform
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.geo.normalizeBearing
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitSelected
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.language.joinWithAnd
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat
import com.example.rnd_transit_mtl.ui.theme.PhonePageInset
import com.example.rnd_transit_mtl.ui.theme.PhoneSectionSpacing
import com.example.rnd_transit_mtl.ui.theme.PhoneTouchTarget
import kotlin.time.Clock
import kotlinx.coroutines.flow.map

// Layout settings — dp padding, spacing, and maximum dial width for the compass presentation.
private val CompassDialMaximumWidth = 420.dp

private val NoDeviceHeading = flowOf<CompassHeading?>(null)

internal val LocalCompassHeadings = staticCompositionLocalOf { NoDeviceHeading }
internal val LocalBrowserCompassPermission = staticCompositionLocalOf<(() -> Unit)?> { null }

internal val LocalCompassControlsVisible = staticCompositionLocalOf { false }
internal val LocalSetCompassControlsVisible = staticCompositionLocalOf<((Boolean) -> Unit)?> { null }

/**
 * Compass presentation keeping destination names private.
 *
 * @param activeTrip Current active trip when available, or null when browsing without a trip.
 * @param headings Latest true-north heading, or null when unavailable.
 * @param controlsVisible Whether the bottom action drawer and heading copy are revealed.
 * @param onOpenMap Called when the user switches back to the map screen.
 * @param onFinishTrip Optional callback to finish the active trip.
 * @param onOpenPresets Optional callback to open trip presets when no trip is active.
 * @param modifier Configuration applied to the root column.
 * @param onReturnHeading When opened by a deep link, returns the fresh device heading in degrees or null.
 */
@Composable
internal fun CompassScreen(
    activeTrip: Trip? = null,
    headings: Flow<CompassHeading?> = LocalCompassHeadings.current,
    controlsVisible: Boolean = LocalCompassControlsVisible.current,
    onOpenMap: () -> Unit = {},
    onFinishTrip: (() -> Unit)? = null,
    onOpenPresets: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    plannedMinutes: Int? = null,
    transportLabels: List<String> = emptyList(),
    onGenerate: (() -> Unit)? = null,
    searching: Boolean = false,
    onCancelSearch: () -> Unit = {},
    searchError: String? = null,
    onSignIn: (() -> Unit)? = null,
    simulatedPosition: GeoPoint? = null,
    simulationActionLabel: String = stringResource(Res.string.compass_simulate_trip),
    onToggleSimulation: (() -> Unit)? = null,
    completedTripAvailable: Boolean = false,
    wildWalkingPreference: String? = null,
    onChooseNewStart: (() -> Unit)? = null,
    onWildMode: (() -> Unit)? = null,
    wildExploration: WildExploration? = null,
    onEndWildMode: (() -> Unit)? = null,
    onReturnHeading: ((Double?) -> Unit)? = null,
) {
    val browser = LocalBrowserPlatform.current
    val setControlsVisible = LocalSetCompassControlsVisible.current
    val plannerCompass = plannedMinutes != null
    val showControlsToggle = setControlsVisible != null && !searching
    val latestSimulatedPosition by rememberUpdatedState(simulatedPosition)
    val location = LocalPlannerLocation.current
    val browserPermissionHint = browserLocationPermissionHint()
    val deviceSample = if (onReturnHeading != null) headings.collectAsStateWithLifecycle(null) else null
    val sample = deviceSample?.value
    val deviceDegrees = if (deviceSample != null) {
        val clock = remember { compassFreshnessTicks().map { Clock.System.now().toEpochMilliseconds() } }
        val now by clock.collectAsStateWithLifecycle(Clock.System.now().toEpochMilliseconds())
        remember(sample, now) { sample.freshDegrees(Clock.System.now().toEpochMilliseconds())?.let(::normalizeBearing) }
    } else null
    val wildDestination = wildExploration?.destination
    val destination = activeTrip?.destination?.point ?: wildDestination
    val wild = wildDestination != null || wildWalkingPreference != null
    val state = if (destination == null) {
        CompassState.NoActiveTrip
    } else {
        val model = viewModel { CompassViewModel() }
        key(activeTrip?.id, destination) {
            val updates = remember(location) {
                snapshotFlow {
                    if (location == null) {
                        LocationUpdate.Unavailable
                    } else {
                        when (val update = location.currentUpdate) {
                            is LocationUpdate.Fix -> location.fix
                            else -> update
                        }
                    }
                }
            }
            val states = remember(model, destination, updates, headings) {
                model.observe(destination, updates, headings, snapshotFlow { latestSimulatedPosition })
            }
            val state by states.collectAsStateWithLifecycle(CompassState.WaitingForLocation)
            state
        }
    }
    if (activeTrip != null) ReportCompassFeedbackState(state)
    val liveDirection = state as? CompassState.Direction
    val wildFromStart = wildExploration != null && liveDirection == null && state !is CompassState.Arrived
    val wildReference = if (wildFromStart) wildExploration.origin.point else simulatedPosition ?: location?.fix?.point
    val wildBearing = if (wildDestination != null && state !is CompassState.Arrived) {
        wildReference?.initialBearingDegreesTo(wildDestination)
    } else null
    val direction = liveDirection ?: if (wildFromStart && wildDestination != null && wildReference != null && wildBearing != null) {
        CompassState.Direction(wildReference.distanceMetersTo(wildDestination), wildBearing.toFloat(), northUp = true)
    } else null
    val distanceMeters = direction?.distanceMeters ?: (state as? CompassState.Arrived)?.distanceMeters
    val status = if (onReturnHeading != null && destination == null) {
        deviceDegrees?.let { "${it.roundToInt() % 360}°" } ?: stringResource(Res.string.compass_heading_reading_unavailable)
    } else when (state) {
        CompassState.NoActiveTrip -> if (completedTripAvailable) stringResource(Res.string.wild_arrived) else stringResource(Res.string.compass_no_active_trip)
        CompassState.WaitingForLocation -> stringResource(Res.string.compass_waiting_location)
        CompassState.PermissionRequired -> stringResource(Res.string.compass_permission_required)
        CompassState.LocationUnavailable -> stringResource(Res.string.location_unavailable)
        CompassState.LocationStale -> stringResource(Res.string.compass_location_stale)
        CompassState.LowAccuracy -> if (browser) stringResource(Res.string.location_low_accuracy) else stringResource(Res.string.compass_waiting_accuracy)
        is CompassState.Arrived -> stringResource(Res.string.wild_arrived)
        is CompassState.Direction -> when {
            state.northUp -> stringResource(Res.string.compass_heading_unavailable)
            state.lowHeadingAccuracy -> stringResource(Res.string.compass_low_accuracy)
            else -> null
        }
    }

    Column(modifier.fillMaxSize().background(TransitComplementary).safeDrawingPadding()) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = PhonePageInset, vertical = PhoneSectionSpacing),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(if (wild || plannerCompass || controlsVisible || activeTrip != null || onReturnHeading != null) 1f else 0f),
            ) {
                if (wild) WildModeLabel(28.sp)
                else Text(
                    activeTrip?.title ?: if (onReturnHeading != null) stringResource(Res.string.title_compass)
                    else stringResource(Res.string.compass_follow_curiosity).lowercase(),
                    color = TransitWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(PhoneSectionSpacing))
                Text(
                    when {
                        wildWalkingPreference != null -> stringResource(Res.string.compass_finding_mystery)
                        wildDestination != null -> stringResource(Res.string.compass_mystery_destination)
                        activeTrip != null -> stringResource(Res.string.compass_trip_mystery)
                        completedTripAvailable -> stringResource(Res.string.compass_trip_complete)
                        searching -> stringResource(Res.string.compass_generating)
                        plannerCompass -> stringResource(Res.string.compass_preferences_set)
                        else -> stringResource(Res.string.compass_idle)
                    },
                    color = TransitWhite,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
            }
            if (onReturnHeading != null) {
                CompassAction(
                    label = stringResource(Res.string.compassremote_return),
                    action = {
                        onReturnHeading(
                            deviceSample?.value.freshDegrees(Clock.System.now().toEpochMilliseconds())
                                ?.let(::normalizeBearing)
                        )
                    },
                    modifier = Modifier,
                )
            }
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(vertical = PhoneSectionSpacing),
                contentAlignment = Alignment.Center,
            ) {
                CompassDial(
                    directionDegrees = direction?.pointerDegrees ?: deviceDegrees?.toFloat(),
                    northUp = direction?.northUp != false,
                    showIdleNeedle = plannerCompass,
                    modifier = Modifier
                        .widthIn(max = CompassDialMaximumWidth)
                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                        .alpha(if (plannerCompass || (activeTrip == null && controlsVisible)) 0.6f else 1f),
                )
            }
            if (onChooseNewStart != null && !searching) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (searchError != null) Text(searchError, color = TransitWhite, fontSize = 14.sp)
                    WildModeRecovery(onChooseNewStart, onWildMode)
                }
            } else if (plannedMinutes != null && !searching) {
                CompassPlannerActions(plannedMinutes, transportLabels, onGenerate, searchError, onSignIn)
                Spacer(Modifier.height(PhoneSectionSpacing))
            } else if (status != null && !searching) {
                Text(status, color = TransitWhite, fontSize = 14.sp)
                if (state == CompassState.PermissionRequired && browserPermissionHint != null && location != null) {
                    Text(browserPermissionHint, color = TransitWhite, fontSize = 14.sp)
                    CompassAction(stringResource(Res.string.fallback_try_location_again), { location.request() }, Modifier)
                }
            }
            if (distanceMeters != null) {
                val distance = LocalDistanceFormat.current.shortDistance(distanceMeters)
                if (wildDestination != null) Text(distance, color = TransitWhite, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (wildBearing != null) {
                        val heading = wildBearing.roundToInt() % 360
                        val cardinal = stringResource(CompassCardinals[(heading / 45f).roundToInt() % 8])
                        stringResource(Res.string.compass_distance_heading, cardinal, heading)
                    } else if (wildDestination != null) stringResource(Res.string.compass_distance) else stringResource(Res.string.compass_straight_line_distance, distance),
                    color = TransitWhite, fontSize = 14.sp,
                )
            }
            if (onReturnHeading != null) {
                if (browser) {
                    BrowserCompassPermissionButton(visible = deviceDegrees == null)
                } else if (location != null && location.fix == null) {
                    CompassAction(stringResource(Res.string.compass_enable_location), { location.request() }, Modifier)
                }
            } else if (browser && activeTrip != null) {
                BrowserCompassPermissionButton(
                    visible = state !is CompassState.Arrived && liveDirection?.northUp != false,
                )
            }
            if (wildDestination != null) {
                if (wildFromStart) Text(stringResource(Res.string.compass_bearing_from_start), color = TransitWhite, fontSize = 12.sp)
                Text(stringResource(Res.string.wild_direction_only), color = TransitWhite, fontSize = 14.sp)
            }
            if (showControlsToggle) {
                CompassAction(
                    label = stringResource(if (controlsVisible) Res.string.compass_hide_controls_short else Res.string.compass_show_controls_short),
                    action = { setControlsVisible(!controlsVisible) },
                    modifier = Modifier,
                )
            }
        }
        if (searching && plannedMinutes != null) {
            TripSearchPanel(
                minutes = plannedMinutes,
                transportSummary = joinWithAnd(transportLabels),
                onCancel = onCancelSearch,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                wildWalkingPreference = wildWalkingPreference,
                showWildModeLabel = false,
            )
        } else if (onEndWildMode != null) {
            Column(Modifier.fillMaxWidth().padding(PhonePageInset), verticalArrangement = Arrangement.spacedBy(PhoneSectionSpacing)) {
                if (controlsVisible) {
                    Row(horizontalArrangement = Arrangement.spacedBy(PhoneSectionSpacing)) {
                        CompassAction(stringResource(Res.string.compass_back_to_map), onOpenMap, Modifier.weight(1f))
                        if (onToggleSimulation != null) {
                            CompassAction(simulationActionLabel, onToggleSimulation, Modifier.weight(1f))
                        }
                    }
                }
                ProposalButton(stringResource(Res.string.wild_end_exploration), primary = false, onClick = onEndWildMode)
            }
        } else if (controlsVisible) {
            Column(Modifier.fillMaxWidth().background(TransitMain).padding(PhonePageInset)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                activeTrip != null -> stringResource(Res.string.title_current_trip)
                                completedTripAvailable -> stringResource(Res.string.compass_trip_complete)
                                else -> stringResource(Res.string.compass_plan_next)
                            },
                            color = TransitWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            when {
                                onToggleSimulation != null -> stringResource(Res.string.compass_mystery_simulation)
                                activeTrip != null -> stringResource(Res.string.compass_mystery_destination)
                                completedTripAvailable -> stringResource(Res.string.compass_open_completed)
                                else -> stringResource(Res.string.compass_set_preferences)
                            },
                            color = TransitWhite,
                            fontSize = 12.sp,
                        )
                    }
                }
                Spacer(Modifier.height(PhoneSectionSpacing))
                Row(horizontalArrangement = Arrangement.spacedBy(PhoneSectionSpacing)) {
                    CompassAction(
                        label = when {
                            activeTrip != null -> stringResource(Res.string.compass_back_to_map)
                            completedTripAvailable -> stringResource(Res.string.compass_view_completed)
                            else -> stringResource(Res.string.compass_open_map)
                        },
                        action = onOpenMap,
                        modifier = Modifier.weight(1f),
                    )
                    if (onToggleSimulation != null) {
                        CompassAction(
                            label = simulationActionLabel,
                            action = onToggleSimulation,
                            modifier = Modifier.weight(1f),
                        )
                    } else if (!completedTripAvailable) {
                        CompassAction(
                            label = if (activeTrip != null) stringResource(Res.string.trip_finish) else stringResource(Res.string.compass_trip_presets),
                            action = if (activeTrip != null) onFinishTrip else onOpenPresets,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/** Eight compass points, clockwise from north. */
private val CompassCardinals = listOf(
    Res.string.cardinal_n, Res.string.cardinal_ne, Res.string.cardinal_e, Res.string.cardinal_se,
    Res.string.cardinal_s, Res.string.cardinal_sw, Res.string.cardinal_w, Res.string.cardinal_nw,
)

@Composable
internal fun BrowserCompassPermissionButton(visible: Boolean) {
    val requestPermission = LocalBrowserCompassPermission.current ?: return
    var requested by rememberSaveable { mutableStateOf(false) }
    if (!visible || requested) return

    val label = stringResource(Res.string.compass_enable_heading)
    val onClick = {
        requestPermission()
        requested = true
    }
    if (LocalBrowserLayout.current) {
        OutlinedButton(onClick = onClick) { Text(label) }
    } else {
        CompassAction(label, onClick, Modifier)
    }
}

@Composable
private fun CompassPlannerActions(
    minutes: Int,
    transportLabels: List<String>,
    onGenerate: (() -> Unit)?,
    error: String?,
    onSignIn: (() -> Unit)?,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(Res.string.compass_ready), color = TransitWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            if (transportLabels.isEmpty()) stringResource(Res.string.compass_choose_transport)
            else stringResource(Res.string.compass_ready_summary, minutes, transportLabels.joinToString(" + ")),
            color = TransitWhite,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        if (error != null) Text(error, color = TransitWhite, fontSize = 14.sp, textAlign = TextAlign.Center)
        if (onSignIn != null) {
            CompassAction(label = stringResource(Res.string.settings_sign_in), action = onSignIn, modifier = Modifier)
        } else {
            val shape = RoundedCornerShape(16.dp)
            val canGenerate = onGenerate != null && transportLabels.isNotEmpty()
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .alpha(if (canGenerate) 1f else 0.6f)
                    .background(Brush.horizontalGradient(listOf(TransitMain, TransitSelected)))
                    .clickable(
                        enabled = canGenerate,
                        onClickLabel = stringResource(Res.string.compass_generate),
                        role = Role.Button,
                        onClick = { onGenerate?.invoke() },
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(Res.string.planner_go), color = TransitWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** White pill action button shown inside the revealed compass footer. */
@Composable
private fun CompassAction(
    label: String,
    action: (() -> Unit)?,
    modifier: Modifier,
) {
    Button(
        onClick = { action?.invoke() },
        enabled = action != null,
        modifier = modifier.heightIn(min = PhoneTouchTarget),
        colors = ButtonDefaults.buttonColors(
            containerColor = TransitWhite,
            contentColor = TransitMain,
            disabledContainerColor = TransitWhite,
            disabledContentColor = TransitMain.copy(alpha = 0.5f),
        ),
    ) {
        Text(label, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}
