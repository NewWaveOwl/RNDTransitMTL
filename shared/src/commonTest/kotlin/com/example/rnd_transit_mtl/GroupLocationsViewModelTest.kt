/*
 * Main author(s): Caio (97%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.ViewModels.together.DELETE_RETRY_MILLIS
import com.example.rnd_transit_mtl.ViewModels.together.GroupLocationsUiState
import com.example.rnd_transit_mtl.ViewModels.together.GroupLocationsViewModel
import com.example.rnd_transit_mtl.ViewModels.together.needsBackgroundTracking
import com.example.rnd_transit_mtl.ViewModels.together.SharingStatus
import com.example.rnd_transit_mtl.data.group.GroupFailure
import com.example.rnd_transit_mtl.data.group.GroupRepository
import com.example.rnd_transit_mtl.data.group.GroupSync
import com.example.rnd_transit_mtl.data.group.LocationSync
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.group.Group
import com.example.rnd_transit_mtl.model.group.GroupJoinCode
import com.example.rnd_transit_mtl.model.group.GroupMember
import com.example.rnd_transit_mtl.model.group.GroupParticipant
import com.example.rnd_transit_mtl.model.group.MemberLocation
import com.example.rnd_transit_mtl.model.ids.GroupId
import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.model.trip.TripTransportSnapshot
import com.example.rnd_transit_mtl.state.trip.TRIP_SIMULATION_DURATION_MILLIS
import com.example.rnd_transit_mtl.state.trip.TripsStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class GroupLocationsViewModelTest {
    private val host = UserId("host")
    private val me = UserId("me")
    private val shared = GroupTripId("shared-route")
    private val group = Group(
        id = GroupId("group-1"), joinCode = GroupJoinCode.parse("K7MQ2X"), hostId = host,
        members = listOf(GroupMember(host, "Ana", 1L), GroupMember(me, "Ben", 2L)),
        currentTripId = shared,
    )
    private val soloTrip = Trip(
        id = TripId("trip-1"), status = TripStatus.Generated, title = "Old Port walk",
        description = "Test fixture", imageUrl = "", origin = testOrigin, destination = testDestination,
        legs = testLegs(TransportId("walk")), plannedMinutes = 30,
        selectedTransports = listOf(TripTransportSnapshot(TransportId("walk"), "Walk", false)),
        selectedRoutes = emptyList(), attractionIntensity = 50f, createdAt = 1_000L,
    )
    private val groupTrip = soloTrip.copy(groupTripId = shared)
    private val here = GeoPoint(45.5075, -73.554)

    private data class Share(val group: GroupId, val point: GeoPoint, val accuracy: Double?, val simulated: Boolean)

    private class FakeLocations : GroupRepository {
        val shares = mutableListOf<Share>()
        var stops = 0
        var stopFailuresLeft = 0
        var shareFailure: GroupFailure? = null
        var shareGate: CompletableDeferred<Unit>? = null
        val live = MutableSharedFlow<LocationSync>(replay = 4)
        val followed = mutableListOf<GroupId>()

        override suspend fun shareLocation(id: GroupId, point: GeoPoint, accuracyMeters: Double?, simulated: Boolean) {
            shareFailure?.let { throw it }
            shareGate?.await()
            shares += Share(id, point, accuracyMeters, simulated)
        }
        override suspend fun stopSharingLocation(id: GroupId) {
            stops++
            if (stopFailuresLeft > 0) {
                stopFailuresLeft--
                throw GroupFailure.Network()
            }
        }
        override fun observeLocations(id: GroupId): Flow<LocationSync> { followed += id; return live }

        override suspend fun currentGroup(): Group? = null
        override suspend fun createGroup(): Group = error("unused")
        override suspend fun joinGroup(code: GroupJoinCode): Group = error("unused")
        override suspend fun leaveGroup(id: GroupId) = Unit
        override suspend fun shareTrip(id: GroupId, trip: Trip): GroupTripId = error("unused")
        override suspend fun startGroupTrip(id: GroupTripId): Trip = error("unused")
        override suspend fun finishGroupTrip(id: GroupTripId) = Unit
        override suspend fun participants(ids: Set<GroupTripId>) = emptyMap<GroupTripId, List<GroupParticipant>>()
        override fun observeGroup(id: GroupId): Flow<GroupSync> = emptyFlow()
    }

    private fun withViewModel(
        store: TripsStore,
        test: suspend TestScope.(GroupLocationsViewModel, FakeLocations, (Long) -> Unit) -> Unit,
    ) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var clock = 100_000L
            val repository = FakeLocations()
            val viewModel = GroupLocationsViewModel(repository, store, now = { clock })
            test(viewModel, repository) { clock = it }
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun storeWith(trip: Trip?) = TripsStore(nowEpochMillis = { 2_000L }).apply { trip?.let(::start) }

    @Test
    fun nothingIsSharedOffTheGroupTrip() = withViewModel(storeWith(soloTrip)) { viewModel, repository, _ ->
        viewModel.onGroupChanged(group.copy(currentTripId = null))
        viewModel.onPosition(here, 5.0, simulated = false)
        viewModel.onGroupChanged(group)
        viewModel.onTripsChanged()
        viewModel.onPosition(here, 5.0, simulated = false)
        advanceUntilIdle()

        assertTrue(repository.shares.isEmpty(), "A solo trip or a group without a shared trip shared a position")
        assertTrue(repository.followed.isEmpty())
        assertEquals(SharingStatus.Off, viewModel.state.value.sharing)
    }

    @Test
    fun onTheGroupTripPositionsAreSharedThrottledAndFlagged() =
        withViewModel(storeWith(groupTrip)) { viewModel, repository, setClock ->
            viewModel.onGroupChanged(group)
            assertEquals(SharingStatus.Sharing, viewModel.state.value.sharing)
            viewModel.onPosition(here, 5.0, simulated = true)
            advanceUntilIdle()
            setClock(100_500L)
            viewModel.onPosition(here, 5.0, simulated = true)
            advanceUntilIdle()
            setClock(105_000L)
            viewModel.onPosition(here, 4.0, simulated = true)
            advanceUntilIdle()

            assertEquals(
                listOf(Share(group.id, here, 5.0, true), Share(group.id, here, 4.0, true)),
                repository.shares,
            )
            assertEquals(listOf(group.id), repository.followed)
        }

    @Test
    fun stopSharingDeletesAndStopsSendingUntilSharedAgain() =
        withViewModel(storeWith(groupTrip)) { viewModel, repository, setClock ->
            viewModel.onGroupChanged(group)
            viewModel.stopSharing()
            setClock(200_000L)
            viewModel.onPosition(here, 5.0, simulated = false)
            advanceUntilIdle()
            assertEquals(1, repository.stops)
            assertTrue(repository.shares.isEmpty())
            assertEquals(SharingStatus.Stopped, viewModel.state.value.sharing)

            viewModel.resumeSharing()
            viewModel.onPosition(here, 5.0, simulated = false)
            advanceUntilIdle()
            assertEquals(1, repository.shares.size)
            assertEquals(SharingStatus.Sharing, viewModel.state.value.sharing)
        }

    @Test
    fun aSendThatLandsAfterStopIsDeletedAgain() =
        withViewModel(storeWith(groupTrip)) { viewModel, repository, _ ->
            viewModel.onGroupChanged(group)
            val gate = CompletableDeferred<Unit>()
            repository.shareGate = gate
            viewModel.onPosition(here, 5.0, simulated = false)
            advanceUntilIdle()
            viewModel.stopSharing()
            advanceUntilIdle()
            assertEquals(1, repository.stops)

            // The send reaches the server only now, after the stop: it must be undone.
            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(1, repository.shares.size)
            assertEquals(2, repository.stops)
            assertEquals(SharingStatus.Stopped, viewModel.state.value.sharing)
        }

    @Test
    fun aStopThatFailsOfflineStaysPendingAndIsRetriedUntilAcknowledged() =
        withViewModel(storeWith(groupTrip)) { viewModel, repository, setClock ->
            viewModel.onGroupChanged(group)
            repository.stopFailuresLeft = 2
            viewModel.stopSharing()
            advanceUntilIdle()
            // Nothing is sent any more, but the screen doesn't claim the position is gone.
            assertEquals(SharingStatus.Stopping, viewModel.state.value.sharing)
            assertFalse(needsBackgroundTracking(viewModel.state.value, simulationEnabled = false))

            setClock(100_000L + DELETE_RETRY_MILLIS - 1)
            viewModel.onPosition(here, 5.0, simulated = false)
            advanceUntilIdle()
            assertEquals(1, repository.stops, "Retries wait between attempts")

            setClock(100_000L + DELETE_RETRY_MILLIS)
            viewModel.onPosition(here, 5.0, simulated = false)
            advanceUntilIdle()
            assertEquals(2, repository.stops)
            assertEquals(SharingStatus.Stopping, viewModel.state.value.sharing)

            // Back online: a location update triggers the next retry, which is acknowledged.
            setClock(100_000L + 2 * DELETE_RETRY_MILLIS)
            repository.live.emit(LocationSync.Live(emptyList()))
            advanceUntilIdle()
            assertEquals(3, repository.stops)
            assertEquals(SharingStatus.Stopped, viewModel.state.value.sharing)
            assertTrue(repository.shares.isEmpty(), "Nothing was sent after Stop")
        }

    @Test
    fun stopStaysPendingUntilALateSendSettlesAndItsCleanupIsAcknowledged() =
        withViewModel(storeWith(groupTrip)) { viewModel, repository, setClock ->
            viewModel.onGroupChanged(group)
            val gate = CompletableDeferred<Unit>()
            repository.shareGate = gate
            viewModel.onPosition(here, 5.0, simulated = false)
            advanceUntilIdle()
            // Stop while the send is on its way: the first delete succeeds, but the send may still land.
            viewModel.stopSharing()
            advanceUntilIdle()
            assertEquals(1, repository.stops)
            assertEquals(SharingStatus.Stopping, viewModel.state.value.sharing)

            // The send lands after the delete and restores the position; its cleanup delete fails.
            repository.stopFailuresLeft = 1
            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(2, repository.stops)
            assertEquals(SharingStatus.Stopping, viewModel.state.value.sharing, "The pin may still be visible")

            setClock(100_000L + DELETE_RETRY_MILLIS)
            viewModel.onPosition(here, 5.0, simulated = false)
            advanceUntilIdle()
            assertEquals(3, repository.stops)
            assertEquals(SharingStatus.Stopped, viewModel.state.value.sharing)
        }

    @Test
    fun othersPositionsAreFollowedAndAReconnectIsShown() =
        withViewModel(storeWith(groupTrip)) { viewModel, repository, _ ->
            viewModel.onGroupChanged(group)
            val ana = MemberLocation(host, here, 6.0, simulated = false, updatedAtMillis = 99_000L)
            repository.live.emit(LocationSync.Live(listOf(ana)))
            advanceUntilIdle()
            assertEquals(listOf(ana), viewModel.state.value.locations)

            repository.live.emit(LocationSync.Reconnecting)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.reconnecting)
            assertEquals(listOf(ana), viewModel.state.value.locations, "The last positions stay while reconnecting")
        }

    @Test
    fun finishingTheTripOrTheGroupEndingStopsEverything() {
        val store = storeWith(groupTrip)
        withViewModel(store) { viewModel, repository, setClock ->
            viewModel.onGroupChanged(group)
            store.updateElapsed(groupTrip.id, TRIP_SIMULATION_DURATION_MILLIS)
            viewModel.onTripsChanged()
            setClock(300_000L)
            viewModel.onPosition(here, 5.0, simulated = false)
            advanceUntilIdle()

            assertTrue(repository.shares.isEmpty())
            assertEquals(SharingStatus.Off, viewModel.state.value.sharing)
            assertTrue(viewModel.state.value.locations.isEmpty())
        }
        withViewModel(storeWith(groupTrip)) { viewModel, repository, _ ->
            viewModel.onGroupChanged(group)
            viewModel.onGroupChanged(null)
            viewModel.onPosition(here, 5.0, simulated = false)
            advanceUntilIdle()
            assertTrue(repository.shares.isEmpty())
            assertEquals(SharingStatus.Off, viewModel.state.value.sharing)
        }
    }

    @Test
    fun backgroundTrackingRunsOnlyWhileARealPositionIsShared() {
        fun needs(sharing: SharingStatus, simulated: Boolean = false) =
            needsBackgroundTracking(GroupLocationsUiState(sharing = sharing), simulated)

        assertTrue(needs(SharingStatus.Sharing))
        assertTrue(needs(SharingStatus.Unavailable), "Keep trying in the background after a failed send")
        assertFalse(needs(SharingStatus.Off))
        assertFalse(needs(SharingStatus.Stopped), "Stop sharing also stops background tracking")
        assertFalse(needs(SharingStatus.Sharing, simulated = true), "A simulated position needs no GPS")
    }

    @Test
    fun aFailedShareSaysSoAndTheNextReadingRetries() =
        withViewModel(storeWith(groupTrip)) { viewModel, repository, setClock ->
            viewModel.onGroupChanged(group)
            repository.shareFailure = GroupFailure.Network()
            viewModel.onPosition(here, 5.0, simulated = false)
            advanceUntilIdle()
            assertEquals(SharingStatus.Unavailable, viewModel.state.value.sharing)

            repository.shareFailure = null
            setClock(105_000L)
            viewModel.onPosition(here, 5.0, simulated = false)
            advanceUntilIdle()
            assertEquals(SharingStatus.Sharing, viewModel.state.value.sharing)
            assertEquals(1, repository.shares.size)
        }
}
