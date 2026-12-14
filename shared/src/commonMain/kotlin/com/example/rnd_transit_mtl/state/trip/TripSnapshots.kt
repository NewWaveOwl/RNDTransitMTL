package com.example.rnd_transit_mtl.state.trip

import com.example.rnd_transit_mtl.model.trip.Trip
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

// Snapshot validation is strict. Only the known v1 schema has a migration path.
private const val SCHEMA_VERSION_KEY = "schemaVersion"

private val savedStateJson = Json {
    encodeDefaults = true
    ignoreUnknownKeys = false
}

internal fun encodeSnapshot(snapshot: TripsState): String =
    savedStateJson.encodeToString(TripsState.serializer(), snapshot)

internal fun decodeSnapshot(encoded: String): TripsState? =
    try {
        val savedVersion = savedStateJson.parseToJsonElement(encoded)
            .jsonObject[SCHEMA_VERSION_KEY]?.jsonPrimitive?.intOrNull
        if (savedVersion == 1) {
            savedStateJson.decodeFromString(TripsStateV1.serializer(), encoded).migrate()
        } else {
            savedStateJson.decodeFromString(
                TripsState.serializer(),
                encoded
            )
        }
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

internal fun detachedTrip(trip: Trip): Trip =
    trip.copy(
        legs = trip.legs.toList(),
        selectedTransports = trip.selectedTransports.toList(),
        selectedRoutes = trip.selectedRoutes.toList()
    )

internal fun detachedSnapshot(source: TripsState): TripsState =
    source.copy(
        activeTrip = source.activeTrip?.let {
            it.copy(trip = detachedTrip(it.trip))
        },
        completedTrips = source.completedTrips.map {
            detachedTrip(it)
        },
        cancelledTrips = source.cancelledTrips.map {
            detachedTrip(it)
        },
        reviewDrafts = source.reviewDrafts.toMap()
    )
