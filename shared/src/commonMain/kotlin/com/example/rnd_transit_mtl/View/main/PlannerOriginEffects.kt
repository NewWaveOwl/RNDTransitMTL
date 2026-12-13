package com.example.rnd_transit_mtl.View.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.rnd_transit_mtl.data.location.BrowserLocationStart
import com.example.rnd_transit_mtl.data.location.LOCATION_FIX_MAX_AGE_MILLIS
import com.example.rnd_transit_mtl.data.location.LocalBrowserLocationStart
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.data.location.PlannerLocation
import com.example.rnd_transit_mtl.data.location.awaitFreshFix
import com.example.rnd_transit_mtl.data.location.browserLocationPermissionHint
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.ui.global_ui_ellements.TransitConfirmationDialog
import com.example.rnd_transit_mtl.ui.language.stringResource
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import rnd_transit_mtl.shared.generated.resources.*

// Timing settings — milliseconds before surfacing an automatic-origin timeout notice.
private const val AUTOMATIC_ORIGIN_TIMEOUT_MILLIS = 15_000L

/** Stop tracking a pending recenter when another destination takes over. */
@Composable
internal fun PlannerScope.OriginEffects() {
    LaunchedEffect(isDestinationActive) {
        if (!isDestinationActive) {
            ui.originMode = "planner"
            ui.originMessage = null
        }
    }
    LaunchedEffect(isDestinationActive, planner.origin == null, planner.locationAccessOff) {
        if (isDestinationActive && planner.origin == null && planner.locationAccessOff) {
            ui.originMode = "options"
        }
    }
    LaunchedEffect(planner.originPlace) { ui.recenterStatus = null }
    LaunchedEffect(isDestinationActive) {
        if (!isDestinationActive) cancelRecenter()
    }

    var requestedBrowserLocation by rememberSaveable { mutableStateOf(false) }
    val browserStart = LocalBrowserLocationStart.current
    if (environment.webPlatform && onReturnToMap == null && (environment.liveMap || routeFromSampleMap) && isDestinationActive && environment.location != null &&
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
                    environment.location.request()
                },
                onDismiss = { browserStart?.value = BrowserLocationStart.Skipped },
            )
            BrowserLocationStart.Automatic -> LaunchedEffect(environment.location) {
                requestedBrowserLocation = true
                environment.location.request()
            }
        }
    }
    AutomaticOriginUpdatesEffect(
        location = environment.location,
        enabled = onReturnToMap == null && isDestinationActive && canChangeInputs() && !recenterPending &&
            ui.originMode == "planner" && !planner.originIsManual,
        canApplyFix = { canChangeInputs() && ui.recenterJob == null && ui.originMode == "planner" },
        onStatusChanged = { ui.defaultOriginStatus = it },
        onDefaultOriginFound = plannerViewModel::setDefaultOrigin,
    )
}

internal fun PlannerScope.cancelRecenter() {
    val previous = ui.recenterJob
    ui.recenterJob = null
    previous?.cancel()
}

/** Start lazily so even an immediate fix can identify the job that owns it. */
internal fun PlannerScope.recenter(location: PlannerLocation) {
    if (canChangeInputs() && ui.recenterJob == null) {
        ui.recenterStatus = null
        ui.validationMessage = ""
        ui.recenterJob = generationScope.launch(start = CoroutineStart.LAZY) {
            try {
                val fix = location.awaitFreshFix()
                if (latestDestinationActive && ui.originMode == "planner") {
                    val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
                    val fresh = fix?.timestampEpochMillis?.let {
                        now - it in 0L..LOCATION_FIX_MAX_AGE_MILLIS
                    } == true
                    when {
                        !fresh -> ui.recenterStatus = if (location.currentUpdate == LocationUpdate.PermissionDenied) {
                            environment.browserPermissionHint ?: labels.permissionOff
                        } else labels.stale
                        !location.containsPoint(fix.point) -> ui.recenterStatus = labels.outside
                        else -> {
                            plannerViewModel.useCurrentOrigin(Place(labels.currentLocation, fix.point))
                            ui.liveRecenterRequest += 1
                        }
                    }
                }
            } finally {
                if (ui.recenterJob === coroutineContext[Job]) ui.recenterJob = null
            }
        }
        ui.recenterJob?.start()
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
