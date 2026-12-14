/*
 * Main author(s): Jimmy (98%)
 * AI-generated: ~50% (source: Jimmy ML4B AI usage summary; README ML3 contribution table)
 */

package com.example.rnd_transit_mtl.data.trips

import com.example.rnd_transit_mtl.model.trip.Trip
import kotlinx.serialization.json.Json

/** A best-effort snapshot of cloud History for one account. */
internal class TripHistoryCache(
    owner: String,
    settings: ChunkedTripSettings? = null,
    private val isCurrentOwner: () -> Boolean = { true },
) {
    private val key = PREFIX + owner
    private val storage by lazy { settings ?: ChunkedTripSettings() }
    private var cleared = false

    fun read(): TripHistoryPage? = runCatching {
        val snapshot = storage.read(key) ?: return null
        if (snapshot.startsWith("[")) {
            TripHistoryPage(Json.decodeFromString<List<Trip>>(snapshot))
        } else {
            Json.decodeFromString<TripHistoryPage>(snapshot)
        }
    }.getOrNull()

    fun write(page: TripHistoryPage) {
        if (cleared || !isCurrentOwner()) return
        runCatching { storage.write(key, Json.encodeToString(page)) }
    }

    fun clear() {
        cleared = true
        runCatching { storage.clear(key) }
    }

    companion object {
        private const val PREFIX = "transit_trip_history_v1_"

        /** Also removes older account snapshots and orphaned chunks from existing installations. */
        fun clearInactive(activeOwner: String? = null, storage: ChunkedTripSettings? = null) {
            runCatching { (storage ?: ChunkedTripSettings()).clearPrefix(PREFIX, activeOwner?.let { PREFIX + it }) }
        }
    }
}
