package com.example.rnd_transit_mtl.data.trips

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.russhwolf.settings.Settings

internal const val FIRST_WILD_MODE_BADGE = "first_wild_mode"

/** Keeps the unlock on this device while the account's cloud write is pending. */
internal class WildModeAchievement(
    identity: String,
    private val settings: Settings = Settings(),
    private val onUnlocked: () -> Unit = {},
) {
    private enum class Status { Locked, Earned, Synced }

    private val key = "transit_${FIRST_WILD_MODE_BADGE}_$identity"
    private var status by mutableStateOf(settings.getStringOrNull(key).let { saved ->
        Status.entries.firstOrNull { it.name == saved } ?: Status.Locked
    })
    val earned: Boolean get() = status != Status.Locked
    val needsSync: Boolean get() = status == Status.Earned
    var unlockedInSession = false
        private set

    fun unlock() {
        if (earned) return
        save(Status.Earned)
        unlockedInSession = true
        onUnlocked()
    }

    fun acknowledgeSync() {
        if (needsSync) save(Status.Synced)
    }

    private fun save(next: Status) {
        settings.putString(key, next.name)
        status = next
    }
}

internal val LocalWildModeAchievement = staticCompositionLocalOf<WildModeAchievement?> { null }
