/*
 * Main author(s): Artiom (88%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.trip_details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.View.history.formatTripTimestampUtc
import com.example.rnd_transit_mtl.data.assets.toSampleMapPoint
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.explorationWaypoints
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.MockTripMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.formatDemoDistanceKm
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.formatGeoPoint
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.toSampleMapLegs
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.TripInformationPanel
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.TripReviewSummary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat

// Layout settings — dp width limit, padding, map height, and action heights for stored trip details.
private val TripDetailsMaxContentWidth = 820.dp
private val TripDetailsContentPadding = 16.dp
private val TripDetailsSectionSpacing = 20.dp
private val TripDetailsSummaryCornerRadius = 20.dp
private val TripDetailsSummarySpacing = 10.dp
private val TripDetailsMapHeight = 300.dp
private val TripDetailsPrimaryButtonMinHeight = 52.dp
private val TripDetailsSecondaryButtonMinHeight = 48.dp

/**
 * Stateless stored-trip details view.
 * A null record shows recovery content; a completed record always uses progress `1f` on its map.
 *
 * @param trip Saved trip to display, or null when missing.
 * @param onReturnToHistory Navigates back to History.
 * @param onReview Optional callback opening the review editor.
 * @param onOpenImageReference Opens the trip's external reference image link.
 * @param modifier Parent layout constraints.
 * @param actionsEnabled Whether buttons and review links accept clicks.
 * @param errorMessage Optional error feedback displayed above the actions.
 */
@Composable
fun TripDetailsContent(
    trip: Trip?,
    onReturnToHistory: () -> Unit,
    onReview: (() -> Unit)?,
    onOpenImageReference: () -> Unit,
    modifier: Modifier = Modifier,
    actionsEnabled: Boolean = true,
    errorMessage: String? = null,
) {
    Box(
        modifier = modifier.fillMaxSize().background(if (LocalBrowserLayout.current) TransitWhite else Color.White),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = TripDetailsMaxContentWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(TripDetailsContentPadding),
            verticalArrangement = Arrangement.spacedBy(TripDetailsSectionSpacing),
        ) {
            if (trip == null) {
                TripDetailsUnavailableBody(
                    actionsEnabled = actionsEnabled,
                    onReturnToHistory = onReturnToHistory,
                )
            } else {
                Text(text = trip.title, style = MaterialTheme.typography.headlineSmall, color = TransitMain)
                Text(
                    text = stringResource(Res.string.history_origin_to_destination, trip.origin.label, trip.destination.label),
                    style = MaterialTheme.typography.titleMedium,
                    color = TransitMain,
                )

                TripDetailsMetadataCard(trip)

                Text(text = stringResource(Res.string.details_completed_route), style = MaterialTheme.typography.titleLarge, color = TransitMain)
                MockTripMap(
                    start = trip.origin.toSampleMapPoint(),
                    destination = trip.destination.toSampleMapPoint(),
                    waypoints = trip.explorationWaypoints.map { it.toSampleMapPoint() },
                    legs = trip.toSampleMapLegs(),
                    progress = 1f,
                    modifier = Modifier.fillMaxWidth().height(TripDetailsMapHeight),
                )
                Text(
                    text = stringResource(
                        if (trip.legs.all { it.isRouted }) Res.string.details_map_routed else Res.string.details_map_dashed,
                        formatGeoPoint(trip.origin.point),
                        formatGeoPoint(trip.destination.point),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TransitMain,
                )

                TripInformationPanel(trip = trip, onOpenImageReference = onOpenImageReference)

                Text(text = stringResource(Res.string.details_saved_review), style = MaterialTheme.typography.titleLarge, color = TransitMain)
                TripReviewSummary(review = trip.review, linksEnabled = actionsEnabled)

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = { onReview?.invoke() },
                    enabled = actionsEnabled && onReview != null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = TripDetailsPrimaryButtonMinHeight),
                ) {
                    Text(stringResource(if (trip.review == null) Res.string.web_review_trip else Res.string.history_edit_review))
                }

                OutlinedButton(
                    onClick = onReturnToHistory,
                    enabled = actionsEnabled,
                    modifier = Modifier.fillMaxWidth().heightIn(min = TripDetailsSecondaryButtonMinHeight),
                ) {
                    Text(stringResource(Res.string.details_return_history))
                }
            }
        }
    }
}

/** Recovery block shown when the requested trip record is no longer available. */
@Composable
private fun TripDetailsUnavailableBody(
    actionsEnabled: Boolean,
    onReturnToHistory: () -> Unit,
) {
    Text(text = stringResource(Res.string.unavailable_title), style = MaterialTheme.typography.headlineSmall, color = TransitMain)
    Text(
        text = stringResource(Res.string.details_unavailable_body),
        style = MaterialTheme.typography.bodyLarge,
        color = TransitMain,
    )
    Button(
        onClick = onReturnToHistory,
        enabled = actionsEnabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = TripDetailsSecondaryButtonMinHeight),
    ) {
        Text(stringResource(Res.string.details_return_history))
    }
}

/** Highlighted blue metadata card showing distance, timestamps, and selectable trip reference ID. */
@Composable
private fun TripDetailsMetadataCard(trip: Trip) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = TransitMain, shape = RoundedCornerShape(TripDetailsSummaryCornerRadius))
            .padding(TripDetailsContentPadding),
        verticalArrangement = Arrangement.spacedBy(TripDetailsSummarySpacing),
    ) {
        Text(text = stringResource(Res.string.details_completed_trip), style = MaterialTheme.typography.titleMedium, color = TransitWhite)
        Text(
            text = stringResource(Res.string.details_total_demo, LocalDistanceFormat.current.distance(trip.distanceKm, decimals = 2)),
            style = MaterialTheme.typography.bodyLarge,
            color = TransitWhite,
        )
        Text(
            text = stringResource(Res.string.details_created, formatTripTimestampUtc(trip.createdAt)),
            style = MaterialTheme.typography.bodyMedium,
            color = TransitWhite,
        )
        Text(
            text = stringResource(Res.string.history_completed_at, trip.completedAt?.let(::formatTripTimestampUtc) ?: stringResource(Res.string.history_completion_unavailable)),
            style = MaterialTheme.typography.bodyMedium,
            color = TransitWhite,
        )
        SelectionContainer {
            Text(
                text = stringResource(Res.string.details_reference, trip.id.toString()),
                style = MaterialTheme.typography.bodySmall,
                color = TransitWhite,
            )
        }
    }
}
