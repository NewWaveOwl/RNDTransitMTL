/*
 * Main author(s): Artiom (86%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (live group trips #122), ~13% of the lines
 */

package com.example.rnd_transit_mtl.simulation

import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.state.trip.TRIP_SIMULATION_DURATION_MILLIS
import com.example.rnd_transit_mtl.state.trip.TripActionResult
import com.example.rnd_transit_mtl.state.trip.TripsStore
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Real time a group trip's simulation takes, in milliseconds: slow enough for the other members
 * to see the position move and update (about 36 shared positions at one per 5 s).
 */
internal const val GROUP_TRIP_PLAYBACK_MILLIS: Long = 180_000L

/**
 * Measures active simulation time for one stored trip.
 *
 * This object is transient. Its time marks are never saved.
 * TripsStore saves the accumulated elapsed milliseconds.
 *
 * The screen owns frame scheduling, lifecycle observation, and navigation.
 * All methods must be called on the UI thread.
 *
 * @param playbackDurationMillis Real time the whole simulated trip takes to play. The simulated
 * trip is always [TRIP_SIMULATION_DURATION_MILLIS] long; a longer playback slows it down. Group
 * trips use [GROUP_TRIP_PLAYBACK_MILLIS] so the other members can watch the position move (#90).
 */
internal class ActiveTripSimulation(
    private val tripsStore: TripsStore,
    private val tripId: TripId,
    private val timeSource: TimeSource = TimeSource.Monotonic,
    private val playbackDurationMillis: Long = TRIP_SIMULATION_DURATION_MILLIS,
) {
    init {
        require(playbackDurationMillis > 0L) { "Playback must take some time." }
    }

    /**
     * Identifies one continuous active interval.
     *
     * Keeping the identity lets an older coroutine's finally block
     * avoid pausing a newer resumed interval.
     */
    internal class Session internal constructor(
        internal val startedAt: TimeMark,
        internal val initialElapsedMillis: Long
    )

    private var currentSession: Session? = null

    /**
     * Begins an interval from the authoritative saved elapsed value.
     *
     * Does not create a trip or regenerate endpoints.
     */
    fun resume(): Session? {
        pause()

        val active = tripsStore.state.value.activeTrip
            ?.takeIf { it.trip.id == tripId }
            ?: return null

        // Explicitly switching from GPS to debug playback resumes at the saved route position.
        val initialElapsed = maxOf(active.elapsedMillis, active.routeProgress
            ?.let { (it * TRIP_SIMULATION_DURATION_MILLIS).toLong() } ?: 0L)
        if (active.routeProgress != null) tripsStore.updateElapsed(tripId, initialElapsed)

        return Session(
            startedAt = timeSource.markNow(),
            initialElapsedMillis = initialElapsed
        ).also {
            currentSession = it
        }
    }

    /**
     * Publishes total elapsed active time.
     *
     * Returns false when the session has stopped, the trip is missing,
     * or the final update has completed the trip.
     */
    fun checkpoint(session: Session): Boolean {
        if (currentSession !== session) return false

        val stillActive = publishElapsed(session)

        if (!stillActive && currentSession === session) {
            currentSession = null
        }

        return stillActive
    }

    /**
     * Flushes the final partial-frame interval and stops this session.
     *
     * A stale session cannot stop a newer session.
     * Calling pause repeatedly is harmless.
     */
    fun pause(session: Session? = currentSession) {
        if (session == null || currentSession !== session) return

        currentSession = null
        publishElapsed(session)
    }

    private fun publishElapsed(session: Session): Boolean {
        val active = tripsStore.state.value.activeTrip
            ?.takeIf { it.trip.id == tripId }
            ?: return false

        val availableMillis =
            TRIP_SIMULATION_DURATION_MILLIS -
                    session.initialElapsedMillis

        val realMillis = session.startedAt
            .elapsedNow()
            .inWholeMilliseconds
            .coerceAtLeast(0L)
        // Real time scaled to simulated time: 1:1 by default, slower for group trips.
        val measuredMillis = (realMillis * TRIP_SIMULATION_DURATION_MILLIS / playbackDurationMillis)
            .coerceAtMost(availableMillis)

        val totalElapsedMillis =
            session.initialElapsedMillis + measuredMillis

        /*
         * A session normally owns every update for this active trip.
         * The maximum also prevents a stale value from regressing
         * an elapsed value already present in the store.
         */
        val authoritativeElapsedMillis =
            maxOf(totalElapsedMillis, active.elapsedMillis)

        val result = tripsStore.updateElapsed(
            tripId = tripId,
            elapsedMillis = authoritativeElapsedMillis
        )

        /*
         * updateElapsed records completion in one snapshot at 10000 ms.
         * An Applied result can therefore mean that active state
         * has just been replaced by a completed record.
         */
        return result == TripActionResult.Applied &&
                tripsStore.activeTrip?.id == tripId
    }
}
