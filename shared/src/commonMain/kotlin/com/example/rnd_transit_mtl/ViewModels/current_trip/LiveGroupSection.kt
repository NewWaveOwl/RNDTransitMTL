/*
 * Main author(s): Caio (95%)
 * AI-generated: ~95% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~95% of the lines
 */

package com.example.rnd_transit_mtl.ViewModels.current_trip

import com.example.rnd_transit_mtl.ViewModels.together.GroupConnection
import com.example.rnd_transit_mtl.ViewModels.together.TogetherUiState
import com.example.rnd_transit_mtl.model.group.GroupParticipant
import com.example.rnd_transit_mtl.model.group.GroupSectionState
import com.example.rnd_transit_mtl.model.group.GroupUnavailableReason
import com.example.rnd_transit_mtl.model.group.groupSectionOf
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.trip.Trip

/**
 * The trip tab's group section: the members of the live group (people can leave mid-trip),
 * from the account's group state, which follows the group over Realtime.
 *
 * @param trip The active trip.
 * @param state The account's group state, or null for a guest.
 * @param userId The signed-in user, or null for a guest.
 */
internal fun liveGroupSection(trip: Trip, state: TogetherUiState?, userId: UserId?): GroupSectionState {
    val sharedId = trip.groupTripId ?: return GroupSectionState.Solo
    if (state == null || userId == null) return GroupSectionState.Unavailable(GroupUnavailableReason.SignedOut)
    if (state.loading) return GroupSectionState.Loading
    val group = state.group
    if (group == null || group.currentTripId != sharedId) {
        val reason = if (state.loadFailed) GroupUnavailableReason.Offline else GroupUnavailableReason.Ended
        return GroupSectionState.Unavailable(reason)
    }
    val members = group.members.map { member ->
        GroupParticipant(
            userId = member.userId,
            displayName = member.displayName,
            isCurrentUser = member.userId == userId,
            isHost = group.isHost(member.userId),
        )
    }
    val section = groupSectionOf(sharedId, members)
    return if (section is GroupSectionState.Ready && state.connection == GroupConnection.Reconnecting) {
        section.copy(reconnecting = true)
    } else {
        section
    }
}
