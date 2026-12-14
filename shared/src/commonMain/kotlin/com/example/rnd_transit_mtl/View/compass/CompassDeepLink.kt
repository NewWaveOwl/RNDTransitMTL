/*
 * Main author(s): Jimmy (91%)
 * AI-generated: ~55% (source: Jimmy ML4B AI usage summary; README ML3 contribution table)
 * Not counted as human-written code: AI level-up (compass #116) and mockup-based UI (#79), ~9% of the lines
 */

package com.example.rnd_transit_mtl.View.compass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import com.example.rnd_transit_mtl.ViewModels.compass.freshDegrees
import com.example.rnd_transit_mtl.model.geo.normalizeBearing
import com.example.rnd_transit_mtl.state.trip.TripsStore
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import kotlin.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withTimeoutOrNull

/** Opens the shared Compass destination directly from an external launcher. */
@Composable
fun CompassDeepLink(onReturnHeading: (Double?) -> Unit) {
    RNDTransitTheme {
        CompassScreen(onReturnHeading = onReturnHeading)
    }
}

@Composable
internal fun AutomaticCompassExchange(trips: TripsStore, onReturnHeading: (Double?) -> Unit) {
    val headings = LocalCompassHeadings.current
    val returnHeading by rememberUpdatedState(onReturnHeading)
    LaunchedEffect(trips, headings) {
        val active = withTimeoutOrNull(60_000) {
            snapshotFlow { trips.activeTrip }.filterNotNull().first()
        }
        if (active == null) {
            returnHeading(null)
            return@LaunchedEffect
        }
        val heading = withTimeoutOrNull(15_000) {
            combine(snapshotFlow { trips.activeTrip?.id }, headings.onStart { emit(null) }) { id, sample ->
                id to sample
            }.takeWhile { (id, _) -> id == active.id }
                .mapNotNull { (_, sample) ->
                    sample.freshDegrees(Clock.System.now().toEpochMilliseconds(), allowLowAccuracy = true)
                        ?.let(::normalizeBearing)
                }.firstOrNull()
        }
        if (trips.activeTrip?.id == active.id) returnHeading(heading)
    }
}
