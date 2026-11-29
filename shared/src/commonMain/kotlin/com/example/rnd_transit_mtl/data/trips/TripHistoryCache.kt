package com.example.rnd_transit_mtl.data.trips

import com.example.rnd_transit_mtl.model.trip.Trip
import kotlinx.serialization.json.Json

/** A best-effort snapshot of cloud History for one account. */
internal class TripHistoryCache(owner: String, private val settings: ChunkedTripSettings? = null) {
    private val key = "transit_trip_history_v1_$owner"
    private val storage by lazy { settings ?: ChunkedTripSettings() }

    fun read(): TripHistoryPage? = runCatching {
        val snapshot = storage.read(key) ?: return null
        if (snapshot.startsWith("[")) {
            TripHistoryPage(Json.decodeFromString<List<Trip>>(snapshot))
        } else {
            Json.decodeFromString<TripHistoryPage>(snapshot)
        }
    }.getOrNull()

    fun write(page: TripHistoryPage) {
        runCatching { storage.write(key, Json.encodeToString(page)) }
    }
}
