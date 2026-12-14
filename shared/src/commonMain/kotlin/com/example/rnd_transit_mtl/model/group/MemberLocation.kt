/*
 * Main author(s): Caio (98%)
 * AI-generated: 100% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~98% of the lines
 */

package com.example.rnd_transit_mtl.model.group

import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.ids.UserId

/** A marker turns stale after this long without an update (decision 90.Q4). */
const val LOCATION_STALE_AFTER_MILLIS: Long = 60_000L

/** Send a position at least this often while on the group trip (5 s at Gate 1; 2 s after the desk check). */
const val LOCATION_SEND_INTERVAL_MILLIS: Long = 2_000L

/** Or sooner, once the user has moved this far since the last send. */
const val LOCATION_SEND_DISTANCE_METERS: Double = 10.0

/** Never send more often than this, however fast the readings arrive. */
const val LOCATION_MIN_SEND_GAP_MILLIS: Long = 1_000L

/**
 * A group member's latest shared position, as the server keeps it.
 *
 * @property userId The member.
 * @property point Their position.
 * @property accuracyMeters GPS accuracy radius in metres, when known.
 * @property simulated True when the position comes from trip simulation, not GPS.
 * @property updatedAtMillis Server time of the update, in epoch milliseconds.
 */
data class MemberLocation(
    val userId: UserId,
    val point: GeoPoint,
    val accuracyMeters: Double?,
    val simulated: Boolean,
    val updatedAtMillis: Long,
)

/**
 * One labeled marker for another member on the trip map.
 *
 * @property userId The member.
 * @property label Their name, plus " · simulated" for a simulated position.
 * @property point Where to draw it.
 * @property stale True when the position is too old to be called live.
 * @property lastSeen "last seen …" for a stale marker, else null.
 */
data class GroupMapMarker(
    val userId: UserId,
    val label: String,
    val point: GeoPoint,
    val stale: Boolean,
    val lastSeen: String? = null,
)

/**
 * The markers to draw: every other current member with a shared position, by name.
 * The user's own position is left out (the map already shows it), and so is anyone who
 * is no longer in the group. Staleness compares the server's time with the device clock,
 * which ordinary clock skew of a few seconds doesn't upset at 60 s.
 *
 * @param locations Shared positions from the server.
 * @param group The current group, for names and membership.
 * @param currentUser The signed-in user.
 * @param nowMillis Device time in epoch milliseconds.
 */
fun groupMapMarkers(
    locations: List<MemberLocation>,
    group: Group,
    currentUser: UserId,
    nowMillis: Long,
): List<GroupMapMarker> {
    val names = group.members.associate { it.userId to it.displayName }
    return locations
        .filter { it.userId != currentUser }
        .mapNotNull { location ->
            val name = names[location.userId] ?: return@mapNotNull null
            val age = (nowMillis - location.updatedAtMillis).coerceAtLeast(0L)
            val stale = age > LOCATION_STALE_AFTER_MILLIS
            GroupMapMarker(
                userId = location.userId,
                label = if (location.simulated) "$name · simulated" else name,
                point = location.point,
                stale = stale,
                lastSeen = if (stale) lastSeenText(age) else null,
            )
        }
        .sortedBy { it.label.lowercase() }
}

/**
 * "last seen 45 s ago" under a minute, else "last seen 3 min ago".
 *
 * @param ageMillis How long ago the position was updated.
 */
internal fun lastSeenText(ageMillis: Long): String {
    val seconds = ageMillis / 1_000L
    return if (seconds < 60L) "last seen $seconds s ago" else "last seen ${seconds / 60L} min ago"
}

/**
 * A position that was sent, to throttle the next one.
 *
 * @property point Where the user was.
 * @property atMillis When it was sent, in epoch milliseconds.
 */
data class SentLocation(val point: GeoPoint, val atMillis: Long)

/**
 * Whether a new reading should be sent: the first one always; then at most once per
 * second, and only once [LOCATION_SEND_INTERVAL_MILLIS] has passed or the user has moved 10 m.
 *
 * @param last The last position sent, or null.
 * @param point The new reading.
 * @param nowMillis Device time in epoch milliseconds.
 */
fun shouldSendLocation(last: SentLocation?, point: GeoPoint, nowMillis: Long): Boolean {
    if (last == null) return true
    val elapsed = nowMillis - last.atMillis
    if (elapsed < LOCATION_MIN_SEND_GAP_MILLIS) return false
    return elapsed >= LOCATION_SEND_INTERVAL_MILLIS || last.point.distanceMetersTo(point) >= LOCATION_SEND_DISTANCE_METERS
}
