/*
 * Main author(s): Caio (94%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3; README ML3 contribution table)
 */

package com.example.rnd_transit_mtl.View.current_trip

import androidx.compose.runtime.Composable
import com.example.rnd_transit_mtl.model.trip.GuidanceText
import com.example.rnd_transit_mtl.ui.language.template
import com.example.rnd_transit_mtl.ui.language.transportLabel
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat

/** Direction phrases in the app's language, for [com.example.rnd_transit_mtl.model.trip.guidanceAt]. */
@Composable
internal fun rememberGuidanceText(): GuidanceText {
    val walk = transportLabel(com.example.rnd_transit_mtl.model.ids.TransportId("walk"), "Walk")
    val modes = listOf("walk", "bike", "bus", "metro", "train", "rem")
        .associateWith { transportLabel(com.example.rnd_transit_mtl.model.ids.TransportId(it), it) }
    val section = template(Res.string.guide_section, 3)
    val arriveAt = template(Res.string.guide_arrive_at, 1)
    val at = template(Res.string.guide_at, 1)
    val towards = template(Res.string.guide_towards, 1)
    val on = template(Res.string.guide_on, 1)
    val waitFor = template(Res.string.guide_wait_for, 1)
    val thenBoard = template(Res.string.guide_then_board, 1)
    val continueWith = template(Res.string.guide_continue_with, 1)
    val ride = template(Res.string.guide_ride, 1)
    val getOff = template(Res.string.guide_get_off, 2)
    val followPreview = template(Res.string.guide_follow_preview, 1)
    val inDistance = template(Res.string.guide_in_distance, 2)
    val units = LocalDistanceFormat.current
    val goTo = template(Res.string.guide_go_to, 1)
    val startOn = template(Res.string.guide_start_on, 1)
    val startTowards = template(Res.string.guide_start_towards, 1)
    val continueOn = template(Res.string.guide_continue_on, 1)
    val onto = template(Res.string.guide_onto, 2)
    val roundaboutExit = template(Res.string.guide_roundabout_exit, 1)
    val turnLeft = stringResource(Res.string.guide_turn_left)
    val turnSharpLeft = stringResource(Res.string.guide_turn_sharp_left)
    val bearLeft = stringResource(Res.string.guide_bear_left)
    val turnRight = stringResource(Res.string.guide_turn_right)
    val turnSharpRight = stringResource(Res.string.guide_turn_sharp_right)
    val bearRight = stringResource(Res.string.guide_bear_right)
    val uTurn = stringResource(Res.string.guide_u_turn)
    val roundabout = stringResource(Res.string.guide_roundabout)
    val elevator = stringResource(Res.string.guide_elevator)
    return GuidanceText(
        modeLabel = { id, label -> if (id.value == "walking") walk else modes[id.value] ?: label },
        section = { index, count, label -> section(index, count, label) },
        destinationReached = stringResource(Res.string.guide_destination_reached),
        finishAndReview = stringResource(Res.string.guide_finish_and_review),
        arriveAt = { arriveAt(it) },
        at = { at(it) },
        towards = { towards(it) },
        on = { on(it) },
        waitFor = { waitFor(it) },
        thenBoard = { thenBoard(it) },
        continueWith = { continueWith(it) },
        ride = { ride(it) },
        getOff = { stop, next -> getOff(stop, next) },
        followPreview = { followPreview(it) },
        inMeters = { meters, action -> inDistance(units.shortDistance(meters.toDouble()), action) },
        goTo = { goTo(it) },
        startOn = { startOn(it) },
        startTowards = { startTowards(it) },
        continueOn = { continueOn(it) },
        onto = { turn, street -> onto(turn, street) },
        turns = mapOf(
            "LEFT" to turnLeft,
            "HARD_LEFT" to turnSharpLeft,
            "SLIGHTLY_LEFT" to bearLeft,
            "RIGHT" to turnRight,
            "HARD_RIGHT" to turnSharpRight,
            "SLIGHTLY_RIGHT" to bearRight,
            "UTURN_LEFT" to uTurn,
            "UTURN_RIGHT" to uTurn,
            "CIRCLE_CLOCKWISE" to roundabout,
            "CIRCLE_COUNTERCLOCKWISE" to roundabout,
            "ELEVATOR" to elevator,
        ),
        roundaboutExit = { roundaboutExit(it) },
        keepGoing = stringResource(Res.string.guide_continue),
    )
}
