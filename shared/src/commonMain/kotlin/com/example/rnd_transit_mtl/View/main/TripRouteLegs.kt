package com.example.rnd_transit_mtl.View.main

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
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        trip.legs.forEachIndexed { index, leg ->
            val modeId = leg.transportId.value
            if (hideShortWalks && leg.durationSeconds < SHORT_WALK_SECONDS && (modeId == "walk" || modeId == "walking")) {
                return@forEachIndexed
            }
            val mode = transports[leg.transportId]?.label ?: modeId
            val routeName = leg.routeId?.let { routes[it]?.label }
            val label = if (nowMillis != null && modeId in listOf("bus", "metro", "train", "rem")) {
                transitDepartureSummary(leg, routeName, nowMillis)
            } else {
                listOfNotNull(mode, routeName).joinToString(" · ")
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.padding(top = 6.dp).size(10.dp).background(tripLegColor(index), CircleShape))
                Text(label, Modifier.weight(1f), color = textColor, fontSize = 14.sp)
                if (leg.durationSeconds > 0) {
                    Text("${(leg.durationSeconds + 59) / 60} min", color = textColor, fontSize = 14.sp)
                }
            }
        }
    }
}
