/*
 * Main author(s): Jimmy (70%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl.data.trips

import com.example.rnd_transit_mtl.data.remote.dto.TripDto
import com.example.rnd_transit_mtl.data.remote.dto.toDto
import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.review.TripReview
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.state.trip.TripsStore
import com.russhwolf.settings.PropertiesSettings
import com.sun.net.httpserver.HttpServer
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.util.Properties
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Checks owner isolation, history pagination and idempotent trip writes. */
class SupabaseTripRepositoryTest : TripRepositoryFixture() {
    @Test
    fun historyCachePurgesInactiveOwnersAndPreventsLateWritesAfterSignOutOrDeletion() {
        val settings = PropertiesSettings(Properties())
        val storage = ChunkedTripSettings(settings)
        val page = TripHistoryPage(listOf(pending))
        var currentOwner: String? = owner.value
        val cache = TripHistoryCache(owner.value, storage) { currentOwner == owner.value }
        val previous = TripHistoryCache("previous-owner", storage)
        previous.write(page)
        cache.write(page)
        settings.putString("transit_trip_history_v1_orphan_1_0", "stale chunk")
        settings.putString("unrelated", "keep")

        TripHistoryCache.clearInactive(currentOwner, storage)
        assertEquals(page, cache.read())
        assertNull(previous.read())
        assertFalse("transit_trip_history_v1_orphan_1_0" in settings.keys)

        currentOwner = null
        TripHistoryCache.clearInactive(storage = storage)
        cache.write(page)
        assertFalse(settings.keys.any { it.startsWith("transit_trip_history_v1_") })

        currentOwner = owner.value
        cache.write(page)
        cache.clear()
        cache.write(page)
        assertFalse(settings.keys.any { it.startsWith("transit_trip_history_v1_") })
        assertEquals("keep", settings.getString("unrelated", ""))
    }

