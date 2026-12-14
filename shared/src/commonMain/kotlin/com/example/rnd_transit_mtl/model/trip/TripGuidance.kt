/*
 * Main author(s): Caio (50%), Artiom (50%)
 * AI-generated: ~80% (source: ML4B decision log M4B-A3; README ML3 contribution table)
 * Not counted as human-written code: AI level-up (OTP routing #75), ~43% of the lines
 */

package com.example.rnd_transit_mtl.model.trip

import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.ids.TransportId
import kotlin.math.roundToInt

/** Instructions for the same geometry-based playback position used by the trip map. */
data class TripGuidance(
    val legIndex: Int,
    val section: String,
    val currentAction: String,
    val nextAction: String,
    val nextIsLeftTurn: Boolean = false,
    /** [currentAction] without the mode, for the one-line banner ("Continue on Rue X"). */
    val compactAction: String = currentAction,
)

/**
 * Phrases used to build directions. The defaults are English; the app passes its
 * own language's phrases (see rememberGuidanceText in View/current_trip).
 * Optional parts such as [at] and [towards] are joined to the sentence with a space.
 */
data class GuidanceText(
    val modeLabel: (TransportId, String) -> String = { _, label -> label },
    val section: (Int, Int, String) -> String = { index, count, label -> "Section $index of $count: $label" },
    val destinationReached: String = "Destination reached",
    val finishAndReview: String = "Finish and review your trip",
    val arriveAt: (String) -> String = { "Arrive at $it" },
    val at: (String) -> String = { "at $it" },
    val towards: (String) -> String = { "towards $it" },
    val on: (String) -> String = { "on $it" },
    val waitFor: (String) -> String = { "Wait for $it" },
    val thenBoard: (String) -> String = { "$it, then board" },
    val continueWith: (String) -> String = { "Continue with $it" },
    val ride: (String) -> String = { "Ride $it" },
    val getOff: (String, String) -> String = { stop, next -> "Get off$stop. $next" },
    val followPreview: (String) -> String = { "Follow the preview section: $it" },
    val inMeters: (Int, String) -> String = { meters, action -> "In $meters m, $action" },
    val goTo: (String) -> String = { "Go to $it" },
    val startOn: (String) -> String = { "Start on $it" },
    val startTowards: (String) -> String = { "Start towards $it" },
    val continueOn: (String) -> String = { "Continue on $it" },
    val onto: (String, String) -> String = { turn, street -> "$turn onto $street" },
    /** Turn phrases by provider relative direction; anything else is [keepGoing]. */
    val turns: Map<String, String> = mapOf(
        "LEFT" to "Turn left",
        "HARD_LEFT" to "Turn sharply left",
        "SLIGHTLY_LEFT" to "Bear left",
        "RIGHT" to "Turn right",
        "HARD_RIGHT" to "Turn sharply right",
        "SLIGHTLY_RIGHT" to "Bear right",
        "UTURN_LEFT" to "Make a U-turn",
        "UTURN_RIGHT" to "Make a U-turn",
        "CIRCLE_CLOCKWISE" to "Take the roundabout",
        "CIRCLE_COUNTERCLOCKWISE" to "Take the roundabout",
        "ELEVATOR" to "Take the elevator",
    ),
    val roundaboutExit: (String) -> String = { "Take the roundabout exit $it" },
    val keepGoing: String = "Continue",
)

private fun String.withPart(part: String?): String = if (part.isNullOrEmpty()) this else "$this $part"

/** Human-readable mode and line, using saved provider labels rather than a catalogue lookup.
 * @param legIndex Index in travel order.
 */
fun Trip.legLabel(legIndex: Int, text: GuidanceText = GuidanceText()): String {
    val leg = legs[legIndex]
    val mode = text.modeLabel(leg.transportId, selectedTransports.first { it.id == leg.transportId }.label)
    val route = leg.navigation?.routeShortName?.takeIf { it.isNotBlank() }
        ?: selectedRoutes.firstOrNull { it.id == leg.routeId }?.label
    return if (route == null) mode else "$mode $route"
}

/** Derives current and upcoming actions without a second timer or location source.
 * Street step distances are scaled to the drawn leg length, matching the simulated pointer.
 * Missing instructions on older trips use only their saved mode and route labels.
 * @param progress Whole-route distance fraction; non-finite values mean the start.
 */
