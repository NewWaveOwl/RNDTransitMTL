/*
 * Main author(s): Caio (97%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.ViewModels.together.GroupConnection
import com.example.rnd_transit_mtl.ViewModels.together.PlannerGroupGate
import com.example.rnd_transit_mtl.ViewModels.together.TogetherTripAction
import com.example.rnd_transit_mtl.ViewModels.together.TogetherUiState
import com.example.rnd_transit_mtl.ViewModels.together.TogetherViewModel
import com.example.rnd_transit_mtl.ViewModels.together.plannerGroupGate
import com.example.rnd_transit_mtl.ViewModels.together.togetherTripAction
import com.example.rnd_transit_mtl.data.group.GroupFailure
import com.example.rnd_transit_mtl.data.group.GroupRepository
import com.example.rnd_transit_mtl.data.group.GroupSync
import com.example.rnd_transit_mtl.data.group.LocationSync
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import kotlinx.coroutines.flow.emptyFlow
import com.example.rnd_transit_mtl.model.group.Group
import com.example.rnd_transit_mtl.model.group.GroupJoinCode
import com.example.rnd_transit_mtl.model.group.GroupMember
import com.example.rnd_transit_mtl.model.group.GroupParticipant
import com.example.rnd_transit_mtl.model.ids.GroupId
import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripJourney
import com.example.rnd_transit_mtl.model.trip.TripJourneyKind
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.model.trip.TripTransportSnapshot
import com.example.rnd_transit_mtl.state.trip.TRIP_SIMULATION_DURATION_MILLIS
import com.example.rnd_transit_mtl.state.trip.TripsStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TogetherViewModelTest {
    private val host = UserId("host")
    private val member = UserId("member")
    private val shared = GroupTripId("shared-route")
    private val code = GroupJoinCode.parse("K7MQ2X")
    private val group = Group(
        id = GroupId("group-1"), joinCode = code, hostId = host,
        members = listOf(GroupMember(host, "Ana", 1L)),
    )
    private val trip = Trip(
        id = TripId("trip-1"), status = TripStatus.Generated, title = "Old Port walk",
        description = "Test fixture", imageUrl = "", origin = testOrigin, destination = testDestination,
        legs = testLegs(TransportId("walk")), plannedMinutes = 30,
        selectedTransports = listOf(TripTransportSnapshot(TransportId("walk"), "Walk", false)),
        selectedRoutes = emptyList(), attractionIntensity = 50f, createdAt = 1_000L,
    )

    private class FakeGroupRepository(var existing: Group? = null) : GroupRepository {
        val live = MutableSharedFlow<GroupSync>(replay = 8)
        var created = 0
        var left = 0
        val finished = mutableListOf<GroupTripId>()
        var loadFailures = 0
        var createFailure: GroupFailure? = null
        var joinedWith: GroupJoinCode? = null
        var joinFailure: GroupFailure? = null
        var createGate: CompletableDeferred<Unit>? = null
        lateinit var groupToReturn: Group
        var memberTrip: Trip? = null

        override suspend fun currentGroup(): Group? {
            if (loadFailures > 0) {
                loadFailures--
                throw GroupFailure.Network()
            }
            return existing
        }
        override suspend fun createGroup(): Group {
            created++
            createFailure?.let { throw it }
            createGate?.await()
            return groupToReturn
        }
        override suspend fun joinGroup(code: GroupJoinCode): Group {
            joinFailure?.let { throw it }
            joinedWith = code
            return groupToReturn
        }
        override suspend fun leaveGroup(id: GroupId) { left++ }
        var shareGate: CompletableDeferred<Unit>? = null
        override suspend fun shareTrip(id: GroupId, trip: Trip): GroupTripId {
            shareGate?.await()
            return GroupTripId("shared-route")
        }
        override suspend fun startGroupTrip(id: GroupTripId): Trip = checkNotNull(memberTrip)
        override suspend fun finishGroupTrip(id: GroupTripId) { finished += id }
        override suspend fun shareLocation(id: GroupId, point: GeoPoint, accuracyMeters: Double?, simulated: Boolean) = Unit
        override suspend fun stopSharingLocation(id: GroupId) = Unit
        override fun observeLocations(id: GroupId): Flow<LocationSync> = emptyFlow()
        override suspend fun participants(ids: Set<GroupTripId>) = emptyMap<GroupTripId, List<GroupParticipant>>()
        override fun observeGroup(id: GroupId): Flow<GroupSync> = live
    }

    private fun withViewModel(
        repository: FakeGroupRepository,
        store: TripsStore = TripsStore(nowEpochMillis = { 2_000L }),
        test: suspend TestScope.(TogetherViewModel) -> Unit,
    ) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = TogetherViewModel(repository, store)
            advanceUntilIdle()
            test(viewModel)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun anExistingGroupIsRestoredOnOpen() = withViewModel(FakeGroupRepository(existing = group)) { viewModel ->
        assertFalse(viewModel.state.value.loading)
        assertEquals(group, viewModel.state.value.group)
    }

    @Test
    fun creatingShowsTheGroupWithItsCode() {
        val repository = FakeGroupRepository().apply { groupToReturn = group }
        withViewModel(repository) { viewModel ->
            viewModel.create()
            advanceUntilIdle()

            assertEquals("K7MQ2X", viewModel.state.value.group?.joinCode?.value)
            assertFalse(viewModel.state.value.busy)
        }
    }

    @Test
    fun aDoubleTapCreatesOnlyOneGroup() {
        val gate = CompletableDeferred<Unit>()
        val repository = FakeGroupRepository().apply { groupToReturn = group; createGate = gate }
        withViewModel(repository) { viewModel ->
            viewModel.create()
            advanceUntilIdle()
            viewModel.create()
            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(1, repository.created)
        }
    }

    @Test
    fun theCodeIsNormalizedAndJoinWaitsForAValidCode() {
        val repository = FakeGroupRepository().apply { groupToReturn = group }
        withViewModel(repository) { viewModel ->
            viewModel.toggleJoinForm()
            viewModel.onCodeChange("k7 mq")
            viewModel.join()
            advanceUntilIdle()
            assertNull(repository.joinedWith)
            assertFalse(viewModel.state.value.codeValid)

            viewModel.onCodeChange("k7 mq2x9")
            assertEquals("K7MQ2X", viewModel.state.value.codeInput)
            viewModel.join()
            advanceUntilIdle()

            assertEquals(code, repository.joinedWith)
            assertEquals(group, viewModel.state.value.group)
            assertFalse(viewModel.state.value.joinFormOpen)
        }
    }

    @Test
    fun anExpiredCodeShowsTheServersMessage() {
        val repository = FakeGroupRepository().apply { joinFailure = GroupFailure.InvalidCode() }
        withViewModel(repository) { viewModel ->
            viewModel.onCodeChange("K7MQ2X")
            viewModel.join()
            advanceUntilIdle()

            assertEquals(GroupFailure.InvalidCode().message, viewModel.state.value.message)
            assertNull(viewModel.state.value.group)
        }
    }

    @Test
    fun liveUpdatesReplaceTheMembersAndShowReconnecting() {
        val repository = FakeGroupRepository(existing = group)
        val withBen = group.copy(members = group.members + GroupMember(member, "Ben", 2L))
        withViewModel(repository) { viewModel ->
            repository.live.emit(GroupSync.Reconnecting)
            advanceUntilIdle()
            assertEquals(GroupConnection.Reconnecting, viewModel.state.value.connection)

            repository.live.emit(GroupSync.Live(withBen))
            advanceUntilIdle()
            assertEquals(2, viewModel.state.value.group?.partySize)
            assertEquals(GroupConnection.Live, viewModel.state.value.connection)
        }
    }

    @Test
    fun aClosedGroupIsClearedWhileTheActiveTripContinues() {
        val repository = FakeGroupRepository(existing = group.copy(hostId = host))
        val store = TripsStore(nowEpochMillis = { 2_000L }).apply { start(trip) }
        withViewModel(repository, store) { viewModel ->
            repository.live.emit(GroupSync.Closed)
            advanceUntilIdle()

            assertNull(viewModel.state.value.group)
            assertEquals(TogetherViewModel.GROUP_ENDED_MESSAGE, viewModel.state.value.message)
            assertEquals(trip.id, store.snapshot().activeTrip?.trip?.id)
        }
    }

    @Test
    fun theHostSharesTheActiveTripAndItIsLinked() {
        val repository = FakeGroupRepository(existing = group)
        val store = TripsStore(nowEpochMillis = { 2_000L }).apply { start(trip) }
        withViewModel(repository, store) { viewModel ->
            viewModel.shareActiveTrip(assertNotNull(store.snapshot().activeTrip).trip)
            advanceUntilIdle()

            assertEquals(shared, store.snapshot().activeTrip?.trip?.groupTripId)
            assertEquals(shared, viewModel.state.value.group?.currentTripId)
        }
    }

    @Test
    fun aTripThatEndsWhileTheShareIsOnItsWayIsStillReportedAsFinished() {
        val gate = CompletableDeferred<Unit>()
        val repository = FakeGroupRepository(existing = group).apply { shareGate = gate }
        val store = TripsStore(nowEpochMillis = { 2_000L }).apply { start(trip) }
        withViewModel(repository, store) { viewModel ->
            viewModel.shareActiveTrip(assertNotNull(store.snapshot().activeTrip).trip)
            advanceUntilIdle()
            // The host's trip completes before the share response arrives.
            store.updateElapsed(trip.id, TRIP_SIMULATION_DURATION_MILLIS)
            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf(shared), repository.finished, "The group must not wait for a host who finished")
            assertEquals(shared, viewModel.state.value.group?.currentTripId)
            assertNull(store.snapshot().completedTrips.single().groupTripId, "The ended trip stays a solo record")

            // The host still waits for the others: no second route while a member is on the first.
            val past = store.snapshot().completedTrips
            assertEquals(shared, viewModel.state.value.finishedTripId)
            assertEquals(
                PlannerGroupGate.WaitForOthersToFinish,
                plannerGroupGate(viewModel.state.value.group, host, past, viewModel.state.value.finishedTripId),
            )
            assertEquals(TogetherTripAction.WaitForOthersToFinish, togetherTripAction(viewModel.state.value, host, null, past))
            val nextSolo = trip.copy(id = TripId("next-solo"))
            assertEquals(TogetherTripAction.WaitForOthersToFinish, togetherTripAction(viewModel.state.value, host, nextSolo, past))
        }
    }

    @Test
    fun aMemberStartsTheirOwnCopyAndTheScreenOpensIt() {
        val copy = trip.copy(id = TripId("my-copy"), ownerId = member, groupTripId = shared)
        val repository = FakeGroupRepository(existing = group.copy(currentTripId = shared)).apply { memberTrip = copy }
        val store = TripsStore(nowEpochMillis = { 2_000L })
        withViewModel(repository, store) { viewModel ->
            viewModel.startGroupTrip()
            advanceUntilIdle()

            assertEquals(shared, store.snapshot().activeTrip?.trip?.groupTripId)
            assertEquals(copy.id, viewModel.state.value.openTrip?.id)
            viewModel.onTripOpened()
            assertNull(viewModel.state.value.openTrip)
        }
    }

    @Test
    fun theHostLeavingIsNotReportedAsTheGroupEnding() {
        val repository = FakeGroupRepository(existing = group)
        withViewModel(repository) { viewModel ->
            viewModel.leave()
            repository.live.emit(GroupSync.Closed)
            advanceUntilIdle()

            assertEquals(1, repository.left)
            assertNull(viewModel.state.value.group)
            assertNull(viewModel.state.value.message)
        }
    }

    @Test
    fun finishingTheGroupTripIsReportedOnceAndTheGroupWaitsForEveryone() {
        val sharedGroup = group.copy(currentTripId = shared)
        val repository = FakeGroupRepository(existing = sharedGroup)
        val store = TripsStore(nowEpochMillis = { 2_000L }).apply { start(trip.copy(groupTripId = shared)) }
        withViewModel(repository, store) { viewModel ->
            viewModel.onTripsChanged()
            advanceUntilIdle()
            assertTrue(repository.finished.isEmpty(), "An unfinished group trip was reported as finished")

            store.updateElapsed(trip.id, TRIP_SIMULATION_DURATION_MILLIS)
            viewModel.onTripsChanged()
            viewModel.onTripsChanged()
            advanceUntilIdle()
            viewModel.onTripsChanged()
            advanceUntilIdle()

            assertEquals(listOf(shared), repository.finished)
            // The server ends the group only once everyone has finished.
            assertEquals(sharedGroup, viewModel.state.value.group)
            assertEquals(trip.id, store.snapshot().completedTrips.single().id)
        }
    }

    @Test
    fun aFinishMadeOfflineIsReportedWhenTheGroupLoads() {
        val repository = FakeGroupRepository(existing = group.copy(currentTripId = shared))
        val store = TripsStore(nowEpochMillis = { 2_000L }).apply {
            start(trip.copy(groupTripId = shared))
            updateElapsed(trip.id, TRIP_SIMULATION_DURATION_MILLIS)
        }
        withViewModel(repository, store) {
            assertEquals(listOf(shared), repository.finished)
        }
    }

    @Test
    fun cancellingWithoutSavingCountsAsFinishingAndTheGroupEndsWhenEveryoneHas() {
        val withBen = group.copy(members = group.members + GroupMember(member, "Ben", 2L), currentTripId = shared)
        val repository = FakeGroupRepository(existing = withBen)
        val store = TripsStore(nowEpochMillis = { 2_000L }).apply { start(trip.copy(groupTripId = shared)) }
        withViewModel(repository, store) { viewModel ->
            viewModel.onTripsChanged()
            store.cancel(trip.id, keepInHistory = false)
            viewModel.onTripsChanged()
            advanceUntilIdle()
            assertEquals(listOf(shared), repository.finished)

            repository.live.emit(GroupSync.TripDone)
            advanceUntilIdle()
            assertNull(viewModel.state.value.group)
            assertEquals(TogetherViewModel.GROUP_TRIP_DONE_MESSAGE, viewModel.state.value.message)
        }
    }

    @Test
    fun aFailedFirstLoadOffersRetryAndAlreadyJoinedFindsTheGroup() {
        val repository = FakeGroupRepository(existing = group).apply {
            loadFailures = 1
            createFailure = GroupFailure.AlreadyInGroup()
        }
        withViewModel(repository) { viewModel ->
            assertTrue(viewModel.state.value.loadFailed)
            assertNull(viewModel.state.value.group)

            // The server knows the group the screen couldn't load, so it's looked up again.
            viewModel.create()
            advanceUntilIdle()

            assertEquals(group, viewModel.state.value.group)
            assertFalse(viewModel.state.value.loadFailed)
        }
    }

    @Test
    fun retryingAFailedLoadShowsTheGroup() {
        val repository = FakeGroupRepository(existing = group).apply { loadFailures = 1 }
        withViewModel(repository) { viewModel ->
            assertTrue(viewModel.state.value.loadFailed)
            viewModel.reload()
            advanceUntilIdle()

            assertEquals(group, viewModel.state.value.group)
            assertFalse(viewModel.state.value.loadFailed)
        }
    }

    @Test
    fun theOfferedTripActionFollowsRoleAndActiveTrip() {
        val inGroup = TogetherUiState(group = group)
        val sharedGroup = TogetherUiState(group = group.copy(currentTripId = shared))
        val onGroupTrip = trip.copy(groupTripId = shared)
        val returnTrip = trip.copy(journey = TripJourney(TripJourneyKind.Return, TripId("outbound")))

        assertEquals(TogetherTripAction.None, togetherTripAction(TogetherUiState(), host, trip))
        assertEquals(TogetherTripAction.None, togetherTripAction(inGroup, host, null))
        assertEquals(TogetherTripAction.ShareActiveTrip, togetherTripAction(inGroup, host, trip))
        // One group trip at a time: no second share while the group has a current trip.
        assertEquals(TogetherTripAction.None, togetherTripAction(sharedGroup, host, trip))
        assertEquals(TogetherTripAction.None, togetherTripAction(inGroup, host, returnTrip))
        assertEquals(TogetherTripAction.OnGroupTrip, togetherTripAction(sharedGroup, host, onGroupTrip))
        assertEquals(TogetherTripAction.WaitForHost, togetherTripAction(inGroup, member, null))
        assertEquals(TogetherTripAction.StartGroupTrip, togetherTripAction(sharedGroup, member, null))
        assertEquals(TogetherTripAction.FinishCurrentTripFirst, togetherTripAction(sharedGroup, member, trip))
        assertEquals(TogetherTripAction.OnGroupTrip, togetherTripAction(sharedGroup, member, onGroupTrip))
        val finishedCopy = onGroupTrip.copy(status = TripStatus.Completed, completedAt = 3_000L)
        assertEquals(
            TogetherTripAction.WaitForOthersToFinish,
            togetherTripAction(sharedGroup, member, null, listOf(finishedCopy)),
        )
        assertEquals(
            TogetherTripAction.WaitForOthersToFinish,
            togetherTripAction(sharedGroup, host, null, listOf(finishedCopy)),
        )
        assertTrue(TogetherUiState(codeInput = "K7MQ2X").codeValid)
    }

    @Test
    fun onlyTheHostCanStartTripsFromThePlanner() {
        val withBen = group.copy(members = group.members + GroupMember(member, "Ben", 2L))
        val sharedGroup = withBen.copy(currentTripId = shared)
        val takenCopy = trip.copy(id = TripId("taken"), status = TripStatus.Completed, completedAt = 3_000L, groupTripId = shared)

        assertEquals(PlannerGroupGate.Open, plannerGroupGate(null, member, emptyList()))
        assertEquals(PlannerGroupGate.Open, plannerGroupGate(withBen, null, emptyList()))
        assertEquals(PlannerGroupGate.Open, plannerGroupGate(sharedGroup, host, emptyList()))
        assertEquals(PlannerGroupGate.WaitForHost("Ana"), plannerGroupGate(withBen, member, emptyList()))
        assertEquals(PlannerGroupGate.JoinSharedTrip("Ana"), plannerGroupGate(sharedGroup, member, emptyList()))
        // Whoever finished the shared trip waits for the rest of the group, host included.
        assertEquals(PlannerGroupGate.WaitForOthersToFinish, plannerGroupGate(sharedGroup, member, listOf(takenCopy)))
        assertEquals(PlannerGroupGate.WaitForOthersToFinish, plannerGroupGate(sharedGroup, host, listOf(takenCopy)))
        // The host's entry can be missing from a partial snapshot.
        val noHostEntry = withBen.copy(members = listOf(GroupMember(member, "Ben", 2L)))
        assertEquals(PlannerGroupGate.WaitForHost("the host"), plannerGroupGate(noHostEntry, member, emptyList()))
    }
}