    @Test
    fun profileTotalsUsesOwnerScopedRpcAndDecodesTotalsBeyondOnePage() = runTest {
        var requestBody = ""
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/rest/v1/rpc/profile_trip_totals") { exchange ->
            requestBody = exchange.requestBody.bufferedReader().use { it.readText() }
            val body = """[{"completed_trips":50,"distance_km":125.5}]""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        val client = createSupabaseClient("http://127.0.0.1:${server.address.port}", "test-key") {
            install(Postgrest)
        }
        try {
            assertEquals(ProfileTripTotals(50, 125.5), SupabaseTripRepository(owner, client).profileTripTotals())
            val payload = Json.parseToJsonElement(requestBody).jsonObject
            assertEquals(owner.value, payload.getValue("p_owner").jsonPrimitive.content)
        } finally {
            client.close()
            server.stop(0)
        }
    }

    @Test
    fun historyPageMergesStatusesAndUsesOwnerScopedCursor() = runTest {
        val completed = List(HISTORY_PAGE_SIZE) { index ->
            pending.copy(id = TripId("completed-${index.toString().padStart(2, '0')}"))
        }
        val hidden = completed[HISTORY_PAGE_SIZE - 2]
        val cancelled = pending.copy(
            id = TripId("cancelled"), status = TripStatus.Cancelled,
            completedAt = null, cancelledAt = 2000L,
        )
        val queries = ConcurrentLinkedQueue<Map<String, String>>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/rest/v1/trips") { exchange ->
            val query = exchange.requestURI.rawQuery.split("&").associate {
                URLDecoder.decode(it.substringBefore("="), Charsets.UTF_8) to
                    URLDecoder.decode(it.substringAfter("="), Charsets.UTF_8)
            }
            queries.add(query)
            val rows = when {
                "or" in query && query["status"] == "eq.completed" -> completed.takeLast(1)
                "or" in query -> emptyList()
                query["status"] == "eq.completed" -> completed
                else -> listOf(cancelled)
            }
            val body = Json.encodeToString(rows.map { trip ->
                val row = Json.encodeToJsonElement(trip.toDto()).jsonObject
                if (trip == hidden) {
                    JsonObject(row + ("group_trip_id" to JsonPrimitive("00000000-0000-4000-8000-000000000001")))
                } else {
                    row
                }
            }).toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        val client = createSupabaseClient("http://127.0.0.1:${server.address.port}", "test-key") {
            install(Postgrest)
        }
        try {
            val repository = SupabaseTripRepository(owner, client)
            val first = repository.listHistoryPage()
            assertEquals(listOf(cancelled) + completed.dropLast(2), first.trips)
            val cursor = assertNotNull(first.next)
            assertEquals(hidden.id.value, cursor.id)
            assertEquals(TripHistoryPage(completed.takeLast(1)), repository.listHistoryPage(cursor))

            assertEquals(4, queries.size)
            for (query in queries) {
                assertEquals("eq.${owner.value}", query["owner_id"])
                assertEquals((HISTORY_PAGE_SIZE + 1).toString(), query["limit"])
                val end = if (query["status"] == "eq.completed") "completed_at" else "cancelled_at"
                val order = checkNotNull(query["order"])
                assertEquals(listOf("$end.desc", "created_at.desc", "id.asc"),
                    order.split(",").map { it.substringBefore(".nulls") })
                query["or"]?.replace("\"", "")?.let { filter ->
                    assertTrue("$end.lt.${cursor.endedAt}" in filter)
                    assertTrue("created_at.lt.${cursor.createdAt}" in filter)
                    assertTrue("id.gt.${cursor.id}" in filter)
                    assertEquals(2, Regex("and\\(").findAll(filter).count())
                }
            }
        } finally {
            client.close()
            server.stop(0)
        }
    }

    @Test
    fun historyCacheRestoresContinuationAndRetriesAppendForTheSameAccount() = runTest {
        val storage = ChunkedTripSettings(PropertiesSettings(Properties()))
        val cache = TripHistoryCache(owner.value, storage)
        val cursor = TripHistoryCursor("1970-01-01T00:00:02Z", "1970-01-01T00:00:01Z", pending.id.value)
        val first = TripHistoryPage(listOf(pending), cursor)
        val older = pending.copy(id = TripId("older"), completedAt = 1500L)
        var failAppend = true
        val requests = mutableListOf<TripHistoryCursor?>()
        val repository = object : TripRepository {
            override suspend fun listHistoryPage(after: TripHistoryCursor?): TripHistoryPage {
                requests.add(after)
                if (after == null) return first
                check(!failAppend) { "Offline" }
                return TripHistoryPage(listOf(older))
            }
            override suspend fun saveFinalTrip(trip: Trip): Trip = error("Unused")
            override suspend fun getTrip(id: TripId): Trip? = error("Unused")
            override suspend fun updateTrip(id: TripId, title: String, description: String): Boolean = error("Unused")
            override suspend fun deleteTrip(id: TripId): Unit = error("Unused")
            override suspend fun saveReview(tripId: TripId, review: TripReview): TripReview = error("Unused")
            override suspend fun deleteReview(tripId: TripId): Unit = error("Unused")
        }
        val cloud = CloudTrips(repository, TripsStore(), cache)
        assertEquals(first.trips, cloud.history())
        assertEquals(first.trips, cloud.history())
        assertEquals(listOf<TripHistoryCursor?>(null), requests)

        val reopened = CloudTrips(repository, TripsStore(), TripHistoryCache(owner.value, storage))
        val restored = assertNotNull(reopened.historySnapshot)
        assertEquals(first, restored)
        assertNull(TripHistoryCache("another-owner", storage).read())
        assertFailsWith<IllegalStateException> { reopened.loadMoreHistory(restored) }
        assertEquals(first, reopened.historySnapshot)
        failAppend = false
        reopened.loadMoreHistory(restored)
        reopened.loadMoreHistory(restored)
        assertEquals(listOf(null, cursor, cursor), requests)
        assertEquals(TripHistoryPage(listOf(pending, older)), cache.read())
    }

    @Test
    fun namingReadsOnlyThisOwnersSavedTitlesAndReusesTheSessionCache() = runTest {
        val requests = mutableListOf<String>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/rest/v1/trips") { exchange ->
            requests += URLDecoder.decode(exchange.requestURI.rawQuery, Charsets.UTF_8)
            val body = """[{"title":"Darwin Beagle"},{"title":"Cook Endeavour 1"}]""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
            exchange.close()
        }
        server.start()
        val client = createSupabaseClient("http://127.0.0.1:${server.address.port}", "test-key") {
            install(Postgrest)
        }
        try {
            val repository = SupabaseTripRepository(owner, client)
            val cloud = CloudTrips(repository, TripsStore())
            assertEquals(listOf("Darwin Beagle", "Cook Endeavour 1"), repository.listHistoryTitles())
            val first = withContext(Dispatchers.Default) { cloud.titlesForNaming() }
            assertEquals(first, cloud.titlesForNaming())
            assertEquals(listOf("Darwin Beagle", "Cook Endeavour 1"), first)
            assertEquals(2, requests.size)
            requests.forEach {
                assertTrue("select=title" in it)
                assertTrue("owner_id=eq.owner" in it)
                assertTrue("status=in.(completed,cancelled)" in it)
            }
        } finally {
            client.close()
            server.stop(0)
        }
    }

    @Test
    fun retryAcknowledgesExistingTripAfterRemoteEdits() = runTest {
        val edited = pending.copy(
            title = "Remote title", description = "Remote description",
            review = TripReview(5),
        )
        withStoredTrip(edited) { repository ->
            assertEquals(edited, repository.saveFinalTrip(pending))
        }
    }

    @Test
    fun retryRejectsDifferentImmutableIdentity() = runTest {
        for (different in listOf(
            pending.copy(id = TripId("different-trip")),
            pending.copy(ownerId = UserId("different-owner")),
            pending.copy(createdAt = 999L),
        )) {
            withStoredTrip(different) { repository ->
                assertFailsWith<IllegalStateException> { repository.saveFinalTrip(pending) }
            }
        }
    }

    // Model an insert that already succeeded: duplicate POSTs do nothing and GET
    // returns the current remote row, which may have changed since the first insert.
    private suspend fun withStoredTrip(stored: Trip, block: suspend (SupabaseTripRepository) -> Unit) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/rest/v1/trips") { exchange ->
            exchange.requestBody.use { it.readBytes() }
            if (exchange.requestMethod == "POST") {
                exchange.sendResponseHeaders(201, -1)
            } else {
                val body = Json.encodeToString(listOf(stored.toDto())).toByteArray()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            }
            exchange.close()
        }
        server.start()
        val client = createSupabaseClient("http://127.0.0.1:${server.address.port}", "test-key") {
            install(Postgrest)
        }
        try {
            block(SupabaseTripRepository(owner, client))
        } finally {
            client.close()
            server.stop(0)
        }
    }

    @Test
    fun groupSaveSendsNoRouteAndReadsTheSharedRouteBack() = runTest {
        val groupTrip = pending.copy(groupTripId = sharedRoute)
        val posted = mutableListOf<JsonObject>()
        withServer(rows = { listOf(rowJson(groupTrip)) }, onPost = { posted += it }) { repository ->
            assertEquals(groupTrip, repository.saveFinalTrip(groupTrip))
        }

        val payload = posted.single()
        assertEquals(JsonPrimitive("shared-route"), payload["group_trip_id"])
        assertEquals(emptySet(), payload.keys intersect SupabaseTripRepository.SHARED_ROUTE_FIELDS)
        assertTrue(payload.keys.containsAll(listOf("id", "owner_id", "status", "title", "description", "completed_at")))
    }

    @Test
    fun soloSaveStillSendsItsRouteAndNoGroupLink() = runTest {
        val posted = mutableListOf<JsonObject>()
        withServer(rows = { listOf(rowJson(pending)) }, onPost = { posted += it }) { repository ->
            repository.saveFinalTrip(pending)
        }

        val payload = posted.single()
        assertTrue(payload.keys.containsAll(listOf("origin", "destination", "legs", "transports")))
        assertFalse("group_trip_id" in payload.keys)
        assertFalse("journey" in payload.keys)
    }

    @Test
    fun historySkipsGroupRowsWhoseSharedRouteIsNotReadable() = runTest {
        val unreadable = rowJson(pending.copy(id = TripId("hidden-group-trip"), groupTripId = sharedRoute))
            .let { JsonObject(it + ("group_trip" to JsonNull)) }
        withServer(rows = { listOf(rowJson(pending), unreadable) }) { repository ->
            assertEquals(TripHistoryPage(listOf(pending)), repository.listHistoryPage())
        }
    }

    @Test
    fun retryRejectsADifferentGroupTripLink() = runTest {
        val mine = pending.copy(groupTripId = sharedRoute)
        withServer(rows = { listOf(rowJson(mine.copy(groupTripId = GroupTripId("other-route")))) }) { repository ->
            assertFailsWith<IllegalStateException> { repository.saveFinalTrip(mine) }
        }
    }

    /**
     * The row PostgREST returns: a group trip's route arrives in the embedded group_trip
     * object, not on the member's own row.
     */
    private fun rowJson(trip: Trip): JsonObject {
        val fields = Json.encodeToJsonElement(TripDto.serializer(), trip.toDto()).jsonObject
        if (trip.groupTripId == null) return fields
        val shared = SupabaseTripRepository.SHARED_ROUTE_FIELDS
        return JsonObject(fields.filterKeys { it !in shared } +
            ("group_trip" to JsonObject(fields.filterKeys { it in shared })))
    }

    private suspend fun withServer(
        rows: () -> List<JsonObject>,
        onPost: (JsonObject) -> Unit = {},
        block: suspend (SupabaseTripRepository) -> Unit,
    ) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/rest/v1/trips") { exchange ->
            val request = exchange.requestBody.use { it.readBytes() }.decodeToString()
            if (exchange.requestMethod == "POST") {
                val body = Json.parseToJsonElement(request)
                onPost(if (body is JsonArray) body.single().jsonObject else body.jsonObject)
                exchange.sendResponseHeaders(201, -1)
            } else {
                val status = exchange.requestURI.query.orEmpty().split("&")
                    .firstOrNull { it.startsWith("status=eq.") }?.removePrefix("status=eq.")
                val selected = rows().filter { status == null || it["status"]?.jsonPrimitive?.content == status }
                val body = JsonArray(selected).toString().toByteArray()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            }
            exchange.close()
        }
        server.start()
        val client = createSupabaseClient("http://127.0.0.1:${server.address.port}", "test-key") {
            install(Postgrest)
        }
        try {
            block(SupabaseTripRepository(owner, client))
        } finally {
            client.close()
            server.stop(0)
        }
    }

    // Model an insert that already succeeded: duplicate POSTs do nothing and GET
    // returns the current remote row, which may have changed since the first insert.
}
