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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rnd_transit_mtl.View.main.ProposalButton
import com.example.rnd_transit_mtl.View.main.TripSearchPanel
import com.example.rnd_transit_mtl.View.main.WildModeLabel
import com.example.rnd_transit_mtl.View.main.WildModeRecovery
import com.example.rnd_transit_mtl.ViewModels.compass.CompassHeading
import com.example.rnd_transit_mtl.ViewModels.compass.CompassState
import com.example.rnd_transit_mtl.ViewModels.compass.CompassViewModel
import com.example.rnd_transit_mtl.ViewModels.compass.compassFreshnessTicks
import com.example.rnd_transit_mtl.ViewModels.compass.freshDegrees
import com.example.rnd_transit_mtl.data.generation.WildExploration
import com.example.rnd_transit_mtl.data.location.LocalBrowserLocationPermissionHint
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.layout.LocalBrowserPlatform
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.geo.normalizeBearing
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitSelected
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.theme.PhonePageInset
import com.example.rnd_transit_mtl.ui.theme.PhoneSectionSpacing
import com.example.rnd_transit_mtl.ui.theme.PhoneTouchTarget
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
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
    simulationActionLabel: String = "Simulate trip",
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
    val browserPermissionHint = LocalBrowserLocationPermissionHint.current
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
        deviceDegrees?.let { "${it.roundToInt() % 360}°" } ?: "Compass heading is unavailable."
    } else when (state) {
        CompassState.NoActiveTrip -> if (completedTripAvailable) "Arrived" else "No active trip"
        CompassState.WaitingForLocation -> "Waiting for location"
        CompassState.PermissionRequired -> "Location permission required"
        CompassState.LocationUnavailable -> "Location unavailable"
        CompassState.LocationStale -> "Location out of date"
        CompassState.LowAccuracy -> if (browser) "Low accuracy" else "Waiting for a more accurate location"
        is CompassState.Arrived -> "Arrived"
        is CompassState.Direction -> when {
            state.northUp -> "Device heading unavailable"
            state.lowHeadingAccuracy -> "Low compass accuracy"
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
                    activeTrip?.title ?: if (onReturnHeading != null) "Compass" else "Follow your curiosity",
                    color = TransitWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(PhoneSectionSpacing))
                Text(
                    when {
                        wildWalkingPreference != null -> "Finding a mystery point"
                        wildDestination != null -> "Mystery destination"
                        activeTrip != null -> "Trip · Mystery destination"
                        completedTripAvailable -> "Trip complete"
                        searching -> "Compass · Generating a trip"
                        plannerCompass -> "Compass · Trip preferences set"
                        else -> "Compass · no active trip"
                    },
                    color = TransitWhite,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
            }
            if (onReturnHeading != null) {
                CompassAction(
                    label = "Return to CompassRemote",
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
                    CompassAction("Try current location again", { location.request() }, Modifier)
                }
            }
            if (distanceMeters != null) {
                val meters = distanceMeters.roundToInt()
                if (wildDestination != null) Text("$meters m", color = TransitWhite, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (wildBearing != null) {
                        val heading = wildBearing.roundToInt() % 360
                        val cardinal = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[(heading / 45f).roundToInt() % 8]
                        "Straight-line distance · $cardinal $heading°"
                    } else if (wildDestination != null) "Straight-line distance" else "Straight-line distance · $meters m",
                    color = TransitWhite, fontSize = 14.sp,
                )
            }
            if (onReturnHeading != null) {
                if (browser) {
                    BrowserCompassPermissionButton(visible = deviceDegrees == null)
                } else if (location != null && location.fix == null) {
                    CompassAction("Enable location", { location.request() }, Modifier)
                }
            } else if (browser && activeTrip != null) {
                BrowserCompassPermissionButton(
                    visible = state !is CompassState.Arrived && liveDirection?.northUp != false,
                )
            }
            if (wildDestination != null) {
                if (wildFromStart) Text("Bearing from starting point", color = TransitWhite, fontSize = 12.sp)
                Text("Direction only. Follow marked trails.", color = TransitWhite, fontSize = 14.sp)
            }
            if (showControlsToggle) {
                CompassAction(
                    label = if (controlsVisible) "Hide controls" else "Show controls",
                    action = { setControlsVisible(!controlsVisible) },
                    modifier = Modifier,
                )
            }
        }
        if (searching && plannedMinutes != null) {
            TripSearchPanel(
                minutes = plannedMinutes,
                transportSummary = transportLabels.joinToString(" and "),
                onCancel = onCancelSearch,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                wildWalkingPreference = wildWalkingPreference,
                showWildModeLabel = false,
            )
        } else if (onEndWildMode != null) {
            Column(Modifier.fillMaxWidth().padding(PhonePageInset), verticalArrangement = Arrangement.spacedBy(PhoneSectionSpacing)) {
                if (controlsVisible) {
                    Row(horizontalArrangement = Arrangement.spacedBy(PhoneSectionSpacing)) {
                        CompassAction("Back to map", onOpenMap, Modifier.weight(1f))
                        if (onToggleSimulation != null) {
                            CompassAction(simulationActionLabel, onToggleSimulation, Modifier.weight(1f))
                        }
                    }
                }
                ProposalButton("End exploration", primary = false, onClick = onEndWildMode)
            }
        } else if (controlsVisible) {
            Column(Modifier.fillMaxWidth().background(TransitMain).padding(PhonePageInset)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                activeTrip != null -> "Current trip"
                                completedTripAvailable -> "Trip complete"
                                else -> "Plan your next trip"
                            },
                            color = TransitWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            when {
                                onToggleSimulation != null -> "Mystery destination · Trip simulation"
                                activeTrip != null -> "Mystery destination"
                                completedTripAvailable -> "Open the completed trip to continue."
                                else -> "Set your trip preferences on the map."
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
                            activeTrip != null -> "Back to map"
                            completedTripAvailable -> "View completed trip"
                            else -> "Open map"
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
                            label = if (activeTrip != null) "Finish trip" else "Trip presets",
                            action = if (activeTrip != null) onFinishTrip else onOpenPresets,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BrowserCompassPermissionButton(visible: Boolean) {
    val requestPermission = LocalBrowserCompassPermission.current ?: return
    var requested by rememberSaveable { mutableStateOf(false) }
    if (!visible || requested) return

    val label = "Enable device heading"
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
        Text("Ready to explore?", color = TransitWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            if (transportLabels.isEmpty()) "Choose transport on the map"
            else "$minutes min · ${transportLabels.joinToString(" + ")} · From your trip preferences",
            color = TransitWhite,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        if (error != null) Text(error, color = TransitWhite, fontSize = 14.sp, textAlign = TextAlign.Center)
        if (onSignIn != null) {
            CompassAction(label = "Sign in", action = onSignIn, modifier = Modifier)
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
                        onClickLabel = "Generate compass trip",
                        role = Role.Button,
                        onClick = { onGenerate?.invoke() },
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("GO", color = TransitWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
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
