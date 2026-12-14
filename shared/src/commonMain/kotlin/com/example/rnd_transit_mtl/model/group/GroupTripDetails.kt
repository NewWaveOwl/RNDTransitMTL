/*
 * Main author(s): Caio (99%)
 * AI-generated: 100% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~99% of the lines
 */

package com.example.rnd_transit_mtl.model.group

import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.model.ids.UserId

/** The game a group is playing during a trip. Games arrive with #104; until then it's [None]. */
sealed interface GameState {
    /** No game is running. */
    data object None : GameState

    /**
     * A game is running.
     *
     * @property name Name shown to the group.
     */
    data class Active(val name: String) : GameState
}

/**
 * One person shown in a group section.
 *
 * @property userId The person's account.
 * @property displayName Name copied from their username when they joined or started the trip.
 * @property isCurrentUser True for the signed-in user, who is listed first as "You".
 * @property isHost True for the group's host, when known.
 */
data class GroupParticipant(
    val userId: UserId,
    val displayName: String,
    val isCurrentUser: Boolean,
    val isHost: Boolean = false,
)

/**
 * Who is (trip tab) or was (History) on a group trip. Display data only: it's never saved
 * in a [com.example.rnd_transit_mtl.model.trip.Trip] or in saved state.
 *
 * @property groupTripId The shared group trip.
 * @property participants The people to show, the current user first, never empty.
 * @property gameState The group's game, [GameState.None] until #104.
 */
data class GroupTripDetails(
    val groupTripId: GroupTripId,
    val participants: List<GroupParticipant>,
    val gameState: GameState = GameState.None,
) {
    init {
        require(participants.isNotEmpty()) { "A group trip has at least one participant." }
    }

    /** Number of people shown. */
    val partySize: Int get() = participants.size
}

/** Why group details can't be shown. */
enum class GroupUnavailableReason {
    /** The server couldn't be reached, or didn't return the group; retrying may help. */
    Offline,

    /** The group ended (the host left, or everyone finished). */
    Ended,

    /** Group details need an account. */
    SignedOut,
}

/** What a group section shows for one trip. */
sealed interface GroupSectionState {
    /** A solo trip: no section at all. */
    data object Solo : GroupSectionState

    /** The group details are on their way. */
    data object Loading : GroupSectionState

    /**
     * The group details are known.
     *
     * @property details Who is or was on the trip.
     * @property reconnecting True while live updates are down and the list may be out of date.
     */
    data class Ready(val details: GroupTripDetails, val reconnecting: Boolean = false) : GroupSectionState

    /**
     * The group details can't be shown; the rest of the trip stays usable.
     *
     * @property reason Why, which decides the message and whether Retry is offered.
     */
    data class Unavailable(val reason: GroupUnavailableReason) : GroupSectionState
}

/**
 * Builds a section from the people on a group trip: the current user first, then the
 * others in their original order. No people means the details couldn't be read.
 *
 * @param groupTripId The shared group trip.
 * @param participants The people on the trip, in join or start order.
 * @param gameState The group's game.
 */
fun groupSectionOf(
    groupTripId: GroupTripId,
    participants: List<GroupParticipant>,
    gameState: GameState = GameState.None,
): GroupSectionState =
    if (participants.isEmpty()) {
        GroupSectionState.Unavailable(GroupUnavailableReason.Offline)
    } else {
        val (you, others) = participants.partition { it.isCurrentUser }
        GroupSectionState.Ready(GroupTripDetails(groupTripId, you + others, gameState))
    }
