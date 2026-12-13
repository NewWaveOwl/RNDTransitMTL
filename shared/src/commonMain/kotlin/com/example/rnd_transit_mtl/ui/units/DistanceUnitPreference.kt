package com.example.rnd_transit_mtl.ui.units

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.russhwolf.settings.Settings

private const val DISTANCE_UNIT_KEY = "distanceUnit"

/**
 * The km/mi choice from Settings, stored on this device so it applies at once,
 * before sign-in and for guests. A signed-in account's saved preference replaces
 * it when the account loads.
 */
internal class DistanceUnitPreference(private val settings: Settings = Settings()) {
    var unit by mutableStateOf(
        DistanceUnit.entries.firstOrNull { it.name == settings.getStringOrNull(DISTANCE_UNIT_KEY) }
            ?: DistanceUnit.Kilometres
    )
        private set

    fun update(value: DistanceUnit) {
        settings.putString(DISTANCE_UNIT_KEY, value.name)
        unit = value
    }
}

/** The unit in use. Static: changing it recomposes everything below, like the app language. */
val LocalDistanceUnit = staticCompositionLocalOf { DistanceUnit.Kilometres }

/** Changes and saves the unit on this device; a no-op outside the app (previews, tests). */
val LocalDistanceUnitChange = staticCompositionLocalOf<(DistanceUnit) -> Unit> { {} }

/** Formats distances and speeds in the unit in use and the app's language. */
internal val LocalDistanceFormat = staticCompositionLocalOf { DistanceFormat.Metric }
