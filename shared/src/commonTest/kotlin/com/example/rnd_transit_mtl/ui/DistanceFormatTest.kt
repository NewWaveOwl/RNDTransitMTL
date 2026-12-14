/*
 * Main author(s): Caio (97%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl.ui

import com.example.rnd_transit_mtl.model.Accounts.UserPreferences
import com.example.rnd_transit_mtl.ui.language.AppLanguage
import com.example.rnd_transit_mtl.ui.units.DistanceFormat
import com.example.rnd_transit_mtl.ui.units.DistanceUnit
import com.example.rnd_transit_mtl.ui.units.UnitSymbols
import com.example.rnd_transit_mtl.ui.units.fixedDecimals
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class DistanceFormatTest {
    private val miles = DistanceFormat(DistanceUnit.Miles)

    @Test
    fun metricKeepsTheTextTheAppShowedBefore() {
        val metric = DistanceFormat.Metric
        assertEquals("3.4 km", metric.distance(3.44))
        assertEquals("3.0 km", metric.distance(3.0))
        assertEquals("0.05 km", metric.distance(0.049, decimals = 2))
        assertEquals("1.9 km", metric.distance(1.99, roundDown = true))
        assertEquals("120 m", metric.shortDistance(119.6))
        assertEquals("18 km/h", metric.speed(18.0))
        assertEquals("12.5 km/h", metric.speed(12.46, decimals = 1))
    }

    @Test
    fun milesConvertDistancesAndSpeeds() {
        assertEquals("1.0 mi", miles.distance(1.609344))
        assertEquals("6.2 mi", miles.distance(10.0))
        assertEquals("5 mph", miles.speed(8.0))
        assertEquals("20 mph", miles.speed(32.0))
        assertEquals("mi", miles.distanceSymbol)
        assertEquals("mph", miles.speedSymbol)
    }

    @Test
    fun shortDistancesUseFeetThenMiles() {
        assertEquals("820 ft", miles.shortDistance(250.0))
        assertEquals("984 ft", miles.shortDistance(300.0))
        assertEquals("0.25 mi", miles.shortDistance(400.0))
    }

    @Test
    fun symbolsFollowTheLanguage() {
        val french = DistanceFormat(DistanceUnit.Miles, UnitSymbols(feet = "pi", milesPerHour = "mi/h"))
        assertEquals("164 pi", french.shortDistance(50.0))
        assertEquals("3 mi/h", french.speed(4.8))
    }

    @Test
    fun fixedDecimalsPadsAndRounds() {
        assertEquals("0.07", fixedDecimals(0.065, 2))
        assertEquals("12", fixedDecimals(11.6, 0))
        assertEquals("-1.5", fixedDecimals(-1.5, 1))
    }

    @Test
    fun preferencesUseSnakeCaseKeysAndIgnoreUnknownOnes() {
        val json = Json
        val preferences = UserPreferences(DistanceUnit.Miles, AppLanguage.French, 5.0, 9.5)
        val encoded = json.encodeToString(UserPreferences.serializer(), preferences)
        assertEquals("""{"distance_unit":"mi","language":"fr","walk_speed_kmh":5.0,"dash_speed_kmh":9.5}""", encoded)
        assertEquals(
            UserPreferences(distanceUnit = DistanceUnit.Kilometres),
            json.decodeFromString(UserPreferences.serializer(), """{"distance_unit":"km","added_later":true}"""),
        )
    }
}
