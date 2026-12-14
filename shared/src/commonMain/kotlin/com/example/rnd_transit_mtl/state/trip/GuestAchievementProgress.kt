/*
 * Main author(s): Artiom (98%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.state.trip

import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** Completion receipts and cumulative distances survive removing the underlying guest trips. */
@Serializable
@ConsistentCopyVisibility
data class GuestAchievementProgress private constructor(
    @SerialName("receipts") private val legacyReceipts: Set<TripId> = emptySet(),
    @SerialName("walkingMeters") private val legacyWalkingMeters: Double = 0.0,
    @SerialName("totalMeters") private val legacyTotalMeters: Double = 0.0,
    @SerialName("completedAtNight") private val legacyCompletedAtNight: Boolean = false,
    private val completions: Map<TripId, Completion> = emptyMap(),
) {
    constructor() : this(legacyReceipts = emptySet())

    @Serializable
    private data class Completion(val walkingMeters: Double, val totalMeters: Double, val atNight: Boolean)

    val receipts: Set<TripId> get() = legacyReceipts + completions.keys
    val walkingMeters: Double get() = legacyWalkingMeters + completions.values.sumOf { it.walkingMeters }
    val totalMeters: Double get() = legacyTotalMeters + completions.values.sumOf { it.totalMeters }
    val completedAtNight: Boolean get() = legacyCompletedAtNight || completions.values.any { it.atNight }

    internal fun record(trip: Trip): GuestAchievementProgress {
        if (trip.status != TripStatus.Completed || trip.id in legacyReceipts || trip.id in completions) return this
        return copy(completions = completions + (trip.id to completion(trip)))
    }

    internal fun withoutClaimedTrips(
        claimed: List<Trip>,
        claimedIds: Set<TripId>,
        remaining: List<Trip>,
    ): GuestAchievementProgress {
        val legacyUnclaimed = legacyReceipts - claimedIds
        val legacyClaimed = claimed.filter { it.id in legacyReceipts && it.status == TripStatus.Completed }
            .map(::completion)
        val remainingCompletions = remaining.filter { it.id in legacyUnclaimed && it.status == TripStatus.Completed }
            .associateBy { it.id }
        return copy(
            legacyReceipts = legacyUnclaimed,
            legacyWalkingMeters = if (legacyUnclaimed.isEmpty()) 0.0
                else (legacyWalkingMeters - legacyClaimed.sumOf { it.walkingMeters }).coerceAtLeast(0.0),
            legacyTotalMeters = if (legacyUnclaimed.isEmpty()) 0.0
                else (legacyTotalMeters - legacyClaimed.sumOf { it.totalMeters }).coerceAtLeast(0.0),
            // Old snapshots stored one night flag. Preserve it if a deleted receipt could have earned it.
            legacyCompletedAtNight = legacyCompletedAtNight && legacyUnclaimed.any { id ->
                remainingCompletions[id]?.let { completion(it).atNight } ?: true
            },
            completions = completions - claimedIds,
        )
    }

    private fun completion(trip: Trip): Completion {
        val hour = Instant.fromEpochMilliseconds(requireNotNull(trip.completedAt))
            .toLocalDateTime(TimeZone.of("America/Toronto")).hour
        return Completion(
            walkingMeters = trip.legs.filter {
                it.transportId.value == "walk" || it.transportId.value == "walking"
            }.sumOf { it.distanceMeters },
            totalMeters = trip.legs.sumOf { it.distanceMeters },
            atNight = hour < 6 || hour >= 22,
        )
    }

    internal fun earnedBadges(): Set<String> = buildSet {
        val tripCount = legacyReceipts.size + completions.size
        if (tripCount > 0) add("first_trip")
        if (tripCount >= 10) add("ten_trips")
        if (walkingMeters >= 1_000) add("first_km")
        if (totalMeters >= 100_000) add("hundred_km")
        if (completedAtNight) add("night")
    }
}
