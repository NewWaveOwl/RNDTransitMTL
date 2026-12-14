/*
 * Main author(s): Jimmy (48%), Artiom (45%)
 * AI-generated: [to confirm]
 */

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
    private val historyCache: TripHistoryCache? = null,
    private val achievementCache: ProfileAchievementCache? = null,
    private val onAchievementProgressChanged: () -> Unit = {},
) {
    private val mutex = Mutex()
    var historySnapshot by mutableStateOf(historyCache?.read())
        private set
    private var cachedRevision = -1
    private var cachedTitles = emptyList<String>()
    private var titlesRevision = -1
    var revision by mutableStateOf(0)
        private set

    suspend fun history(): List<Trip> = mutex.withLock {
        if (cachedRevision != revision) {
            val first = repository.listHistoryPage()
            val restored = historySnapshot
            // On startup, keep the restored continuation if the first page still
            // covers the same prefix. A changed prefix starts a new page sequence.
            val page = if (cachedRevision == -1 && revision == 0 && first.next != null &&
                restored != null && restored.trips.size > first.trips.size &&
                restored.trips.take(first.trips.size).map { it.id } == first.trips.map { it.id }
            ) {
                restored.copy(trips = first.trips + restored.trips.drop(first.trips.size))
            } else {
                first
            }
            cacheHistory(page)
            cachedRevision = revision
        }
        historySnapshot?.trips.orEmpty()
    }

    /** Every saved History trip, following each page, for exports that must not stop at the first page. */
    suspend fun allHistory(): List<Trip> = mutex.withLock {
        buildList {
            var after: TripHistoryCursor? = null
            do {
                val page = repository.listHistoryPage(after)
                addAll(page.trips)
                after = page.next
            } while (after != null)
        }.distinctBy { it.id }
    }

    suspend fun loadMoreHistory(expected: TripHistoryPage) = mutex.withLock {
        val after = expected.next ?: return@withLock
        if (historySnapshot !== expected) return@withLock
        val page = repository.listHistoryPage(after)
        cacheHistory(page.copy(trips = (expected.trips + page.trips).distinctBy { it.id }))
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
        val page = repository.listHistoryPage()
        revision++
        cacheHistory(page)
        cachedRevision = revision
    }

    private fun cacheHistory(page: TripHistoryPage) {
        historySnapshot = page
        historyCache?.write(page)
    }

    suspend fun details(id: TripId): Trip? = mutex.withLock {
        if (id in store.state.value.pendingFinalTripIds) {
            store.findInHistory(id)
        } else {
            repository.getTrip(id).also { if (it != null) store.acceptStoredTrip(it) }
        }
    }

    suspend fun importGuestTrips(transfer: GuestTripTransfer) = mutex.withLock {
        val containsCompletion = transfer.trips.any { it.status == TripStatus.Completed }
        if (achievementCache != null && containsCompletion) {
            achievementCache.recordProgress { repository.importGuestTrips(transfer) }
        } else {
            repository.importGuestTrips(transfer)
        }
        if (containsCompletion) onAchievementProgressChanged()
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
        historySnapshot?.let { page ->
            cacheHistory(page.copy(trips = page.trips.filterNot { it.id == id }))
        }
        revision++
    }

    private suspend fun persistFinalTrip(trip: Trip) {
        val stored = if (achievementCache != null && trip.status == TripStatus.Completed) {
            val sourceId = trip.id.value.takeIf { store.completedInSession(trip.id) }
            achievementCache.recordProgress(sourceId) { repository.saveFinalTrip(trip) }
        } else {
            repository.saveFinalTrip(trip)
        }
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
