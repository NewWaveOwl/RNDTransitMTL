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

private const val WALK_SPEED_KEY = "walkSpeedKmh"
private const val DASH_SPEED_KEY = "dashSpeedKmh"
private const val PENDING_SYNC_KEY = "paceSpeedsPendingSync"

/**
 * The walking and dash/running speeds from Settings, in km/h, kept on this device.
 *
 * This is where trip generation reads them, so they work for guests and still
 * apply when saving them to the account fails. A signed-in account's saved
 * speeds replace them when the account loads, unless this device has newer
 * speeds the account never received ([pendingSync]).
 */
internal class PaceSpeedPreference(private val settings: Settings = Settings()) {
    var walkSpeedKmh by mutableStateOf(stored(WALK_SPEED_KEY, DEFAULT_WALK_SPEED_KMH))
        private set
    var dashSpeedKmh by mutableStateOf(stored(DASH_SPEED_KEY, DEFAULT_DASH_SPEED_KMH))
        private set

    /** True when an account save failed after these speeds were changed on this device. */
    var pendingSync by mutableStateOf(settings.getBoolean(PENDING_SYNC_KEY, false))
        private set

    /**
     * Saves the valid speeds on this device; a null or out-of-range value keeps the current one.
     *
     * @param pendingSync Whether the account still has to receive these speeds.
     */
    fun update(walkKmh: Double?, dashKmh: Double?, pendingSync: Boolean = this.pendingSync) {
        walkKmh?.takeIf { it in SPEED_RANGE_KMH }?.let {
            settings.putDouble(WALK_SPEED_KEY, it)
            walkSpeedKmh = it
        }
        dashKmh?.takeIf { it in SPEED_RANGE_KMH }?.let {
            settings.putDouble(DASH_SPEED_KEY, it)
            dashSpeedKmh = it
        }
        storePendingSync(pendingSync)
    }

    /** The account now has this device's speeds. */
    fun markSynced() = storePendingSync(false)

    /** Takes the account's saved speeds, unless this device has newer ones the account never got. */
    fun applyAccount(walkKmh: Double?, dashKmh: Double?) {
        if (!pendingSync) update(walkKmh, dashKmh)
    }

    /** Speed in km/h for a planner pace, or null for Amble, which keeps the server's own speed. */
    fun speedFor(pace: String): Double? = when (pace) {
        "Walk" -> walkSpeedKmh
        "Dash" -> dashSpeedKmh
        else -> null
    }

    private fun storePendingSync(value: Boolean) {
        settings.putBoolean(PENDING_SYNC_KEY, value)
        pendingSync = value
    }

    private fun stored(key: String, default: Double) =
        settings.getDoubleOrNull(key)?.takeIf { it in SPEED_RANGE_KMH } ?: default
}

/** The device's walk and dash speeds; null outside the app (previews, tests), where defaults apply. */
internal val LocalPaceSpeeds = staticCompositionLocalOf<PaceSpeedPreference?> { null }
