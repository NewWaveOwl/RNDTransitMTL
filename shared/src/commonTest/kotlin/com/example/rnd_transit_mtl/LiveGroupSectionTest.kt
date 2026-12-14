/*
 * Main author(s): Caio (93%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.ViewModels.current_trip.liveGroupSection
import com.example.rnd_transit_mtl.ViewModels.together.GroupConnection
import com.example.rnd_transit_mtl.ViewModels.together.TogetherUiState
import com.example.rnd_transit_mtl.model.group.Group
import com.example.rnd_transit_mtl.model.group.GroupJoinCode
import com.example.rnd_transit_mtl.model.group.GroupMember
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The trip tab's group section follows the live group. */
class LiveGroupSectionTest {
    private val host = UserId("host")
    private val me = UserId("me")
    private val shared = GroupTripId("shared-route")
    private val group = Group(
        id = GroupId("group-1"), joinCode = GroupJoinCode.parse("K7MQ2X"), hostId = host,
        members = listOf(GroupMember(host, "Ana", 1L), GroupMember(me, "Ben", 2L)),
        currentTripId = shared,
    )
    private val soloTrip = Trip(
        id = TripId("trip-1"), status = TripStatus.Active, title = "Old Port walk",
        description = "Test fixture", imageUrl = "", origin = testOrigin, destination = testDestination,
        legs = testLegs(TransportId("walk")), plannedMinutes = 30,
        selectedTransports = listOf(TripTransportSnapshot(TransportId("walk"), "Walk", false)),
        selectedRoutes = emptyList(), attractionIntensity = 50f, createdAt = 1_000L,
    )
    private val groupTrip = soloTrip.copy(groupTripId = shared)
    private val live = TogetherUiState(loading = false, group = group)

    @Test
    fun aSoloTripHasNoSection() {
        assertEquals(GroupSectionState.Solo, liveGroupSection(soloTrip, live, me))
    }

    @Test
    fun theLiveGroupShowsItsMembersWithYouFirstAndTheHostMarked() {
        val ready = assertIs<GroupSectionState.Ready>(liveGroupSection(groupTrip, live, me))

        assertEquals(listOf("Ben", "Ana"), ready.details.participants.map { it.displayName })
        assertTrue(ready.details.participants[0].isCurrentUser)
        assertTrue(ready.details.participants[1].isHost)
        assertEquals(2, ready.details.partySize)
        assertFalse(ready.reconnecting)
    }

    @Test
    fun reconnectingKeepsTheLastMembersAndSaysSo() {
        val state = live.copy(connection = GroupConnection.Reconnecting)
        val ready = assertIs<GroupSectionState.Ready>(liveGroupSection(groupTrip, state, me))
        assertTrue(ready.reconnecting)
    }

    @Test
    fun loadingEndedFailedAndGuestEachHaveAClearState() {
        assertEquals(GroupSectionState.Loading, liveGroupSection(groupTrip, TogetherUiState(), me))
        assertEquals(
            GroupSectionState.Unavailable(GroupUnavailableReason.Ended),
            liveGroupSection(groupTrip, live.copy(group = null), me),
        )
        assertEquals(
            GroupSectionState.Unavailable(GroupUnavailableReason.Offline),
            liveGroupSection(groupTrip, live.copy(group = null, loadFailed = true), me),
        )
        assertEquals(
            GroupSectionState.Unavailable(GroupUnavailableReason.SignedOut),
            liveGroupSection(groupTrip, null, null),
        )
    }
}
