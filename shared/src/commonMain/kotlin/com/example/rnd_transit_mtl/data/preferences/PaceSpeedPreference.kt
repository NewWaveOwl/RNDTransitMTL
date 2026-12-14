/*
 * Main author(s): Caio (93%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3; README ML3 contribution table)
 */

package com.example.rnd_transit_mtl.data.preferences

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.russhwolf.settings.Settings

internal const val DEFAULT_WALK_SPEED_KMH = 4.8
internal const val DEFAULT_DASH_SPEED_KMH = 6.8

/** Walk and dash speeds Settings accepts, in km/h. The backend checks the same range. */
internal val SPEED_RANGE_KMH = 1.0..30.0

/**
 * The walking and dash/running speeds from Settings, in km/h, kept on this device
 * for one owner: a signed-in account or the guest.
 *
 * Trip generation reads them from here, so they work for guests. Each owner has its
 * own entry, so one account's speeds never reach another account.
 *
 * @param owner The app's identity for the session, such as "account:<id>" or "guest".
 */
internal class PaceSpeedPreference(owner: String = "guest", private val settings: Settings = Settings()) {
    private val walkKey = "$owner/walkSpeedKmh"
    private val dashKey = "$owner/dashSpeedKmh"

    var walkSpeedKmh by mutableStateOf(stored(walkKey, DEFAULT_WALK_SPEED_KMH))
        private set
    var dashSpeedKmh by mutableStateOf(stored(dashKey, DEFAULT_DASH_SPEED_KMH))
        private set

    /** Saves the valid speeds on this device; a null or out-of-range value keeps the current one. */
    fun update(walkKmh: Double?, dashKmh: Double?) {
        walkKmh?.takeIf { it in SPEED_RANGE_KMH }?.let {
            settings.putDouble(walkKey, it)
            walkSpeedKmh = it
        }
        dashKmh?.takeIf { it in SPEED_RANGE_KMH }?.let {
            settings.putDouble(dashKey, it)
            dashSpeedKmh = it
        }
    }

    /** Speed in km/h for a planner pace, or null for Amble, which keeps the server's own speed. */
    fun speedFor(pace: String): Double? = when (pace) {
        "Walk" -> walkSpeedKmh
        "Dash" -> dashSpeedKmh
        else -> null
    }

    private fun stored(key: String, default: Double) =
        settings.getDoubleOrNull(key)?.takeIf { it in SPEED_RANGE_KMH } ?: default
}

/** The session owner's walk and dash speeds; null outside the app (previews, tests), where defaults apply. */
internal val LocalPaceSpeeds = staticCompositionLocalOf<PaceSpeedPreference?> { null }
