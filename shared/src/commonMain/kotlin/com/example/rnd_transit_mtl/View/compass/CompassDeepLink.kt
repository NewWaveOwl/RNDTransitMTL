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
        val heading = if (active == null) null else withTimeoutOrNull(15_000) {
            headings.mapNotNull { sample ->
                sample.freshDegrees(Clock.System.now().toEpochMilliseconds(), allowLowAccuracy = true)
                    ?.let(::normalizeBearing)
            }.firstOrNull()
        }
        returnHeading(heading)
    }
}
