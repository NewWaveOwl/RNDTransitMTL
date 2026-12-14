/*
 * Main author(s): Caio (90%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl.model

import com.example.rnd_transit_mtl.model.group.GameState
import com.example.rnd_transit_mtl.model.group.GroupParticipant
import com.example.rnd_transit_mtl.model.group.GroupSectionState
import com.example.rnd_transit_mtl.model.group.GroupTripDetails
import com.example.rnd_transit_mtl.model.group.GroupUnavailableReason
import com.example.rnd_transit_mtl.model.group.groupSectionOf
import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.model.ids.UserId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class GroupTripDetailsTest {
    private val shared = GroupTripId("shared-route")
    private val ana = GroupParticipant(UserId("ana"), "Ana", isCurrentUser = false, isHost = true)
    private val ben = GroupParticipant(UserId("ben"), "Ben", isCurrentUser = true)
    private val cleo = GroupParticipant(UserId("cleo"), "Cleo", isCurrentUser = false)

    @Test
    fun theCurrentUserIsListedFirstAndTheOthersKeepTheirOrder() {
        val ready = assertIs<GroupSectionState.Ready>(groupSectionOf(shared, listOf(ana, ben, cleo)))

        assertEquals(listOf(ben, ana, cleo), ready.details.participants)
        assertEquals(3, ready.details.partySize)
        assertEquals(GameState.None, ready.details.gameState)
    }

    @Test
    fun noParticipantsIsUnavailableNotAPartyOfZero() {
        assertEquals(
            GroupSectionState.Unavailable(GroupUnavailableReason.Offline),
            groupSectionOf(shared, emptyList()),
        )
        assertFailsWith<IllegalArgumentException> { GroupTripDetails(shared, emptyList()) }
    }
}
