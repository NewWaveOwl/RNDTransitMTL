/*
 * Main author(s): Jimmy (93%)
 * AI-generated: ~50% (source: Jimmy ML4B AI usage summary; README ML3 contribution table)
 */

package com.example.rnd_transit_mtl.state.trip

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.serialization.json.Json

/** Lets a host retain the active trip when leaving the page destroys its composition. */
internal interface ActiveTripSessionStorage {
    fun read(identity: String): String?
    fun write(identity: String, snapshot: String?)
    fun persistHandoff(identity: String, snapshot: String): Boolean
}

internal val LocalActiveTripSessionStorage = staticCompositionLocalOf<ActiveTripSessionStorage?> { null }

/** Keeps each account's trips while the active navigation session changes. */
class SessionTripsStores private constructor(
    private val stores: MutableMap<String, TripsStore>,
) {
    constructor() : this(mutableMapOf())

    fun forIdentity(identity: String): TripsStore = forIdentity(identity, null)

    internal fun forIdentity(identity: String, storage: ActiveTripSessionStorage?): TripsStore =
        stores.getOrPut(identity) {
            storage?.read(identity)?.let { TripsStore.fromSavedStateJson(it) } ?: TripsStore()
        }.also { store ->
            if (identity == "guest" && store.state.value.guestAchievements == null) {
                store.restoreGuestHistory(store.completedTrips + store.cancelledTrips)
            }
        }

    internal suspend fun saveActiveTrip(identity: String, store: TripsStore, storage: ActiveTripSessionStorage) {
        snapshotFlow { store.state.value.activeTrip }.collect { activeTrip ->
            writeActiveTrip(identity, activeTrip, storage)
        }
    }

    internal fun writeActiveTrip(identity: String, active: ActiveTripState?, storage: ActiveTripSessionStorage) {
        storage.write(identity, active?.let { Json.encodeToString(TripsState(activeTrip = it)) })
    }

    internal fun persistHandoffTrip(identity: String, active: ActiveTripState, storage: ActiveTripSessionStorage): Boolean =
        storage.persistHandoff(identity, Json.encodeToString(TripsState(activeTrip = active)))

    internal fun recoverActiveTrip(identity: String, store: TripsStore, storage: ActiveTripSessionStorage) {
        if (store.activeTrip != null) return
        val saved = storage.read(identity)?.let { TripsStore.fromSavedStateJson(it) }
        saved?.state?.value?.activeTrip?.let(store::recoverActiveTrip)
    }

    fun clearAccountStores(except: String? = null) = clearAccountStores(except, null)

    internal fun clearAccountStores(except: String?, storage: ActiveTripSessionStorage?) {
        stores.keys.removeAll { identity ->
            val remove = identity.startsWith("account:") && identity != except
            if (remove) storage?.write(identity, null)
            remove
        }
    }

    companion object {
        val Saver: Saver<SessionTripsStores, Map<String, String>> = Saver(
            save = { holder -> holder.stores.mapValues { it.value.toSavedStateJson() } },
            restore = { saved ->
                SessionTripsStores(saved.mapNotNull { (identity, json) ->
                    TripsStore.fromSavedStateJson(json)?.let { identity to it }
                }.toMap().toMutableMap())
            },
        )
    }
}
