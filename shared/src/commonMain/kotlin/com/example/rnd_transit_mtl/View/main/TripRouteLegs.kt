/*
 * Main author(s): Artiom (88%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.main

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.ui.theme.tripLegColor
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.language.transportLabel

private const val SHORT_WALK_SECONDS = 120L

/** Shows the itinerary in map-colour order, with space for long stop and line names. */
@Composable
internal fun TripRouteLegs(
    trip: Trip,
    textColor: Color,
    nowMillis: Long? = null,
    hideShortWalks: Boolean = false,
) {
    val transports = trip.selectedTransports.associateBy { it.id }
    val routes = trip.selectedRoutes.associateBy { it.id }
    val departureText = rememberDepartureText()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        trip.legs.forEachIndexed { index, leg ->
            val modeId = leg.transportId.value
            if (hideShortWalks && leg.durationSeconds < SHORT_WALK_SECONDS && isWalking(modeId)) {
                return@forEachIndexed
            }
            val mode = transportLabel(leg.transportId, transports[leg.transportId]?.label ?: modeId)
            val routeName = leg.routeId?.let { routes[it]?.label }
            val label = if (nowMillis != null && modeId in listOf("bus", "metro", "train", "rem")) {
                transitDepartureSummary(leg, routeName, nowMillis, departureText)
            } else {
                listOfNotNull(mode, routeName).joinToString(" · ")
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.padding(top = 6.dp).size(10.dp).background(tripLegColor(index), CircleShape))
                Text(label, Modifier.weight(1f), color = textColor, fontSize = 14.sp)
                if (leg.durationSeconds > 0) {
                    Text(stringResource(Res.string.duration_min, (leg.durationSeconds + 59) / 60), color = textColor, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
internal fun TripPreviewRouteLegs(trip: Trip, textColor: Color, nowMillis: Long) {
    if (trip.legs.isEmpty() || trip.legs.any { !isWalking(it.transportId.value) }) {
        TripRouteLegs(trip, textColor, nowMillis, hideShortWalks = true)
        return
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.padding(top = 6.dp).size(10.dp)) {
            val sweep = 360f / trip.legs.size
            trip.legs.indices.forEach { index ->
                drawArc(tripLegColor(index), index * sweep, sweep, useCenter = true)
            }
        }
        Text(stringResource(Res.string.legs_walking), Modifier.weight(1f), color = textColor, fontSize = 14.sp)
        val seconds = trip.legs.sumOf { it.durationSeconds }
        if (seconds > 0) Text(stringResource(Res.string.duration_min, (seconds + 59) / 60), color = textColor, fontSize = 14.sp)
    }
}

private fun isWalking(id: String): Boolean = id == "walk" || id == "walking"
