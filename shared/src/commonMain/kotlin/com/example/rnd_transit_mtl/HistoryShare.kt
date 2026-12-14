/*
 * Main author(s): Caio (87%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.View.history.TripHistoryFilter
import com.example.rnd_transit_mtl.View.history.historyTrips
import com.example.rnd_transit_mtl.data.trips.CloudTrips
import com.example.rnd_transit_mtl.data.trips.tryCloudAction
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.state.trip.TripsStore
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite

/**
 * Sends the trip history to a launcher (`rndtransit://launch/history/confirm`).
 * Only mounted for that request, after account restoration.
 * Like History, it lists completed trips and kept cancelled trips, local and cloud.
 */
@Composable
internal fun HistoryShare(
    store: TripsStore,
    cloud: CloudTrips?,
    respond: (String?) -> Unit,
) {
    var attempt by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(attempt) {
        if (attempt == 0) return@LaunchedEffect
        failed = false
        val snapshot = store.state.value
        val local = snapshot.completedTrips + snapshot.cancelledTrips
        var cloudTrips = emptyList<Trip>()
        failed = cloud != null && !tryCloudAction { cloudTrips = cloud.allHistory() }
        if (!failed) respond(historyResultPayload((local + cloudTrips).distinctBy { it.id }))
    }
    val busy = attempt > 0 && !failed
    AlertDialog(
        onDismissRequest = { respond(null) },
        containerColor = TransitMain,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(24.dp),
        titleContentColor = TransitWhite,
        textContentColor = TransitWhite,
        title = { Text("Share trip history?", color = TransitWhite, fontWeight = FontWeight.Bold) },
        text = {
            Text(
                when {
                    failed -> "Couldn’t load your history. Check your connection and try again."
                    busy -> "Loading history…"
                    else -> "Send the date, name, route and rating of your past trips to the launcher?"
                },
                color = TransitWhite,
            )
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = { attempt++ }) {
                Text(if (failed) "Retry" else "Send history", color = TransitWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = { respond(null) }) { Text("Cancel", color = TransitWhite) } },
    )
}

/**
 * The history reply: `RNDHISTORY` followed by one `;`-separated record per trip, newest first,
 * `endedAtMillis|C or X|title|from|to|transports|rating`.
 * Characters that would break a record or the Web callback URL are replaced by spaces.
 */
internal fun historyResultPayload(trips: List<Trip>): String =
    historyTrips(trips, TripHistoryFilter.ALL).joinToString(separator = "") { trip ->
        ";" + listOf(
            (trip.completedAt ?: trip.cancelledAt ?: trip.createdAt).toString(),
            if (trip.status == TripStatus.Cancelled) "X" else "C",
            trip.title,
            trip.origin.label,
            trip.destination.label,
            trip.selectedTransports.joinToString { it.label },
            trip.review?.overall?.toString().orEmpty(),
        ).joinToString("|") { field ->
            field.map { if (it in "|;&#%+\r\n\t") ' ' else it }.joinToString("").trim()
        }
    }.let { "RNDHISTORY$it" }
