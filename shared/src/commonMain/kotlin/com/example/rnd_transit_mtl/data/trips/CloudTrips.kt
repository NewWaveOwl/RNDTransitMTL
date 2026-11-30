package com.example.rnd_transit_mtl.data.trips

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.state.trip.TripsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

internal val LocalCloudTrips = staticCompositionLocalOf<CloudTrips?> { null }

/** Serializes cloud reads and writes within one signed-in session. */
internal class CloudTrips(
    val repository: TripRepository,
    private val store: TripsStore,
    private val onAchievementProgressChanged: () -> Unit = {},
) {
    private val mutex = Mutex()
    private var cachedHistory: List<Trip>? = null
    private var cachedRevision = -1
    private var cachedTitles = emptyList<String>()
    private var titlesRevision = -1
    var revision by mutableStateOf(0)
        private set

    suspend fun history(): List<Trip> = mutex.withLock {
        cachedHistory?.takeIf { cachedRevision == revision } ?: loadHistory()
    }

    /** Use account history for names without blocking offline trip planning. */
    suspend fun titlesForNaming(): List<String> {
        withTimeoutOrNull(1_500L) {
            mutex.withLock {
                if (titlesRevision != revision) {
                    tryCloudAction {
                        cachedTitles = repository.listHistoryTitles()
                        titlesRevision = revision
                    }
                }
            }
        }
        return cachedTitles
    }

    /** Shares the refreshed result with History, so its revision effect does not fetch it again. */
    suspend fun refreshAfterIdle() = mutex.withLock {
        for (trip in store.pendingFinalTrips()) persistFinalTrip(trip)
        val records = repository.listHistory()
        revision++
        cacheHistory(records)
    }

    private suspend fun loadHistory(): List<Trip> = repository.listHistory().also(::cacheHistory)

    private fun cacheHistory(records: List<Trip>) {
        cachedHistory = records
        cachedRevision = revision
        cachedTitles = records.map(Trip::title)
        titlesRevision = revision
    }

    suspend fun details(id: TripId): Trip? = mutex.withLock {
        if (id in store.state.value.pendingFinalTripIds) {
            store.findInHistory(id)
        } else {
            repository.getTrip(id).also { if (it != null) store.acceptStoredTrip(it) }
        }
    }

    suspend fun importGuestTrips(transfer: GuestTripTransfer) = mutex.withLock {
        repository.importGuestTrips(transfer)
        if (transfer.trips.any { it.status == TripStatus.Completed }) onAchievementProgressChanged()
        revision++
    }

    suspend fun flushFinalTrips() = mutex.withLock {
        for (trip in store.pendingFinalTrips()) {
            persistFinalTrip(trip)
        }
    }

    /** Save this review/edit's parent without waiting for unrelated pending trips. */
    suspend fun flushFinalTrip(id: TripId) = mutex.withLock {
        store.pendingFinalTrips().firstOrNull { it.id == id }?.let { persistFinalTrip(it) }
        Unit
    }

    /** Serialize deletion with sync so an in-flight save cannot restore a removed trip. */
    suspend fun removeTrip(id: TripId) = mutex.withLock {
        if (id !in store.state.value.pendingFinalTripIds) repository.deleteTrip(id)
        store.removeFromHistory(id)
        revision++
    }

    private suspend fun persistFinalTrip(trip: Trip) {
        val stored = repository.saveFinalTrip(trip)
        if (stored.status == TripStatus.Completed) onAchievementProgressChanged()
        store.acceptStoredTrip(stored, acknowledgeWrite = true)
        revision++
    }

    suspend fun mutate(action: suspend TripRepository.() -> Unit) = mutex.withLock {
        repository.action()
        revision++
    }
}

internal suspend fun tryCloudAction(action: suspend () -> Unit): Boolean =
    try {
        action()
        true
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        // Exception messages may include trip data or request details.
        val errorTypes = generateSequence<Throwable>(failure) { it.cause }
            .take(5)
            .joinToString(" -> ") { it::class.simpleName ?: "Exception" }
        println("RndTransitCloud action failed: $errorTypes")
        false
    }
