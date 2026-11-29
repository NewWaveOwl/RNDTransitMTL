package com.example.rnd_transit_mtl.data.trips

import com.example.rnd_transit_mtl.model.trip.Trip
import kotlinx.serialization.json.Json

/** A best-effort snapshot of cloud History for one account. */
internal class TripHistoryCache(owner: String) {
    private val key = "transit_trip_history_v1_$owner"
    private val storage by lazy { ChunkedTripSettings() }

    fun read(): List<Trip>? = runCatching {
        storage.read(key)?.let { Json.decodeFromString<List<Trip>>(it) }
    }.getOrNull()

    fun write(trips: List<Trip>) {
        runCatching { storage.write(key, Json.encodeToString(trips)) }
    }
}
