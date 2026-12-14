/*
 * Main author(s): Caio (92%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3; README ML3 contribution table)
 */

package com.example.rnd_transit_mtl.ui.language

import androidx.compose.runtime.Composable
import rnd_transit_mtl.shared.generated.resources.*

/** A stored walking pace ("Amble", "Walk", "Dash") in the app's language. */
@Composable
fun walkingPaceLabel(pace: String): String = when (pace) {
    "Amble" -> stringResource(Res.string.pace_amble)
    "Walk" -> stringResource(Res.string.pace_walk)
    "Dash" -> stringResource(Res.string.pace_dash)
    else -> pace
}

/** A stored attraction id ("Nature", "Free places"…) in the app's language. */
@Composable
fun attractionLabel(id: String): String = when (id) {
    "Nature" -> stringResource(Res.string.attraction_nature)
    "Culture" -> stringResource(Res.string.attraction_culture)
    "Food" -> stringResource(Res.string.attraction_food)
    "Surprise" -> stringResource(Res.string.attraction_surprise)
    "Free places" -> stringResource(Res.string.attraction_free_places)
    "Outdoors" -> stringResource(Res.string.attraction_outdoors)
    else -> id
}
