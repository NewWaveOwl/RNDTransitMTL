package com.example.rnd_transit_mtl.data.generation

import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.trip.Place
import kotlinx.serialization.Serializable

/** A set of outdoor points checked against the backend's map coverage for this request. */
@Serializable
internal data class WildModeOffer(
    val origin: Place,
    val minutes: Int,
    val walkingPreference: String,
    val destinations: List<GeoPoint>,
)

/** A compass bearing, kept separate from routed trips and their trip history. */
@Serializable
internal data class WildExploration(val origin: Place, val destination: GeoPoint, val startedAtMillis: Long = 0L)
