/*
 * Main author(s): Caio (100%)
 * AI-generated: 100% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~99% of the lines
 */

package com.example.rnd_transit_mtl.data.group

import com.example.rnd_transit_mtl.model.ids.GroupId
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A signal that a group's server state may have changed. */
internal enum class GroupChange {
    /** Subscribed (first time or after a reconnect): events may have been missed. */
    Connected,

    /** A row of the group or its membership changed. */
    Changed,

    /** The live connection is down; changes are not being received. */
    Disconnected,
}

/**
 * Tells when to refetch a group. Events carry no data the app relies on: under row
 * security, delete events only include keys, so the repository always rereads the group.
 */
internal fun interface GroupChangeSource {
    /**
     * @param id Group to follow.
     * @return Signals until the collector stops; collecting opens the live subscription.
     */
    fun changes(id: GroupId): Flow<GroupChange>
}

/**
 * Reread the group (members, shared trip) at least this often. Realtime makes it faster while its
 * connection holds, but a missed event or a dropped socket must not leave the roster, the Join trip
 * action or the planner gate stale (PR #122 review).
 */
internal const val GROUP_REFRESH_MILLIS = 5_000L

/**
 * Adds a [GroupChange.Changed] every [intervalMillis] to this source's signals. Realtime can drop,
 * miss events, and can't filter DELETE events, so a member leaving may produce no signal on a
 * filtered channel; the periodic reread makes every change show within the interval anyway.
 *
 * @param intervalMillis Time between extra rereads, in milliseconds.
 */
internal fun GroupChangeSource.withPeriodicRefresh(intervalMillis: Long): GroupChangeSource {
    val source = this
    return GroupChangeSource { id ->
        channelFlow {
            launch {
                while (true) {
                    delay(intervalMillis)
                    send(GroupChange.Changed)
                }
            }
            source.changes(id).collect { send(it) }
        }
    }
}

/** Reread members' positions at least this often, as fast as they are sent (review finding 2, desk check). */
internal const val LOCATION_REFRESH_MILLIS = 2_000L

/**
 * [GroupChangeSource] backed by Supabase Realtime postgres changes. By default it follows a
 * group's row and its members; [locations] follows the members' shared positions instead.
 *
 * @param client Supabase client with the Realtime plugin installed.
 * @param channelPrefix Channel name prefix; each kind of subscription has its own channel.
 * @param tables Tables to follow, each with the column that holds the group ID.
 */
internal class RealtimeGroupChangeSource(
    private val client: SupabaseClient,
    private val channelPrefix: String = "group",
    private val tables: List<Pair<String, String>> = listOf("groups" to "id", "group_members" to "group_id"),
) : GroupChangeSource {
    override fun changes(id: GroupId): Flow<GroupChange> = channelFlow {
        val channel = client.channel("$channelPrefix-${id.value}")
        // Change flows must be registered before subscribing.
        val rows = tables.map { (tableName, groupColumn) ->
            channel.postgresChangeFlow<PostgresAction>(schema = "public") {
                table = tableName
                filter(groupColumn, FilterOperator.EQ, id.value)
            }
        }
        launch { merge(*rows.toTypedArray()).collect { send(GroupChange.Changed) } }
        launch {
            var subscribedBefore = false
            channel.status.collect { status ->
                when (status) {
                    RealtimeChannel.Status.SUBSCRIBED -> {
                        subscribedBefore = true
                        send(GroupChange.Connected)
                    }
                    RealtimeChannel.Status.SUBSCRIBING,
                    RealtimeChannel.Status.UNSUBSCRIBED ->
                        if (subscribedBefore) send(GroupChange.Disconnected)
                    RealtimeChannel.Status.UNSUBSCRIBING -> Unit
                }
            }
        }
        try {
            channel.subscribe()
            awaitCancellation()
        } finally {
            withContext(NonCancellable) { client.realtime.removeChannel(channel) }
        }
    }

    internal companion object {
        /**
         * Follows the shared positions of a group's members, on its own channel.
         *
         * @param client Supabase client with the Realtime plugin installed.
         */
        fun locations(client: SupabaseClient) = RealtimeGroupChangeSource(
            client,
            channelPrefix = "group-locations",
            tables = listOf("group_member_locations" to "group_id"),
        )
    }
}
