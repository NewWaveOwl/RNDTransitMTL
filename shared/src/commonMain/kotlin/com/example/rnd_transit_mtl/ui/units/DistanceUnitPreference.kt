/*
 * Main author(s): Caio (92%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3; README ML3 contribution table)
 */

package com.example.rnd_transit_mtl.ui.units

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.russhwolf.settings.Settings

private const val DISTANCE_UNIT_KEY = "distanceUnit"

/**
 * The km/mi choice from Settings, stored on this device for each owner (an account or
 * the guest) so it applies at once. A signed-in account's saved preference replaces it
 * when the account loads.
 *
 * Until [useOwner] is called, it shows the last unit used on this device.
 */
internal class DistanceUnitPreference(private val settings: Settings = Settings()) {
    private var owner: String? = null

    var unit by mutableStateOf(stored(DISTANCE_UNIT_KEY) ?: DistanceUnit.Kilometres)
        private set

    /** Switches to [owner]'s unit, or kilometres when that owner never chose one. */
    fun useOwner(owner: String) {
        this.owner = owner
        show(stored("$owner/$DISTANCE_UNIT_KEY") ?: DistanceUnit.Kilometres)
    }

    fun update(value: DistanceUnit) {
        owner?.let { settings.putString("$it/$DISTANCE_UNIT_KEY", value.name) }
        show(value)
    }

    private fun show(value: DistanceUnit) {
        // The device-wide copy is only what the next launch shows before the session is known.
        settings.putString(DISTANCE_UNIT_KEY, value.name)
        unit = value
    }

    private fun stored(key: String) = DistanceUnit.entries.firstOrNull { it.name == settings.getStringOrNull(key) }
}

/** The unit in use. Static: changing it recomposes everything below, like the app language. */
val LocalDistanceUnit = staticCompositionLocalOf { DistanceUnit.Kilometres }

/** Changes and saves the unit on this device; a no-op outside the app (previews, tests). */
val LocalDistanceUnitChange = staticCompositionLocalOf<(DistanceUnit) -> Unit> { {} }

/** Formats distances and speeds in the unit in use and the app's language. */
internal val LocalDistanceFormat = staticCompositionLocalOf { DistanceFormat.Metric }
