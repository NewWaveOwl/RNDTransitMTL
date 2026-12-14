/*
 * Main author(s): Artiom (57%), Jimmy (36%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.data.trips.CloudTrips
import com.example.rnd_transit_mtl.data.trips.TripHistoryCursor
import com.example.rnd_transit_mtl.data.trips.TripHistoryPage
import com.example.rnd_transit_mtl.data.trips.TripRepository
import com.example.rnd_transit_mtl.data.trips.tryCloudAction
import com.example.rnd_transit_mtl.model.review.TripReview
import com.example.rnd_transit_mtl.model.ids.TripId
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import com.example.rnd_transit_mtl.model.ids.ZoneId
import com.example.rnd_transit_mtl.model.ids.RouteId
import com.example.rnd_transit_mtl.model.ids.TransportId
import androidx.navigation3.runtime.NavKey
import androidx.compose.runtime.snapshots.Snapshot
import com.example.rnd_transit_mtl.data.generation.MockTripGenerator
import com.example.rnd_transit_mtl.data.generation.TripGenerationInput
import com.example.rnd_transit_mtl.data.generation.TripGenerationResult
import com.example.rnd_transit_mtl.model.transport.TransportRoute
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.review.TripReviewMode
import com.example.rnd_transit_mtl.state.trip.TRIP_SIMULATION_DURATION_MILLIS
import com.example.rnd_transit_mtl.state.trip.ActiveTripSessionStorage
import com.example.rnd_transit_mtl.state.trip.SessionTripsStores
import com.example.rnd_transit_mtl.state.trip.TripActionResult
import com.example.rnd_transit_mtl.state.trip.TripsStore
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import com.example.rnd_transit_mtl.navigation.AboutScreenKey
import com.example.rnd_transit_mtl.navigation.CurrentTripScreenKey
import com.example.rnd_transit_mtl.navigation.HistoryScreenKey
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.ProfileScreenKey
import com.example.rnd_transit_mtl.navigation.SettingsScreenKey
import com.example.rnd_transit_mtl.navigation.TripReviewScreenKey
import com.example.rnd_transit_mtl.navigation.ReviewOrigin
import com.example.rnd_transit_mtl.navigation.backStackConfig
import com.example.rnd_transit_mtl.model.trip.TripStatus
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher

class TripFlowIntegrationTest {
    private val types = listOf(
        TransportType(TransportId("walk"), "Walk", false),
        TransportType(TransportId("bus"), "Bus", true)
    )
    private val routes = listOf(TransportRoute(RouteId("bus:401"), TransportId("bus"), "401"))
    private val navigationJson = Json {
        serializersModule = backStackConfig.serializersModule
    }
    private val stackSerializer = ListSerializer(PolymorphicSerializer(NavKey::class))

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun activeTripSurvivesSessionRecreationAndCancellationClearsTheSnapshot() = runTest {
        val snapshots = mutableMapOf<String, String>()
        var handoffWritesAllowed = false
        val storage = object : ActiveTripSessionStorage {
            override fun read(identity: String) = snapshots[identity]
            override fun write(identity: String, snapshot: String?) {
                if (snapshot == null) snapshots.remove(identity) else snapshots[identity] = snapshot
            }
            override fun persistHandoff(identity: String, snapshot: String): Boolean {
                if (!handoffWritesAllowed) return false
                write(identity, snapshot)
                return true
            }
        }
        val identity = "account:traveller"
        val session = SessionTripsStores()
        val store = session.forIdentity(identity, storage)
        val trip = generatedTrip()
        assertEquals(TripActionResult.Applied, store.start(trip))
        assertEquals(TripActionResult.Applied, store.updateElapsed(trip.id, 2_000))
        val active = assertNotNull(store.state.value.activeTrip)
        assertFalse(session.persistHandoffTrip(identity, active, storage))
        assertEquals(active, store.state.value.activeTrip)
        assertNull(SessionTripsStores().forIdentity(identity, storage).activeTrip)
        handoffWritesAllowed = true
        assertTrue(session.persistHandoffTrip(identity, active, storage))
        assertEquals(trip.id, SessionTripsStores().forIdentity(identity, storage).activeTrip?.id)
        val writer = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            session.saveActiveTrip(identity, store, storage)
        }
        assertEquals(store.state.value.activeTrip, SessionTripsStores().forIdentity(identity, storage).state.value.activeTrip)
        assertNull(SessionTripsStores().forIdentity("guest", storage).activeTrip)

        assertEquals(TripActionResult.Applied, store.cancel(trip.id))
        Snapshot.sendApplyNotifications()
        testScheduler.runCurrent()
        assertNull(SessionTripsStores().forIdentity(identity, storage).activeTrip)
        writer.cancel()
    }

    @Test
    fun finalTripRetryAfterLostResponseReusesTheRecordAcrossStoreReset() = runTest {
        val trip = generatedTrip()
        var queued = emptyList<Trip>()
        val store = TripsStore(nowEpochMillis = { 12_000L }).apply {
            onPendingFinalTripsChanged = { queued = it }
        }
        assertEquals(TripActionResult.Applied, store.start(trip))
        assertEquals(TripActionResult.Applied, store.updateElapsed(trip.id, TRIP_SIMULATION_DURATION_MILLIS))
        val finalTrip = queued.single()
        assertEquals(TripStatus.Completed, finalTrip.status)

        val rows = mutableMapOf<TripId, Trip>()
        val attempts = mutableListOf<TripId>()
        val repository = object : TripRepository {
            override suspend fun saveFinalTrip(trip: Trip): Trip {
                attempts += trip.id
                val stored = rows.getOrPut(trip.id) { trip }
                if (attempts.size == 1) error("Response lost after insert")
                return stored
            }

            override suspend fun listHistoryPage(after: TripHistoryCursor?) = TripHistoryPage(rows.values.toList())
            override suspend fun getTrip(id: TripId) = rows[id]
            override suspend fun updateTrip(id: TripId, title: String, description: String) = error("Unexpected update")
            override suspend fun deleteTrip(id: TripId) = error("Unexpected delete")
            override suspend fun saveReview(tripId: TripId, review: TripReview) = error("Unexpected review")
            override suspend fun deleteReview(tripId: TripId) = error("Unexpected delete")
        }

        assertFalse(tryCloudAction { CloudTrips(repository, store).flushFinalTrips() })
        assertEquals(listOf(finalTrip), queued)

        val restored = TripsStore().apply {
            restorePendingFinalTrips(queued)
            onPendingFinalTripsChanged = { queued = it }
        }
        val cloud = CloudTrips(repository, restored)
        assertTrue(tryCloudAction { cloud.flushFinalTrips() })
        assertEquals(listOf(trip.id, trip.id), attempts)
        assertEquals(listOf(finalTrip), cloud.history())
        assertEquals(finalTrip, cloud.details(trip.id))
        assertTrue(queued.isEmpty())

        val anotherTrip = trip.copy(id = TripId("cancelled-test-trip"))
        assertEquals(TripActionResult.Applied, restored.start(anotherTrip))
        assertEquals(TripActionResult.Applied, restored.cancel(anotherTrip.id, keepInHistory = true))
        cloud.flushFinalTrips()
        assertEquals(TripStatus.Cancelled, cloud.details(anotherTrip.id)?.status)
        assertTrue(queued.isEmpty())
    }

    @Test
    fun registeredDestinationsRestoreTripParametersAndBothReviewModes() = runTest {
        val trip = generatedTrip()
        val stack: List<NavKey> = listOf(
            MainScreenKey, ProfileScreenKey, AboutScreenKey,
            SettingsScreenKey, HistoryScreenKey, CurrentTripScreenKey(trip),
            TripReviewScreenKey(trip.id, TripReviewMode.INITIAL),
            TripReviewScreenKey(trip.id, TripReviewMode.EDIT)
        )

        val restored = navigationJson.decodeFromString(
            stackSerializer,
            navigationJson.encodeToString(stackSerializer, stack)
        )

        assertEquals(stack, restored)
        assertEquals(trip, assertIs<CurrentTripScreenKey>(restored[5]).trip)
    }

    @Test
    fun navigationSavedBeforeTheFolderMigrationRestoresWithTheSameDiscriminators() {
        val legacy = """[
            {"type":"com.example.rnd_transit_mtl.MainScreenKey"},
            {"type":"com.example.rnd_transit_mtl.HistoryScreenKey"},
            {"type":"com.example.rnd_transit_mtl.TripReviewScreenKey","tripId":"legacy-trip","mode":"EDIT",
             "origin":{"type":"com.example.rnd_transit_mtl.ReviewOrigin.Details","tripId":"legacy-trip"}}
        ]"""
        val restored = navigationJson.decodeFromString(stackSerializer, legacy)
        assertEquals(listOf(
            MainScreenKey, HistoryScreenKey,
            TripReviewScreenKey(TripId("legacy-trip"), TripReviewMode.EDIT, ReviewOrigin.Details(TripId("legacy-trip")))
        ), restored)
        val encoded = navigationJson.encodeToString(stackSerializer, restored)
        kotlin.test.assertTrue(encoded.contains("com.example.rnd_transit_mtl.MainScreenKey"))
        kotlin.test.assertTrue(encoded.contains("com.example.rnd_transit_mtl.ReviewOrigin.Details"))
    }

    @Test
    fun restoredActiveTripRetainsPlannerSnapshotAndElapsedProgress() = runTest {
        val trip = generatedTrip()
        val store = TripsStore(nowEpochMillis = { 12_000L })
        assertEquals(TripActionResult.Applied, store.start(trip))
        assertEquals(TripActionResult.Applied, store.updateElapsed(trip.id, 4_000L))

        val restored = assertNotNull(TripsStore.fromSavedStateJson(
            store.toSavedStateJson(), nowEpochMillis = { 12_000L }
        ))

        assertEquals(trip.copy(status = TripStatus.Active), restored.activeTrip)
        assertEquals(4_000L, restored.elapsedMillis)
        assertEquals(TripActionResult.ActiveTripExists(trip.id), restored.start(trip))
        assertEquals(TripActionResult.Applied, restored.updateElapsed(
            trip.id, TRIP_SIMULATION_DURATION_MILLIS
        ))
        assertNull(restored.activeTrip)
        assertEquals(trip.id, restored.pendingReviewTripId)
        assertEquals(trip.origin, restored.completedTrips.single().origin)
        assertEquals(trip.destination, restored.completedTrips.single().destination)
        assertEquals(trip.selectedRoutes, restored.completedTrips.single().selectedRoutes)
        assertEquals(trip.selectedZoneIds, restored.completedTrips.single().selectedZoneIds)
        assertEquals(trip.selectedZonesByTransport, restored.completedTrips.single().selectedZonesByTransport)
        assertEquals(TripActionResult.AlreadyCompleted, restored.updateElapsed(
            trip.id, TRIP_SIMULATION_DURATION_MILLIS
        ))
        assertEquals(1, restored.completedTrips.size)
    }

    @Test
    fun invalidPlannerInputDoesNotAllocateTripIds() = runTest {
        var idsAllocated = 0
        val generator = MockTripGenerator(
            random = Random(7),
            idFactory = { idsAllocated++; "trip-$idsAllocated" },
            nowEpochMillis = { 1_000L }
        )
        val invalidInputs = listOf(
            input().copy(title = " "),
            input().copy(description = " "),
            input().copy(imageUrl = "http://example.com/trip.png"),
            input().copy(imageUrl = "https:///trip.png"),
            input().copy(selectedTransportIds = emptyList(), selectedRouteIds = emptyList()),
            input().copy(plannedMinutes = 4)
        )

        invalidInputs.forEach { invalid ->
            assertIs<TripGenerationResult.InvalidInput>(
                generator.generate(invalid, types, routes, emptySet())
            )
        }
        assertEquals(0, idsAllocated)
    }

    @Test
    fun retainedNavigationParameterCannotRecreateRemovedCompletedTrip() = runTest {
        val trip = generatedTrip()
        val key = CurrentTripScreenKey(trip)
        val store = TripsStore(nowEpochMillis = { 12_000L })
        assertEquals(TripActionResult.Applied, store.start(trip))
        assertEquals(TripActionResult.Applied, store.updateElapsed(
            trip.id, TRIP_SIMULATION_DURATION_MILLIS
        ))
        assertEquals(TripActionResult.Applied, store.removeCompleted(trip.id))

        val restored = assertNotNull(TripsStore.fromSavedStateJson(store.toSavedStateJson()))
        assertEquals(trip, key.trip)
        assertNull(restored.findTrip(key.trip.id))
        assertNull(restored.pendingReviewTripId)
        assertEquals(emptyList(), restored.completedTrips)
    }

    private suspend fun generatedTrip(): Trip = assertIs<TripGenerationResult.Success>(
        MockTripGenerator(
            random = Random(7),
            idFactory = { "generated-trip" },
            nowEpochMillis = { 1_000L }
        ).generate(input(), types, routes, emptySet())
    ).trip

    private fun input() = TripGenerationInput(
        title = "Discovery trip",
        description = "Walk and ride the bus.",
        imageUrl = "https://example.com/trip.png",
        plannedMinutes = 30,
        selectedTransportIds = listOf(TransportId("walk"), TransportId("bus")),
        selectedRouteIds = listOf(RouteId("bus:401")),
        attractionIntensity = 65f,
        selectedZoneIds = listOf(ZoneId("A")),
        selectedZonesByTransport = mapOf(TransportId("bus") to listOf(ZoneId("A")))
    )
}
