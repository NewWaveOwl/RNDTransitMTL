/*
 * Main author(s): Artiom (87%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.data.generation

import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.model.trip.RouteLeg
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.model.trip.TripTransportSnapshot
import kotlinx.serialization.Serializable
import kotlin.math.roundToLong
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** A set of outdoor points checked against the backend's map coverage for this request. */
@Serializable
internal data class WildModeOffer(
    val origin: Place,
    val minutes: Int,
    val walkingPreference: String,
    val destinations: List<GeoPoint>,
)

/** The compass destination and the planner choices to save when the user arrives. */
@Serializable
internal data class WildExploration(
    val origin: Place,
    val destination: GeoPoint,
    val startedAtMillis: Long = 0L,
    val tripId: TripId? = null,
    val plannedMinutes: Int? = null,
    val walkingPreference: String? = null,
    val title: String = "Wild Mode",
) {
    @OptIn(ExperimentalUuidApi::class)
    fun withTripId(): WildExploration = if (tripId == null) copy(tripId = TripId(Uuid.random().toString())) else this

    /** @param speedKmh The user's speed for this pace from Settings; null uses the standard pace speed. */
    fun asTrip(fallbackMinutes: Int, fallbackPace: String, now: Long, speedKmh: Double? = null): Trip {
        val walk = TransportId("walk")
        val pace = walkingPreference ?: fallbackPace
        val kilometresPerHour = speedKmh ?: when (pace) {
            "Dash" -> 6.8
            "Walk" -> 4.8
            else -> 3.0
        }
        val durationSeconds = (origin.point.distanceMetersTo(destination) * 3.6 / kilometresPerHour).roundToLong()
        return Trip(
            id = requireNotNull(tripId),
            status = TripStatus.Generated,
            title = title,
            description = "Wild Mode walk to a mystery point. Distance is measured along a straight line.",
            imageUrl = "",
            origin = origin,
            destination = Place("Mystery point", destination),
            legs = listOf(RouteLeg.straightLine(walk, origin.point, destination, durationSeconds)),
            plannedMinutes = Trip.coercePlannedMinutes(plannedMinutes ?: fallbackMinutes),
            selectedTransports = listOf(TripTransportSnapshot(walk, "Walk", usesRoutes = false)),
            selectedRoutes = emptyList(),
            attractionIntensity = 0f,
            createdAt = startedAtMillis.takeIf { it > 0 } ?: now,
            walkingPreference = pace,
            requestedTransportIds = listOf(walk),
        )
    }
}