fun Trip.guidanceAt(progress: Float, text: GuidanceText = GuidanceText()): TripGuidance {
    val fraction = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    val lengths = legs.map { leg -> leg.geometry.zipWithNext().sumOf { (a, b) -> a.distanceMetersTo(b) } }
    var remaining = lengths.sum() * fraction
    var index = legs.lastIndex
    for (candidate in legs.indices) {
        if (remaining < lengths[candidate]) {
            index = candidate
            break
        }
        remaining = (remaining - lengths[candidate]).coerceAtLeast(0.0)
    }
    val leg = legs[index]
    val label = legLabel(index, text)
    val section = text.section(index + 1, legs.size, label)
    if (fraction == 1f) return TripGuidance(index, section, text.destinationReached, text.finishAndReview)
    val legFraction = if (lengths[index] > 0) (remaining / lengths[index]).coerceIn(0.0, 1.0) else 0.0
    val nextLeg = legs.getOrNull(index + 1)
    val nextAction = if (nextLeg == null) {
        text.arriveAt(destination.label)
    } else if (nextLeg.routeId != null) {
        val stop = nextLeg.navigation?.fromName?.takeIf { it.isNotBlank() }?.let(text.at)
        text.thenBoard(text.waitFor(legLabel(index + 1, text)).withPart(stop)).withPart(nextLeg.navigation.towards(text))
    } else {
        text.continueWith(legLabel(index + 1, text)).withPart(nextLeg.navigation?.steps?.firstOrNull()?.street()?.let(text.on))
    }
    if (leg.routeId != null) {
        val stop = leg.navigation?.toName?.takeIf { it.isNotBlank() }?.let { " " + text.at(it) }.orEmpty()
        return TripGuidance(index, section, text.ride(label).withPart(leg.navigation.towards(text)), text.getOff(stop, nextAction))
    }
    val steps = leg.navigation?.steps.orEmpty()
    val stepLength = steps.sumOf { it.distanceMeters }
    if (steps.isEmpty() || stepLength <= 0.0) {
        val action = if (leg.isRouted) text.continueWith(label) else text.followPreview(label)
        return TripGuidance(index, section, action, nextAction)
    }
    var stepRemaining = stepLength * legFraction
    var stepIndex = steps.lastIndex
    for (candidate in steps.indices) {
        if (stepRemaining < steps[candidate].distanceMeters) {
            stepIndex = candidate
            break
        }
        stepRemaining = (stepRemaining - steps[candidate].distanceMeters).coerceAtLeast(0.0)
    }
    val step = steps[stepIndex]
    val upcoming = steps.getOrNull(stepIndex + 1)
    val turning = stepRemaining < 15 && step.relativeDirection != "DEPART"
    val action = if (turning) step.manoeuvre(text) else text.continueWith(label).withPart(step.street()?.let(text.on))
    // The one-line banner drops the mode: "Continue on Rue X".
    val compact = if (!turning) step.street()?.let(text.continueOn) ?: action else action
    val next = upcoming?.let {
        text.inMeters(
            (step.distanceMeters - stepRemaining).roundToInt().coerceAtLeast(1),
            it.manoeuvre(text).replaceFirstChar { char -> char.lowercase() },
        )
    } ?: nextAction
    return TripGuidance(index, section, action, next, upcoming?.relativeDirection in leftTurns, compact)
}

private val leftTurns = setOf("LEFT", "HARD_LEFT", "SLIGHTLY_LEFT")

/**
 * Compact street hint; detailed section/next guidance remains available on expansion.
 * @param progress Distance fraction matched to the current position.
 * @param userPosition Measured GPS point, or null for explicit debug playback.
 */
fun Trip.compactGuidanceAt(progress: Float, userPosition: GeoPoint? = null, text: GuidanceText = GuidanceText()): String {
    val fraction = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    val distanceFromStart = userPosition?.distanceMetersTo(origin.point)
        ?: (legs.sumOf { leg -> leg.geometry.zipWithNext().sumOf { (a, b) -> a.distanceMetersTo(b) } } * fraction)
    if (fraction <= 0.03f) {
        if (distanceFromStart > 30.0) return text.goTo(origin.label)
        val street = legs.first().navigation?.steps?.firstOrNull { !it.bogusName && !it.streetName.isNullOrBlank() }?.streetName
        return street?.let(text.startOn) ?: text.startTowards(destination.label)
    }
    return guidanceAt(fraction, text).compactAction
}

/** Destination signage saved on a transit leg. */
private fun LegNavigation?.towards(text: GuidanceText): String? =
    this?.headsign?.takeIf { it.isNotBlank() }?.let(text.towards)

/** Generated street names are deliberately omitted from spoken-style guidance. */
private fun NavigationStep.street(): String? = streetName?.takeIf { !bogusName && it.isNotBlank() }

/** Formats the provider's manoeuvre without guessing an unavailable street or turn. */
private fun NavigationStep.manoeuvre(text: GuidanceText): String {
    val street = street()
    val roundabout = relativeDirection == "CIRCLE_CLOCKWISE" || relativeDirection == "CIRCLE_COUNTERCLOCKWISE"
    val turn = if (roundabout && exit != null) text.roundaboutExit(exit.toString())
    else text.turns[relativeDirection] ?: text.keepGoing
    return when {
        street == null -> turn
        turn == text.keepGoing -> text.continueOn(street)
        else -> text.onto(turn, street)
    }
}
