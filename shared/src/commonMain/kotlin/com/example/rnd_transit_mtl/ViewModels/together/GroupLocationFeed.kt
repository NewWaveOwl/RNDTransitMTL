/*
 * Main author(s): Caio (94%)
 * AI-generated: 100% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~94% of the lines
 */

package com.example.rnd_transit_mtl.ViewModels.together

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.snapshotFlow
import com.example.rnd_transit_mtl.data.location.LocalBackgroundTracking
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.state.debug.DebugModeState
import com.example.rnd_transit_mtl.state.trip.TripsStore
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.simulatedPosition
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// Timing settings — how often the feed reads a position, and how old a GPS fix may be.
private const val LOCATION_FEED_INTERVAL_MILLIS = 1_000L
private const val GPS_FIX_MAX_AGE_MILLIS = 30_000L

/**
 * Feeds [GroupLocationsViewModel] from App: the group, trip changes, and once a second the
 * user's position. With trip simulation on it's the simulated position along the route
 * (decision SIM.Q2); otherwise the latest GPS fix, skipped once it's older than 30 s so an
 * outage turns the marker stale for the others instead of freezing it as "live".
 * The ViewModel throttles what is actually sent. While the position is shared, it also asks
 * the platform to keep tracking with the app in the background ([LocalBackgroundTracking]).
 *
 * @param locations The account's location state, or null for a guest.
 * @param together The account's group state, or null for a guest.
 * @param tripsStore The app's trip store.
 * @param debugMode The app's debug state, which says whether trip simulation is on. App owns it
 * and provides it to screens only further down, so it's passed in here.
 */
@Composable
internal fun GroupLocationFeed(
    locations: GroupLocationsViewModel?,
    together: TogetherViewModel?,
    tripsStore: TripsStore,
    debugMode: DebugModeState?,
) {
    val location = LocalPlannerLocation.current
    val background = LocalBackgroundTracking.current
    val sharingState = locations?.state?.collectAsState()?.value
    val trackInBackground = sharingState != null &&
        needsBackgroundTracking(sharingState, debugMode?.simulationEnabled == true)
    DisposableEffect(background, trackInBackground) {
        background?.keepTracking(trackInBackground)
        onDispose { background?.keepTracking(false) }
    }
    LaunchedEffect(locations, together) {
        if (locations == null || together == null) return@LaunchedEffect
        together.state.map { it.group }.distinctUntilChanged().collect { locations.onGroupChanged(it) }
    }
    LaunchedEffect(locations, tripsStore) {
        val viewModel = locations ?: return@LaunchedEffect
        snapshotFlow { tripsStore.state.value.activeTrip?.trip?.let { it.id to it.groupTripId } }
            .collect { viewModel.onTripsChanged() }
    }
    LaunchedEffect(locations, tripsStore, location, debugMode) {
        val viewModel = locations ?: return@LaunchedEffect
        while (true) {
            val trip = tripsStore.activeTrip?.takeIf { it.groupTripId != null }
            if (trip != null) {
                if (debugMode?.simulationEnabled == true) {
                    tripsStore.progressFor(trip.id)
                        ?.let { trip.simulatedPosition(it) }
                        ?.let { viewModel.onPosition(it, accuracyMeters = null, simulated = true) }
                } else {
                    val fix = location?.fix
                    val fixAge = fix?.timestampEpochMillis?.let { Clock.System.now().toEpochMilliseconds() - it }
                    if (fix != null && (fixAge == null || fixAge <= GPS_FIX_MAX_AGE_MILLIS)) {
                        viewModel.onPosition(fix.point, fix.accuracyMeters, simulated = false)
                    }
                }
            }
            delay(LOCATION_FEED_INTERVAL_MILLIS)
        }
    }
}
