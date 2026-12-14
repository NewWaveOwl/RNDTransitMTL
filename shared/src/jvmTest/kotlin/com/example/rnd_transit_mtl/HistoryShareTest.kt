/*
 * Main author(s): Caio (96%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.use
import com.example.rnd_transit_mtl.View.history.previews.unreviewedHistoryPreviewTrip
import com.example.rnd_transit_mtl.data.trips.CloudTrips
import com.example.rnd_transit_mtl.data.trips.HISTORY_PAGE_SIZE
import com.example.rnd_transit_mtl.data.trips.TripHistoryCursor
import com.example.rnd_transit_mtl.data.trips.TripHistoryPage
import com.example.rnd_transit_mtl.data.trips.TripRepository
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.state.trip.TripsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class HistoryShareTest {
    /** 45 saved trips, served 20 at a time like Supabase. */
    private class PagedRepository(val trips: List<Trip>) : TripRepository {
        var pageReads = 0
        override suspend fun listHistoryPage(after: TripHistoryCursor?): TripHistoryPage {
            pageReads++
            val start = after?.id?.toInt() ?: 0
            val end = minOf(start + HISTORY_PAGE_SIZE, trips.size)
            val next = if (end < trips.size) TripHistoryCursor("", "", end.toString()) else null
            return TripHistoryPage(trips.subList(start, end), next)
        }
        override suspend fun saveFinalTrip(trip: Trip) = error("Unused")
        override suspend fun getTrip(id: TripId) = trips.firstOrNull { it.id == id }
        override suspend fun updateTrip(id: TripId, title: String, description: String) = error("Unused")
        override suspend fun deleteTrip(id: TripId) = error("Unused")
        override suspend fun saveReview(tripId: TripId, review: com.example.rnd_transit_mtl.model.review.TripReview) = error("Unused")
        override suspend fun deleteReview(tripId: TripId) = error("Unused")
    }

    private val savedTrips = List(45) { index ->
        unreviewedHistoryPreviewTrip.copy(
            id = TripId("cloud-$index"),
            title = "Trip $index",
            completedAt = 1_800_000_000_000L - index * 60_000L,
        )
    }

    @Test
    fun allHistoryFollowsEveryPage() = runBlocking {
        val repository = PagedRepository(savedTrips)
        val history = CloudTrips(repository, TripsStore()).allHistory()
        assertEquals(savedTrips.map { it.id }, history.map { it.id })
        assertEquals(3, repository.pageReads)
    }

    @Test
    fun sendingHistoryIncludesTripsPastTheFirstPage() = runBlocking(Dispatchers.Main) {
        val cloud = CloudTrips(PagedRepository(savedTrips), TripsStore())
        var reply: String? = null
        val scene = ImageComposeScene(400, 800) {
            HistoryShare(store = TripsStore(), cloud = cloud, respond = { reply = it })
        }
        try {
            var time = 0L
            suspend fun frames(count: Int) {
                for (frame in 0 until count) { yield(); time += 16_000_000L; scene.render(time).close() }
            }
            fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
            frames(5)
            val send = assertNotNull(scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.firstOrNull { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Send history" } == true
            }).boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, Offset(send.x, send.y))
            scene.sendPointerEvent(PointerEventType.Release, Offset(send.x, send.y))
            for (frame in 0 until 50) if (reply == null) frames(1)

            val records = assertNotNull(reply, "No history was sent").removePrefix("RNDHISTORY").split(';').drop(1)
            assertEquals(45, records.size)
            assertEquals(savedTrips.map { it.title }.toSet(), records.map { it.split('|')[2] }.toSet())
        } finally {
            scene.close()
        }
    }
}
