/*
 * Main author(s): Caio (60%), Artiom (40%)
 * AI-generated: ~75% (source: ML4B decision log M4B-A3; README ML3 contribution table)
 * Not counted as human-written code: AI level-up (OTP routing #82), ~33% of the lines
 */

package com.example.rnd_transit_mtl.View.main

import com.example.rnd_transit_mtl.model.trip.RouteLeg
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.ceil
import kotlin.time.Instant
import androidx.compose.runtime.Composable
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.language.transportLabel
import com.example.rnd_transit_mtl.model.ids.TransportId

/**
 * Words used in a departure summary. The defaults are English; [rememberDepartureText]
 * gives them in the app's language.
 */
internal data class DepartureText(
    val modes: Map<String, String> = mapOf("bus" to "Bus", "metro" to "Metro", "rem" to "REM", "train" to "Train"),
    val metroColours: Map<String, String> = mapOf("1" to "Green", "2" to "Orange", "4" to "Yellow", "5" to "Blue"),
    val inMinutes: (Long) -> String = { "in $it min" },
    val now: String = "now",
    val departed: String = "departed",
)

private const val MINUTES_PLACEHOLDER = "\u0000"

@Composable
internal fun rememberDepartureText(): DepartureText {
    val inMinutes = stringResource(Res.string.departure_in_minutes, MINUTES_PLACEHOLDER)
    return DepartureText(
        modes = listOf("bus", "metro", "rem", "train").associateWith { transportLabel(TransportId(it), it) },
        metroColours = mapOf(
            "1" to stringResource(Res.string.metro_green),
            "2" to stringResource(Res.string.metro_orange),
            "4" to stringResource(Res.string.metro_yellow),
            "5" to stringResource(Res.string.metro_blue),
        ),
        inMinutes = { inMinutes.replace(MINUTES_PLACEHOLDER, it.toString()) },
        now = stringResource(Res.string.departure_now),
        departed = stringResource(Res.string.departure_departed),
    )
}

/** Labels a transit leg and adds the Montréal departure time when one is available. */
internal fun transitDepartureSummary(
    leg: RouteLeg,
    routeLabel: String?,
    nowMillis: Long,
    text: DepartureText = DepartureText(),
): String {
    val mode = text.modes[leg.transportId.value] ?: leg.transportId.value.replaceFirstChar { it.uppercase() }
    val name = leg.navigation?.routeShortName?.takeIf { it.isNotBlank() }
        ?: routeLabel?.takeIf { it.isNotBlank() }
        ?: ""
    val metroColour = if (leg.transportId.value == "metro") text.metroColours[name.trim()] else null
    val lineName = metroColour?.let { "$name ($it)" } ?: name
    val line = if (lineName.isBlank()) mode else "$mode $lineName"
    val timing = leg.transitTiming ?: return line
    val estimate = timing.estimatedDeparture.takeIf { timing.realtimeApplied && timing.predictionsFreshAt(nowMillis) }
    val departure = listOfNotNull(estimate, timing.scheduledDeparture).firstNotNullOfOrNull {
        runCatching { Instant.parse(it) }.getOrNull()
    } ?: return line
    val local = departure.toLocalDateTime(TimeZone.of("America/Toronto"))
    val clock = "${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}"
    val remaining = departure.toEpochMilliseconds() - nowMillis
    val countdown = when {
        remaining > 0 -> text.inMinutes(ceil(remaining / 60_000.0).toLong())
        remaining == 0L -> text.now
        else -> text.departed
    }
    return "$line $countdown ($clock)"
}
