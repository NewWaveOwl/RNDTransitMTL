/*
 * Main author(s): Jimmy (89%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: AI level-up (compass #118), ~89% of the lines
 */

package com.example.rnd_transit_mtl.View.compass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.russhwolf.settings.Settings

private const val SHAKE_TO_OPEN_COMPASS_KEY = "shakeToOpenCompass"

internal class CompassShakePreference(private val settings: Settings = Settings()) {
    var enabled by mutableStateOf(settings.getBoolean(SHAKE_TO_OPEN_COMPASS_KEY, defaultValue = true))
        private set

    fun updateEnabled(value: Boolean) {
        settings.putBoolean(SHAKE_TO_OPEN_COMPASS_KEY, value)
        enabled = value
    }
}
