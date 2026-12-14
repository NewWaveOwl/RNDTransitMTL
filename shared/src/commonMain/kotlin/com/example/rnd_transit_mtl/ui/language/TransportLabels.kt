/*
 * Main author(s): Caio (94%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3; README ML3 contribution table)
 */

package com.example.rnd_transit_mtl.ui.language

import androidx.compose.runtime.Composable
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.model.trip.TripTransportSnapshot
import rnd_transit_mtl.shared.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/**
 * A transport mode's name in the app's language.
 *
 * Labels come from data (the transport catalogue, saved trips), so they are
 * translated here by id; an unknown id keeps the stored [fallback] label.
 */
@Composable
fun transportLabel(id: TransportId, fallback: String): String =
    transportResource(id)?.let { stringResource(it) } ?: fallback

/** [transportLabel] for code outside composition, such as trip generation. */
suspend fun transportName(id: TransportId, fallback: String): String =
    transportResource(id)?.let { getString(it) } ?: fallback

private fun transportResource(id: TransportId): StringResource? = when (id.value) {
    "walk", "walking" -> Res.string.transport_walk
    "bike" -> Res.string.transport_bike
    "bus" -> Res.string.transport_bus
    "metro" -> Res.string.transport_metro
    "train" -> Res.string.transport_train
    "rem" -> Res.string.transport_rem
    else -> null
}

@Composable
fun TransportType.displayLabel(): String = transportLabel(id, label)

@Composable
fun TripTransportSnapshot.displayLabel(): String = transportLabel(id, label)

/** "A", "A and B", "A, B and C" in the app's language. */
@Composable
fun joinWithAnd(items: List<String>): String = when (items.size) {
    0 -> ""
    1 -> items.single()
    else -> stringResource(Res.string.list_and, items.dropLast(1).joinToString(", "), items.last())
}
