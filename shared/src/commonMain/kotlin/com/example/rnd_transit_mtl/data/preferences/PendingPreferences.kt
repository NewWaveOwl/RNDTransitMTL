/*
 * Main author(s): Caio (91%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3; README ML3 contribution table)
 */

package com.example.rnd_transit_mtl.data.preferences

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.rnd_transit_mtl.model.Accounts.UserPreferences
import com.russhwolf.settings.Settings
import kotlinx.serialization.json.Json

/**
 * Preferences one account saved in Settings that haven't reached the account yet,
 * kept on this device until a save succeeds.
 *
 * While they are here, they are what the account uses on this device: loading the
 * account applies them instead of its older saved preferences. Each owner has its
 * own entry, so they never apply to another account.
 *
 * @param owner The app's identity for the session, such as "account:<id>".
 */
internal class PendingPreferences(owner: String, private val settings: Settings = Settings()) {
    private val key = "$owner/pendingPreferences"

    /** The preferences waiting for the account, or null when the account is up to date. */
    var value by mutableStateOf(read())
        private set

    /** Keeps [preferences] until the account has them. */
    fun put(preferences: UserPreferences) {
        settings.putString(key, Json.encodeToString(preferences))
        value = preferences
    }

    /** The account now has the preferences. */
    fun clear() {
        settings.remove(key)
        value = null
    }

    private fun read(): UserPreferences? = settings.getStringOrNull(key)?.let {
        runCatching { Json.decodeFromString<UserPreferences>(it) }.getOrNull()
    }
}

/** The session owner's unsynced preferences; null outside the app and for guests. */
internal val LocalPendingPreferences = staticCompositionLocalOf<PendingPreferences?> { null }
