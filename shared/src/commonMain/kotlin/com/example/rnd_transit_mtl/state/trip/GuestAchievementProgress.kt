package com.example.rnd_transit_mtl.state.trip

import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** Completion receipts and cumulative distances survive removing the underlying guest trips. */
@Serializable
data class GuestAchievementProgress(
    val receipts: Set<TripId> = emptySet(),
    val walkingMeters: Double = 0.0,
    val totalMeters: Double = 0.0,
    val completedAtNight: Boolean = false,
) {
    internal fun record(trip: Trip): GuestAchievementProgress {
        if (trip.status != TripStatus.Completed || trip.id in receipts) return this
        val hour = Instant.fromEpochMilliseconds(requireNotNull(trip.completedAt))
            .toLocalDateTime(TimeZone.of("America/Toronto")).hour
        return copy(
            receipts = receipts + trip.id,
            walkingMeters = walkingMeters + trip.legs.filter {
                it.transportId.value == "walk" || it.transportId.value == "walking"
            }.sumOf { it.distanceMeters },
            totalMeters = totalMeters + trip.legs.sumOf { it.distanceMeters },
            completedAtNight = completedAtNight || hour < 6 || hour >= 22,
        )
    }

    internal fun earnedBadges(): Set<String> = buildSet {
        if (receipts.isNotEmpty()) add("first_trip")
        if (receipts.size >= 10) add("ten_trips")
        if (walkingMeters >= 1_000) add("first_km")
        if (totalMeters >= 100_000) add("hundred_km")
        if (completedAtNight) add("night")
    }
}
