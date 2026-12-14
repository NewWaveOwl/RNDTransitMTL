/*
 * Main author(s): Artiom (83%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.current_trip

import androidx.compose.runtime.Composable
import com.example.rnd_transit_mtl.data.location.browserLocationPermissionHint
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

// Layout settings — warning card padding and styling are owned by TripWarning.kt.

/**
 * Displays location-status warnings when tracking is stale, unavailable, or missing permissions.
 *
 * @param locationState Current [TripLocationState] evaluated by the trip location coordinator.
 * @param staleMessage Optional detailed location or route warning message from the coordinator.
 */
@Composable
internal fun ActiveMapLocationWarning(
    locationState: TripLocationState,
    staleMessage: String?,
) {
    when (locationState) {
        TripLocationState.Stale -> TripWarning(
            title = stringResource(Res.string.location_not_updating_long),
            detail = staleMessage ?: stringResource(Res.string.location_stale_detail),
        )

        TripLocationState.Missing -> TripWarning(
            title = stringResource(Res.string.location_unavailable),
            detail = stringResource(Res.string.location_route_available),
        )

        TripLocationState.Sample, TripLocationState.Live -> {
            if (staleMessage != null) {
                TripWarning(
                    title = if (locationState == TripLocationState.Sample) stringResource(Res.string.location_not_updating) else stringResource(Res.string.location_check_route),
                    detail = staleMessage,
                )
            }
        }

        TripLocationState.PermissionDenied -> TripWarning(
            title = stringResource(Res.string.location_permission_needed),
            detail = browserLocationPermissionHint()?.let { stringResource(Res.string.location_hint_then_recenter, it) }
                ?: stringResource(Res.string.location_tap_recenter),
        )

        TripLocationState.NotTracking,
        TripLocationState.Waiting,
        TripLocationState.LastKnown,
        TripLocationState.LowAccuracy,
        TripLocationState.MatchedLowAccuracy,
        -> Unit
    }
}
