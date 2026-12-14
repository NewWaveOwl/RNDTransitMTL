/*
 * Main author(s): Caio (98%)
 * AI-generated: ~95% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~92% of the lines
 */

package com.example.rnd_transit_mtl.data.remote.dto

import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.group.Group
import com.example.rnd_transit_mtl.model.group.GroupJoinCode
import com.example.rnd_transit_mtl.model.group.GroupMember
import com.example.rnd_transit_mtl.model.group.GroupParticipant
import com.example.rnd_transit_mtl.model.group.MemberLocation
import com.example.rnd_transit_mtl.model.ids.GroupId
import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.model.ids.UserId
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One group_members row embedded in a group read. */
@Serializable
data class GroupMemberDto(
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("joined_at") val joinedAt: String,
)

/**
 * One groups row. A full read embeds its members; function results leave them out.
 */
@Serializable
data class GroupDto(
    val id: String,
    @SerialName("join_code") val joinCode: String,
    @SerialName("host_id") val hostId: String,
    @SerialName("current_group_trip_id") val currentGroupTripId: String? = null,
    val members: List<GroupMemberDto> = emptyList(),
)

/** The part of a group_trips row the app needs besides the shared route. */
@Serializable
data class GroupTripRefDto(val id: String)

/** One group_member_locations row. */
@Serializable
data class MemberLocationDto(
    @SerialName("user_id") val userId: String,
    val latitude: Double,
    val longitude: Double,
    @SerialName("accuracy_meters") val accuracyMeters: Double? = null,
    val simulated: Boolean = false,
    @SerialName("updated_at") val updatedAt: String,
)

/**
 * Converts a shared position.
 *
 * @return The position, or null when the row breaks a model rule.
 */
fun MemberLocationDto.toDomainOrNull(): MemberLocation? = runCatchingInvalid {
    MemberLocation(
        userId = UserId(userId),
        point = GeoPoint(latitude, longitude),
        accuracyMeters = accuracyMeters,
        simulated = simulated,
        updatedAtMillis = Instant.parse(updatedAt).toEpochMilliseconds(),
    )
}

/** The host of a group trip, embedded in a participants read. */
@Serializable
data class GroupTripHostDto(@SerialName("created_by") val createdBy: String)

/** One group_trip_participants row, with its trip's host embedded. */
@Serializable
data class GroupTripParticipantDto(
    @SerialName("group_trip_id") val groupTripId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("group_trip") val groupTrip: GroupTripHostDto? = null,
)

/**
 * Converts a participants row for display.
 *
 * @param currentUser The signed-in user, marked so they can be listed first.
 * @return The participant, or null when the row breaks a model rule.
 */
fun GroupTripParticipantDto.toDomainOrNull(currentUser: UserId): GroupParticipant? = runCatchingInvalid {
    require(displayName.isNotBlank())
    GroupParticipant(
        userId = UserId(userId),
        displayName = displayName,
        isCurrentUser = userId == currentUser.value,
        isHost = groupTrip?.createdBy == userId,
    )
}

/**
 * Converts a group read into a [Group]; members are ordered by join time.
 *
 * @return The group, or null when the row breaks a model rule.
 */
fun GroupDto.toDomainOrNull(): Group? = runCatchingInvalid {
    Group(
        id = GroupId(id),
        joinCode = GroupJoinCode.parse(joinCode),
        hostId = UserId(hostId),
        members = members
            .map { GroupMember(UserId(it.userId), it.displayName, Instant.parse(it.joinedAt).toEpochMilliseconds()) }
            .sortedBy { it.joinedAt },
        currentTripId = currentGroupTripId?.let(::GroupTripId),
    )
}
