/*
 * Main author(s): Caio (93%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3; README ML3 contribution table)
 */

package com.example.rnd_transit_mtl.model.Accounts

import com.example.rnd_transit_mtl.ui.language.AppLanguage
import com.example.rnd_transit_mtl.ui.units.DistanceUnit
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonIgnoreUnknownKeys

/**
 * Settings that follow a signed-in account between devices, stored as the
 * `users.preferences` JSON object. A missing field means "use the default".
 *
 * Unknown keys are ignored so an older app version can still read preferences
 * that a newer one added to.
 *
 * @property distanceUnit Kilometres or miles for every distance and speed shown.
 * @property language App language.
 * @property walkSpeedKmh Speed used when Walk is selected, in km/h.
 * @property dashSpeedKmh Speed used when Dash is selected, in km/h.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonIgnoreUnknownKeys
data class UserPreferences(
    @SerialName("distance_unit") val distanceUnit: DistanceUnit? = null,
    @SerialName("language") val language: AppLanguage? = null,
    @SerialName("walk_speed_kmh") val walkSpeedKmh: Double? = null,
    @SerialName("dash_speed_kmh") val dashSpeedKmh: Double? = null,
)
