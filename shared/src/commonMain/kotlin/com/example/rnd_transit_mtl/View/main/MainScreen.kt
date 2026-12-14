/*
 * Main author(s): Artiom (96%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.main

import com.example.rnd_transit_mtl.model.ids.TripId
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.model.transport.TransportRoute
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.ui.theme.TransitHighlight
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.navigation.Router
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

/**
 * Displays the planner once both transport resources are available.
 *
 * Available data retains priority over the error flag.
 * Navigation is supplied by Router rather than owned by planner components.
 */
@Composable
internal fun MainScreen(
    transportTypes: List<TransportType>?,
    transportRoutes: List<TransportRoute>?,
    loadingError: Boolean,
    plannerSession: MainPlannerSession,
    onOpenCurrentTrip: ((Trip) -> Boolean)? = null,
    onOpenCompletedTrip: ((TripId) -> Boolean)? = null,
    isDestinationActive: Boolean = true
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        when {
            transportTypes != null && transportRoutes != null -> {
                TransitOpeningScreen(
                    transportTypes = transportTypes,
                    transportRoutes = transportRoutes,
                    plannerSession = plannerSession,
                    onOpenCurrentTrip = onOpenCurrentTrip,
                    onOpenCompletedTrip = onOpenCompletedTrip,
                    isDestinationActive = isDestinationActive
                )
            }

            loadingError -> {
                Text(
                    text = stringResource(Res.string.main_transport_failed),
                    color = if (LocalBrowserLayout.current) MaterialTheme.colorScheme.error else TransitWhite,
                    modifier = Modifier.padding(16.dp),
                )
            }

            else -> {
                CircularProgressIndicator(
                    color = TransitHighlight
                )
            }
        }
    }
}
