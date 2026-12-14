/*
 * Main author(s): Caio (95%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3)
 */

package com.example.rnd_transit_mtl.ui.units

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToLong

/** Units the app shows distances and speeds in. Trips and settings are always stored in metric. */
@Serializable
enum class DistanceUnit {
    @SerialName("km") Kilometres,
    @SerialName("mi") Miles,
}

internal const val KILOMETRES_PER_MILE = 1.609344
internal const val FEET_PER_METRE = 3.28084

/** [kilometres] (or km/h) expressed in this unit's long distance (km or mi). */
internal fun DistanceUnit.fromKilometres(kilometres: Double): Double =
    if (this == DistanceUnit.Miles) kilometres / KILOMETRES_PER_MILE else kilometres

/** A value in this unit's long distance (km or mi, or per hour) back in kilometres. */
internal fun DistanceUnit.toKilometres(value: Double): Double =
    if (this == DistanceUnit.Miles) value * KILOMETRES_PER_MILE else value

/**
 * [value] with exactly [decimals] decimal places and a dot separator, without a
 * JVM-only number formatter. [roundDown] truncates instead of rounding, for totals
 * that should never be overstated.
 */
internal fun fixedDecimals(value: Double, decimals: Int, roundDown: Boolean = false): String {
    val scale = 10.0.pow(decimals)
    val scaled = if (roundDown) floor(value * scale).toLong() else (value * scale).roundToLong()
    if (decimals == 0) return scaled.toString()
    val digits = abs(scaled).toString().padStart(decimals + 1, '0')
    val sign = if (scaled < 0) "-" else ""
    return "$sign${digits.dropLast(decimals)}.${digits.takeLast(decimals)}"
}
