/*
 * Main author(s): Caio (100%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3)
 */

package com.example.rnd_transit_mtl.ui.units

import kotlin.math.roundToInt

/** Unit symbols in the app's language, such as "ft" in English and "pi" in French. */
internal data class UnitSymbols(
    val kilometres: String = "km",
    val miles: String = "mi",
    val metres: String = "m",
    val feet: String = "ft",
    val kilometresPerHour: String = "km/h",
    val milesPerHour: String = "mph",
)

/** Below this many feet a short distance is shown in feet, above it in miles. */
private const val FEET_SHOWN_BELOW = 1_000

/**
 * Turns metric values into text in the chosen [unit]. Every distance and speed the
 * app shows goes through here, so switching km/mi changes them all at once.
 *
 * @property unit Unit to show.
 * @property symbols Unit symbols in the app's language.
 */
internal class DistanceFormat(val unit: DistanceUnit, private val symbols: UnitSymbols = UnitSymbols()) {
    /** "km" or "mi". */
    val distanceSymbol: String get() = if (unit == DistanceUnit.Miles) symbols.miles else symbols.kilometres

    /** "km/h" or "mph". */
    val speedSymbol: String get() = if (unit == DistanceUnit.Miles) symbols.milesPerHour else symbols.kilometresPerHour

    /** Just the number of a trip-length distance, such as "3.4", for templates that add the symbol. */
    fun distanceNumber(kilometres: Double, decimals: Int = 1, roundDown: Boolean = false): String =
        fixedDecimals(unit.fromKilometres(kilometres), decimals, roundDown)

    /** A trip-length distance such as "3.4 km" or "2.1 mi". */
    fun distance(kilometres: Double, decimals: Int = 1, roundDown: Boolean = false): String =
        "${distanceNumber(kilometres, decimals, roundDown)} $distanceSymbol"

    /**
     * A short distance such as "120 m"; in miles mode feet ("390 ft"), or miles
     * once it reaches 1,000 ft ("0.19 mi").
     */
    fun shortDistance(metres: Double): String {
        if (unit == DistanceUnit.Kilometres) return "${metres.roundToInt()} ${symbols.metres}"
        val feet = metres * FEET_PER_METRE
        return if (feet < FEET_SHOWN_BELOW) "${feet.roundToInt()} ${symbols.feet}"
        else "${fixedDecimals(metres / 1_000.0 / KILOMETRES_PER_MILE, 2)} ${symbols.miles}"
    }

    /** Just the number of a speed, such as "18". */
    fun speedNumber(kilometresPerHour: Double, decimals: Int = 0): String =
        fixedDecimals(unit.fromKilometres(kilometresPerHour), decimals)

    /** A speed such as "18 km/h" or "11 mph". */
    fun speed(kilometresPerHour: Double, decimals: Int = 0): String =
        "${speedNumber(kilometresPerHour, decimals)} $speedSymbol"

    companion object {
        /** Kilometres with English symbols: the default outside the app, in previews and tests. */
        val Metric = DistanceFormat(DistanceUnit.Kilometres)
    }
}
