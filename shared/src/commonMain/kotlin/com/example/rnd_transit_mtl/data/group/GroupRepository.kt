/*
 * Main author(s): Caio (99%)
 * AI-generated: 100% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~98% of the lines
 */

package com.example.rnd_transit_mtl.data.group

import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.group.Group
import com.example.rnd_transit_mtl.model.group.GroupJoinCode
import com.example.rnd_transit_mtl.model.group.GroupParticipant
import com.example.rnd_transit_mtl.model.group.MemberLocation
import com.example.rnd_transit_mtl.model.ids.GroupId
import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.model.trip.Trip
import kotlinx.coroutines.flow.Flow

/**
 * Live state of one group, as delivered by [GroupRepository.observeGroup].
 */
sealed interface GroupSync {
    /**
     * The latest group snapshot from the server.
     *
     * @property group Current members and shared trip.
     */
    data class Live(val group: Group) : GroupSync

    /** The connection dropped; the last snapshot may be out of date until it reconnects. */
    data object Reconnecting : GroupSync

    /** The group is gone for this user: the host left, or this user is no longer a member. */
    data object Closed : GroupSync

    /** Everyone in the group finished the group trip, so the group ended. */
    data object TripDone : GroupSync
}

/** Live shared positions of a group's members, from [GroupRepository.observeLocations]. */
sealed interface LocationSync {
    /**
     * The latest positions from the server, one per member who is sharing.
     *
     * @property locations Shared positions, including the user's own.
     */
    data class Live(val locations: List<MemberLocation>) : LocationSync

    /** The connection dropped; positions may be out of date until it reconnects. */
    data object Reconnecting : LocationSync
}

/**
 * Why a group action failed. Each case has a message that can be shown to the user.
 *
 * @param message Short, user-facing explanation.
 */
sealed class GroupFailure(message: String) : Exception(message) {
    /** The code does not match an open group, or the group closed when its host left. */
    class InvalidCode : GroupFailure("That code doesn't match an open group. It may have expired.")

    /** The user is already in another open group and must leave it first. */
    class AlreadyInGroup : GroupFailure("You're already in a group. Leave it before joining another.")

    /** Only the host can do this. */
    class NotHost : GroupFailure("Only the group's host can share a trip.")

    /** The user is no longer a member of this group. */
    class NotMember : GroupFailure("You're no longer in this group.")

    /** The shared trip is no longer the group's current trip. */
    class TripUnavailable : GroupFailure("That group trip is no longer available.")

    /** The user isn't on the group's current trip (or has finished it), so their position isn't shared. */
    class NotSharing : GroupFailure("Your location is shared only while you're on the group trip.")
    /** The group already has a trip in progress; a new one can be shared once everyone has finished it. */
    class TripInProgress : GroupFailure("Wait until everyone has finished the current group trip.")

    /** The server could not find a free code. Trying again normally works. */
    class CodeGenerationFailed : GroupFailure("Couldn't create a group code. Please try again.")

    /** The server could not be reached. */
    class Network : GroupFailure("Can't reach the server. Check your connection and try again.")

    /** Any other server refusal. */
    class Unexpected : GroupFailure("Something went wrong with the group. Please try again.")
}

/**
 * Creates, joins and follows live groups for the signed-in user.
 *
 * Every write is checked by the server; failures are thrown as [GroupFailure].
 */
internal interface GroupRepository {
    /** Returns the open group the user is in, or null. */
    suspend fun currentGroup(): Group?

    /** Creates a group hosted by the user and returns it with its join code. */
    suspend fun createGroup(): Group

    /**
     * Joins an open group. Joining the same group again returns it unchanged.
     *
     * @param code Code typed by the user.
     */
    suspend fun joinGroup(code: GroupJoinCode): Group

    /**
     * Leaves a group. When the host leaves, the group closes for everyone.
     *
     * @param id Group to leave.
     */
    suspend fun leaveGroup(id: GroupId)

    /**
     * Shares the host's planned route with the group.
     *
     * @param id Group the user hosts.
     * @param trip Route to share; only its route, title, description and image are sent.
     * @return The new shared group trip.
     */
    suspend fun shareTrip(id: GroupId, trip: Trip): GroupTripId

    /**
     * Records the user as a participant and returns their own copy of the shared trip,
     * ready to start: a new trip ID, Generated status, and [Trip.groupTripId] set.
     *
     * @param id The group's current shared trip.
     */
    suspend fun startGroupTrip(id: GroupTripId): Trip

    /**
     * Records that the user finished (completed or cancelled) their copy of a group trip.
     * Once every member has, the server ends the group and members get [GroupSync.TripDone].
     * Doing it again changes nothing.
     *
     * @param id The group trip the user started.
     */
    suspend fun finishGroupTrip(id: GroupTripId)

    /**
     * Reads who started each group trip, in one request for all of them, ordered by start
     * time. An empty set makes no request. A trip the user may not see is absent from the map.
     *
     * @param ids Group trips to read.
     */
    suspend fun participants(ids: Set<GroupTripId>): Map<GroupTripId, List<GroupParticipant>>

    /**
     * Shares the user's latest position with their group, replacing the previous one.
     *
     * @param id The user's group.
     * @param point Where the user is.
     * @param accuracyMeters GPS accuracy radius in metres, when known.
     * @param simulated True when the position comes from trip simulation.
     */
    suspend fun shareLocation(id: GroupId, point: GeoPoint, accuracyMeters: Double?, simulated: Boolean)

    /**
     * Stops sharing: the server deletes the user's position. Doing it again changes nothing.
     *
     * @param id The user's group.
     */
    suspend fun stopSharingLocation(id: GroupId)

    /**
     * Follows the group's shared positions live. Emits them once connected and after every change.
     *
     * @param id Group to follow.
     */
    fun observeLocations(id: GroupId): Flow<LocationSync>

    /**
     * Follows a group live. Emits a snapshot once connected and after every change.
     *
     * @param id Group to follow.
     */
    fun observeGroup(id: GroupId): Flow<GroupSync>
}
