/*
 * Main author(s): Caio (97%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.ViewModels.history.GroupHistoryViewModel
import com.example.rnd_transit_mtl.ViewModels.history.groupSectionFor
import com.example.rnd_transit_mtl.data.group.GroupFailure
import com.example.rnd_transit_mtl.data.group.GroupRepository
import com.example.rnd_transit_mtl.data.group.GroupSync
import com.example.rnd_transit_mtl.data.group.LocationSync
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.group.Group
import com.example.rnd_transit_mtl.model.group.GroupJoinCode
import com.example.rnd_transit_mtl.model.group.GroupParticipant
import com.example.rnd_transit_mtl.model.group.GroupSectionState
import com.example.rnd_transit_mtl.model.group.GroupUnavailableReason
import com.example.rnd_transit_mtl.model.ids.GroupId
import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.model.trip.TripTransportSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class GroupHistoryViewModelTest {
    private val me = UserId("me")
    private val first = GroupTripId("first")
    private val second = GroupTripId("second")
    private val hidden = GroupTripId("hidden")

    private fun trip(id: String, groupTripId: GroupTripId?) = Trip(
        id = TripId(id), status = TripStatus.Completed, title = "Trip $id",
        description = "Test fixture", imageUrl = "", origin = testOrigin, destination = testDestination,
        legs = testLegs(TransportId("walk")), plannedMinutes = 30,
        selectedTransports = listOf(TripTransportSnapshot(TransportId("walk"), "Walk", false)),
        selectedRoutes = emptyList(), attractionIntensity = 50f, createdAt = 1_000L, completedAt = 2_000L,
        groupTripId = groupTripId,
    )

    private class FakeParticipants(val me: UserId) : GroupRepository {
        val requests = mutableListOf<Set<GroupTripId>>()
        var failuresLeft = 0
        /** Members who started the trip after the host, returned from then on. */
        val lateStarters = mutableListOf<GroupParticipant>()
        var gate: kotlinx.coroutines.CompletableDeferred<Unit>? = null

        override suspend fun participants(ids: Set<GroupTripId>): Map<GroupTripId, List<GroupParticipant>> {
            requests += ids
            gate?.await()
            if (failuresLeft > 0) {
                failuresLeft--
                throw GroupFailure.Network()
            }
            // "hidden" is a trip row security hides, so it's absent from the result.
            return ids.filter { it.value != "hidden" }.associateWith {
                listOf(
                    GroupParticipant(UserId("ana"), "Ana", isCurrentUser = false, isHost = true),
                    GroupParticipant(me, "Me", isCurrentUser = true),
                ) + lateStarters
            }
        }

        override suspend fun currentGroup(): Group? = null
        override suspend fun createGroup(): Group = error("unused")
        override suspend fun joinGroup(code: GroupJoinCode): Group = error("unused")
        override suspend fun leaveGroup(id: GroupId) = Unit
        override suspend fun shareTrip(id: GroupId, trip: Trip): GroupTripId = error("unused")
        override suspend fun startGroupTrip(id: GroupTripId): Trip = error("unused")
        override suspend fun finishGroupTrip(id: GroupTripId) = Unit
        override suspend fun shareLocation(id: GroupId, point: GeoPoint, accuracyMeters: Double?, simulated: Boolean) = Unit
        override suspend fun stopSharingLocation(id: GroupId) = Unit
        override fun observeLocations(id: GroupId): Flow<LocationSync> = emptyFlow()
        override fun observeGroup(id: GroupId): Flow<GroupSync> = emptyFlow()
    }

    private fun withViewModel(
        repository: FakeParticipants,
        test: suspend TestScope.(GroupHistoryViewModel) -> Unit,
    ) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            test(GroupHistoryViewModel(repository))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun soloTripsStaySoloWithoutARequest() = withViewModel(FakeParticipants(me)) { viewModel ->
        val solo = trip("solo", null)
        viewModel.load(listOf(solo))
        advanceUntilIdle()

        assertEquals(GroupSectionState.Solo, groupSectionFor(solo, viewModel.sections.value))
    }

    @Test
    fun severalGroupTripsLoadInOneRequestAndATripBeingReadIsntRequestedTwice() {
        val repository = FakeParticipants(me)
        withViewModel(repository) { viewModel ->
            val trips = listOf(trip("a", first), trip("b", second), trip("c", first), trip("solo", null))
            viewModel.load(trips)
            viewModel.load(trips)
            assertEquals(GroupSectionState.Loading, groupSectionFor(trips[0], viewModel.sections.value))
            advanceUntilIdle()

            assertEquals(listOf(setOf(first, second)), repository.requests)
            val ready = assertIs<GroupSectionState.Ready>(groupSectionFor(trips[0], viewModel.sections.value))
            assertEquals(2, ready.details.partySize)
            assertTrue(ready.details.participants.first().isCurrentUser)
        }
    }

    @Test
    fun aMemberWhoStartsAfterTheHostFinishedAppearsOnTheNextLoad() {
        val repository = FakeParticipants(me)
        withViewModel(repository) { viewModel ->
            val hosted = trip("a", first)
            viewModel.load(listOf(hosted))
            advanceUntilIdle()
            assertEquals(2, assertIs<GroupSectionState.Ready>(groupSectionFor(hosted, viewModel.sections.value)).details.partySize)

            // Another member starts the still-open group trip; History is shown again.
            repository.lateStarters += GroupParticipant(UserId("ben"), "Ben", isCurrentUser = false)
            val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
            repository.gate = gate
            viewModel.load(listOf(hosted))
            advanceUntilIdle()
            // While it reloads, the last list stays on screen instead of flickering to Loading.
            assertIs<GroupSectionState.Ready>(groupSectionFor(hosted, viewModel.sections.value))

            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(3, assertIs<GroupSectionState.Ready>(groupSectionFor(hosted, viewModel.sections.value)).details.partySize)
        }
    }

    @Test
    fun aFailedReadIsUnavailableAndRetryLoadsIt() {
        val repository = FakeParticipants(me).apply { failuresLeft = 1 }
        withViewModel(repository) { viewModel ->
            val groupTrip = trip("a", first)
            viewModel.load(listOf(groupTrip))
            advanceUntilIdle()
            assertEquals(
                GroupSectionState.Unavailable(GroupUnavailableReason.Offline),
                groupSectionFor(groupTrip, viewModel.sections.value),
            )

            viewModel.retry()
            advanceUntilIdle()
            assertIs<GroupSectionState.Ready>(groupSectionFor(groupTrip, viewModel.sections.value))
        }
    }

    @Test
    fun aTripTheServerHidesIsUnavailable() = withViewModel(FakeParticipants(me)) { viewModel ->
        val hiddenTrip = trip("h", hidden)
        viewModel.load(listOf(hiddenTrip))
        advanceUntilIdle()

        assertEquals(
            GroupSectionState.Unavailable(GroupUnavailableReason.Offline),
            groupSectionFor(hiddenTrip, viewModel.sections.value),
        )
    }

    @Test
    fun withoutAnAccountGroupTripsAskToSignIn() {
        assertEquals(
            GroupSectionState.Unavailable(GroupUnavailableReason.SignedOut),
            groupSectionFor(trip("a", first), null),
        )
        assertEquals(GroupSectionState.Solo, groupSectionFor(trip("solo", null), null))
    }
}
