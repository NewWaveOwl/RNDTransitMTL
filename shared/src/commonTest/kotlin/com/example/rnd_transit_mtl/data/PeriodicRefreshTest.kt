/*
 * Main author(s): Caio (96%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl.data

import com.example.rnd_transit_mtl.data.group.GroupChange
import com.example.rnd_transit_mtl.data.group.GroupChangeSource
import com.example.rnd_transit_mtl.data.group.withPeriodicRefresh
import com.example.rnd_transit_mtl.model.ids.GroupId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The periodic reread behind the group and location watchers (PR #122 review; #90 findings 2–3). */
@OptIn(ExperimentalCoroutinesApi::class)
class PeriodicRefreshTest {
    @Test
    fun aQuietChannelStillRereadsOnSchedule() = runTest {
        // Realtime sends nothing (as with an unfiltered DELETE), yet a reread comes every 15 s.
        val quiet = GroupChangeSource { flow { awaitCancellation() } }
        val signals = quiet.withPeriodicRefresh(15_000L).changes(GroupId("group-1")).take(2).toList()

        assertEquals(listOf(GroupChange.Changed, GroupChange.Changed), signals)
        assertEquals(30_000L, currentTime)
    }

    @Test
    fun realtimeSignalsStillArriveRightAway() = runTest {
        val live = GroupChangeSource {
            flow {
                emit(GroupChange.Connected)
                delay(1_000L)
                emit(GroupChange.Disconnected)
                awaitCancellation()
            }
        }
        val signals = live.withPeriodicRefresh(15_000L).changes(GroupId("group-1")).take(3).toList()

        assertEquals(listOf(GroupChange.Connected, GroupChange.Disconnected, GroupChange.Changed), signals)
    }
}
