/*
 * Main author(s): Artiom (88%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (OTP routing #75), ~8% of the lines
 */

package com.example.rnd_transit_mtl.ui.global_ui_ellements.trip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.legLabel
import com.example.rnd_transit_mtl.ui.theme.tripLegColor
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import kotlin.math.roundToInt
import com.example.rnd_transit_mtl.ui.language.stringResource
import org.jetbrains.compose.resources.pluralStringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.language.displayLabel
import com.example.rnd_transit_mtl.View.current_trip.rememberGuidanceText

// Layout settings - colour key dimensions in dp.
private val TripLegKeySize = 12.dp
private val TripLegKeySpacing = 8.dp

/**
 * Displays the stored planner snapshot and its separate reference image.
 *
 * Image loading does not control or replace the bundled mock map.
 * Opening the original link remains delegated to the screen coordinator.
 */
@Composable
fun TripInformationPanel(
    trip: Trip,
    onOpenImageReference: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transportsText = trip.selectedTransports.map { it.displayLabel() }.joinToString()
    val guidanceText = rememberGuidanceText()

    val routesText = if (trip.selectedRoutes.isEmpty()) {
        stringResource(Res.string.info_no_routes)
    } else {
        trip.selectedRoutes.map { route ->
            val transportLabel = trip.selectedTransports
                .firstOrNull { it.id == route.transportTypeId }
                ?.displayLabel()

            if (transportLabel == null) {
                route.label
            } else {
                "$transportLabel: ${route.label}"
            }
        }.joinToString(separator = "\n")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = TransitWhite,
                shape = RoundedCornerShape(20.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(Res.string.trip_information),
            style = MaterialTheme.typography.titleLarge,
            color = TransitMain
        )

        Text(
            text = trip.description,
            style = MaterialTheme.typography.bodyLarge,
            color = TransitMain
        )

        Text(
            text = stringResource(Res.string.info_planned_time, pluralStringResource(Res.plurals.minutes_count, trip.plannedMinutes, trip.plannedMinutes)),
            style = MaterialTheme.typography.bodyLarge,
            color = TransitMain
        )

        Text(
            text = stringResource(Res.string.info_transport, transportsText),
            style = MaterialTheme.typography.bodyLarge,
            color = TransitMain
        )

        Text(
            text = stringResource(Res.string.info_selected_routes, routesText),
            style = MaterialTheme.typography.bodyLarge,
            color = TransitMain
        )

        Text(stringResource(Res.string.info_trip_sections), style = MaterialTheme.typography.titleMedium, color = TransitMain)
        trip.legs.forEachIndexed { index, _ ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TripLegKeySpacing)) {
                Box(Modifier.size(TripLegKeySize).background(tripLegColor(index), RoundedCornerShape(50)))
                Text(stringResource(Res.string.info_section_line, index + 1, trip.legLabel(index, guidanceText)), color = TransitMain, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Text(
            text = stringResource(Res.string.info_intensity, trip.attractionIntensity.roundToInt()),
            style = MaterialTheme.typography.bodyLarge,
            color = TransitMain
        )

        // Older saved trips can retain a separate image reference.
        if (trip.imageUrl.isNotBlank()) {
            Text(
                text = stringResource(Res.string.info_reference_image),
                style = MaterialTheme.typography.titleMedium,
                color = TransitMain
            )

            TripReferenceImage(
                imageUrl = trip.imageUrl,
                tripTitle = trip.title
            )

            SelectionContainer {
                Text(
                    text = trip.imageUrl,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TransitMain
                )
            }

            OutlinedButton(
                onClick = onOpenImageReference,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(Res.string.info_open_image),
                    color = TransitMain
                )
            }
        }

        Text(
            text = stringResource(if (trip.legs.any { it.isRouted }) Res.string.info_note_routed else Res.string.info_note_dashed),
            style = MaterialTheme.typography.bodySmall,
            color = TransitMain
        )
    }
}
