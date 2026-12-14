/*
 * Main author(s): Jimmy (92%)
 * AI-generated: ~50% (source: Jimmy ML4B AI usage summary; README ML3 contribution table)
 */

package com.example.rnd_transit_mtl.data.trips

import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.review.TripReview
import com.example.rnd_transit_mtl.model.trip.Trip
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

internal const val HISTORY_PAGE_SIZE = 20

@Serializable
internal data class TripHistoryCursor(val endedAt: String, val createdAt: String, val id: String)

@Serializable
internal data class TripHistoryPage(val trips: List<Trip>, val next: TripHistoryCursor? = null)

@Serializable
internal data class ProfileTripTotals(
    @SerialName("completed_trips") val completedTrips: Long,
    @SerialName("distance_km") val distanceKm: Double,
)

internal interface TripRepository {
    suspend fun importGuestTrips(transfer: GuestTripTransfer): Unit = error("Guest import is unavailable.")

    /** Saves a completed or cancelled trip and returns the stored record. */
    suspend fun saveFinalTrip(trip: Trip): Trip

    /** Returns one page of the signed-in owner's completed and cancelled trips. */
    suspend fun listHistoryPage(after: TripHistoryCursor? = null): TripHistoryPage

    /** Returns titles across all saved History for trip naming. */
    suspend fun listHistoryTitles(): List<String> = buildList {
        var after: TripHistoryCursor? = null
        do {
            val page = listHistoryPage(after)
            addAll(page.trips.map(Trip::title))
            after = page.next
        } while (after != null)
    }

    suspend fun profileTripTotals(): ProfileTripTotals = error("Profile trip totals are unavailable.")

    /** Returns null if this trip is absent from the owner's History. */
    suspend fun getTrip(id: TripId): Trip?
    /** Returns true if an owned History trip was updated. */
    suspend fun updateTrip(id: TripId, title: String, description: String): Boolean

    /** Removes an owned History trip. An already absent trip is a no-op. */
    suspend fun deleteTrip(id: TripId)
    suspend fun saveReview(tripId: TripId, review: TripReview): TripReview
    suspend fun deleteReview(tripId: TripId)
}
