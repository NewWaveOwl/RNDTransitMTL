/*
 * Main author(s): Caio (92%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl.model

import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.group.Group
import com.example.rnd_transit_mtl.model.group.GroupJoinCode
import com.example.rnd_transit_mtl.model.group.GroupMember
import com.example.rnd_transit_mtl.model.group.LOCATION_SEND_INTERVAL_MILLIS
import com.example.rnd_transit_mtl.model.group.LOCATION_STALE_AFTER_MILLIS
import com.example.rnd_transit_mtl.model.group.MemberLocation
import com.example.rnd_transit_mtl.model.group.SentLocation
import com.example.rnd_transit_mtl.model.group.groupMapMarkers
import com.example.rnd_transit_mtl.model.group.shouldSendLocation
import com.example.rnd_transit_mtl.model.ids.GroupId
import com.example.rnd_transit_mtl.model.ids.UserId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MemberLocationTest {
    private val me = UserId("me")
    private val ana = UserId("ana")
    private val ben = UserId("ben")
    private val gone = UserId("gone")
    private val group = Group(
        id = GroupId("group-1"), joinCode = GroupJoinCode.parse("K7MQ2X"), hostId = ana,
        members = listOf(GroupMember(ana, "Ana", 1L), GroupMember(me, "Me", 2L), GroupMember(ben, "ben", 3L)),
    )
    private val oldPort = GeoPoint(45.5075, -73.5540)
    private val now = 1_000_000L

    private fun at(user: UserId, updatedAt: Long = now, simulated: Boolean = false) =
        MemberLocation(user, oldPort, 5.0, simulated, updatedAt)

    @Test
    fun markersLeaveOutYouAndDepartedMembersAndAreLabeledByName() {
        val markers = groupMapMarkers(
            listOf(at(me), at(ben, simulated = true), at(gone), at(ana)),
            group, me, now,
        )

        assertEquals(listOf("Ana", "ben · simulated"), markers.map { it.label })
        assertEquals(listOf(ana, ben), markers.map { it.userId })
    }

    @Test
    fun aPositionTurnsStaleAfterSixtySecondsAndSaysWhenItWasSeen() {
        val fresh = groupMapMarkers(listOf(at(ana, now - LOCATION_STALE_AFTER_MILLIS)), group, me, now).single()
        assertFalse(fresh.stale)
        assertNull(fresh.lastSeen)

        val stale = groupMapMarkers(listOf(at(ana, now - LOCATION_STALE_AFTER_MILLIS - 1)), group, me, now).single()
        assertTrue(stale.stale)
        assertEquals("last seen 1 min ago", stale.lastSeen)

        val longGone = groupMapMarkers(listOf(at(ana, now - 185_000L)), group, me, now).single()
        assertEquals("last seen 3 min ago", longGone.lastSeen)
    }

    @Test
    fun aPositionFromTheFutureCountsAsFresh() {
        // The server clock may run a little ahead of the device.
        assertFalse(groupMapMarkers(listOf(at(ana, now + 3_000L)), group, me, now).single().stale)
    }

    @Test
    fun sendingIsThrottledByTimeAndDistance() {
        val last = SentLocation(oldPort, now)
        val elevenMetresNorth = GeoPoint(oldPort.latitude + 0.0001, oldPort.longitude)
        val fiveMetresNorth = GeoPoint(oldPort.latitude + 0.000045, oldPort.longitude)

        assertTrue(shouldSendLocation(null, oldPort, now))
        assertFalse(shouldSendLocation(last, elevenMetresNorth, now + 999L), "Never more than once per second")
        assertTrue(shouldSendLocation(last, elevenMetresNorth, now + 1_000L), "Moving 10 m sends after 1 s")
        assertFalse(
            shouldSendLocation(last, fiveMetresNorth, now + LOCATION_SEND_INTERVAL_MILLIS - 1),
            "A small move waits for the send interval",
        )
        assertTrue(
            shouldSendLocation(last, oldPort, now + LOCATION_SEND_INTERVAL_MILLIS),
            "Standing still still sends every interval",
        )
    }
}
