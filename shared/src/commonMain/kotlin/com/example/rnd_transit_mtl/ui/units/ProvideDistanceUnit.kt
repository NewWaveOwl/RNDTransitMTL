/*
 * Main author(s): Caio (89%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3)
 */

package com.example.rnd_transit_mtl.ui.units

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.unit_feet
import rnd_transit_mtl.shared.generated.resources.unit_kilometres
import rnd_transit_mtl.shared.generated.resources.unit_kilometres_per_hour
import rnd_transit_mtl.shared.generated.resources.unit_metres
import rnd_transit_mtl.shared.generated.resources.unit_miles
import rnd_transit_mtl.shared.generated.resources.unit_miles_per_hour

/**
 * Provides [LocalDistanceUnit], [LocalDistanceUnitChange] and [LocalDistanceFormat]
 * from [preference]. Place it inside the language provider so symbols follow the language.
 */
@Composable
internal fun ProvideDistanceUnit(preference: DistanceUnitPreference, content: @Composable () -> Unit) {
    val symbols = UnitSymbols(
        kilometres = stringResource(Res.string.unit_kilometres),
        miles = stringResource(Res.string.unit_miles),
        metres = stringResource(Res.string.unit_metres),
        feet = stringResource(Res.string.unit_feet),
        kilometresPerHour = stringResource(Res.string.unit_kilometres_per_hour),
        milesPerHour = stringResource(Res.string.unit_miles_per_hour),
    )
    val unit = preference.unit
    val format = remember(unit, symbols) { DistanceFormat(unit, symbols) }
    CompositionLocalProvider(
        LocalDistanceUnit provides unit,
        LocalDistanceUnitChange provides preference::update,
        LocalDistanceFormat provides format,
        content = content,
    )
}
