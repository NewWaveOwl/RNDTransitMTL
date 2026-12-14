/*
 * Main author(s): Artiom (80%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.state.trip

import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.model.ids.TripId
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver as ComposeSaver
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.model.review.TripReview
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Clock
import com.example.rnd_transit_mtl.state.review.ReviewDraft

/**
 * Owns active trip state, local working records, pending review handling,
 * and unsaved review drafts.
 *
 * All operations are synchronous and must be called from the UI
 * thread. They replace one observable snapshot rather than mutating
 * separate collections or exposing mutable state setters.
 *
 * The store does not own a timer or Navigator. A screen supplies
 * accumulated active time; navigation acknowledges pending review
 * only after its destination has been established.
 *
 * nowEpochMillis supplies record timestamps, not simulation timing.
 * An injected clock function must not throw.
 */
class TripsStore private constructor(
    initialState: TripsState,
    private val nowEpochMillis: () -> Long
) {
    constructor(
        nowEpochMillis: () -> Long = {
            Clock.System.now().toEpochMilliseconds()
        }
    ) : this(
        initialState = TripsState(),
        nowEpochMillis = nowEpochMillis
    )

    private val mutableState = mutableStateOf(
        detachedSnapshot(initialState)
    )

    /**
     * Read-only observable access to the one source of truth.
     *
     * Treat all supplied lists and maps as immutable values.
     */
    val state: State<TripsState>
        get() = mutableState

    internal var onPendingFinalTripsChanged: ((List<Trip>) -> Unit)? = null
    internal var onReviewDraftsChanged: (() -> Unit)? = null
    internal var onGuestAchievementsEarned: ((Set<String>) -> Unit)? = null
    private val liveCompletions = mutableSetOf<TripId>()
    internal val queueFinalTrips: Boolean get() = onPendingFinalTripsChanged != null

    internal fun completedInSession(id: TripId): Boolean = id in liveCompletions

    internal fun recoverActiveTrip(active: ActiveTripState) {
        val current = state.value
        if (current.activeTrip == null && current.pendingReviewTripId == null && findInHistory(active.trip.id) == null) {
            mutableState.value = current.copy(activeTrip = active)
        }
    }

    internal fun restorePendingFinalTrips(trips: List<Trip>) {
        for (trip in trips) {
            val current = mutableState.value
            if (trip.id in current.pendingFinalTripIds) continue
            restoreFinalTrip(trip)
            mutableState.value = mutableState.value.copy(
                pendingFinalTripIds = mutableState.value.pendingFinalTripIds + trip.id
            )
        }
    }

    internal fun restoreGuestHistory(
        history: List<Trip>,
        progress: GuestAchievementProgress = state.value.guestAchievements ?: GuestAchievementProgress(),
    ) {
        val current = mutableState.value
        val completed = history.filter { it.status == TripStatus.Completed }
        val completedIds = completed.map { it.id }.toSet()
        mutableState.value = current.copy(
            activeTrip = current.activeTrip?.takeUnless { active -> history.any { it.id == active.trip.id } },
            completedTrips = completed,
            guestAchievements = completed.fold(progress, GuestAchievementProgress::record),
            cancelledTrips = history.filter { it.status == TripStatus.Cancelled },
            pendingReviewTripId = current.pendingReviewTripId?.takeIf { it in completedIds },
            reviewDrafts = current.reviewDrafts.filterKeys { it in completedIds },
        )
    }

    /** A durable final record supersedes an older active-trip platform snapshot. */
    internal fun restoreFinalTrip(trip: Trip) {
        val current = mutableState.value
        if (current.activeTrip?.trip?.id == trip.id) {
            mutableState.value = current.copy(activeTrip = null)
        }
        acceptStoredTrip(trip)
    }

    internal fun acceptStoredTrip(trip: Trip, acknowledgeWrite: Boolean = false) {
        val current = mutableState.value
        val id = trip.id
        if (current.activeTrip?.trip?.id == id) return
        if (!acknowledgeWrite && id in current.pendingFinalTripIds) return

        mutableState.value = current.copy(
            guestAchievements = current.guestAchievements?.record(trip),
            completedTrips = current.completedTrips.filterNot { it.id == id } +
                listOf(trip).filter { it.status == TripStatus.Completed },
            cancelledTrips = current.cancelledTrips.filterNot { it.id == id } +
                listOf(trip).filter { it.status == TripStatus.Cancelled },
            pendingFinalTripIds = current.pendingFinalTripIds - id
        )
        if (acknowledgeWrite) {
            liveCompletions.remove(id)
            onPendingFinalTripsChanged?.invoke(pendingFinalTrips())
        }
    }

    internal fun pendingFinalTrips(): List<Trip> =
        state.value.pendingFinalTripIds.mapNotNull(::findInHistory)

    val activeTrip: Trip?
        get() = mutableState.value.activeTrip?.trip

    val elapsedMillis: Long
        get() = mutableState.value.activeTrip?.elapsedMillis ?: 0L

    /**
     * Progress for the current active trip, or zero when none exists.
     *
     * Use progressFor(tripId) when displaying a specific trip through
     * the transition from active to completed.
     */
    val progress: Float
        get() = state.value.activeTrip?.routeProgress ?: (elapsedMillis.toFloat() /
                TRIP_SIMULATION_DURATION_MILLIS.toFloat())

    val completedTrips: List<Trip>
        get() = mutableState.value.completedTrips

    /** Cancelled trips the user chose to keep in History. */
    val cancelledTrips: List<Trip>
        get() = mutableState.value.cancelledTrips

    val pendingReviewTripId: TripId?
        get() = mutableState.value.pendingReviewTripId

    val reviewDrafts: Map<TripId, ReviewDraft>
        get() = mutableState.value.reviewDrafts

    /**
     * Finds either the active trip or a completed trip.
     *
     * Null is the unsuccessful lookup result for a missing/deleted ID.
     * A lookup never creates or restores a record from a route parameter.
     */
    fun findTrip(tripId: TripId): Trip? {
        val current = mutableState.value
        return current.activeTrip?.trip?.takeIf { it.id == tripId }
            ?: current.completedTrips.firstOrNull { it.id == tripId }
            ?: current.cancelledTrips.firstOrNull { it.id == tripId }
    }

    /** A completed or kept cancelled trip, as History shows them. */
    fun findInHistory(tripId: TripId): Trip? =
        findCompleted(tripId)
            ?: mutableState.value.cancelledTrips.firstOrNull { it.id == tripId }

    internal fun editSavedTrip(tripId: TripId, title: String, description: String): Boolean {
        val trip = findInHistory(tripId) ?: return false
        if (title.isBlank() || description.isBlank()) return false
        val updated = trip.copy(title = title.trim(), description = description.trim())
        val current = mutableState.value
        mutableState.value = current.copy(
            completedTrips = current.completedTrips.map { if (it.id == tripId) updated else it },
            cancelledTrips = current.cancelledTrips.map { if (it.id == tripId) updated else it },
        )
        return true
    }

    fun findCompleted(tripId: TripId): Trip? =
        mutableState.value.completedTrips.firstOrNull {
            it.id == tripId
        }

    /**
     * Progress for an existing trip.
     *
     * A completed record always has progress 1, without restarting
     * a simulation. A missing/deleted ID returns null.
     */
    fun progressFor(tripId: TripId): Float? {
        val current = mutableState.value
        val active = current.activeTrip

        if (active != null && active.trip.id == tripId) {
            return active.routeProgress ?: (active.elapsedMillis.toFloat() /
                    TRIP_SIMULATION_DURATION_MILLIS.toFloat())
        }

        return if (current.completedTrips.any { it.id == tripId }) {
            1f
        } else {
            null
        }
    }

    /**
     * Starts one Generated trip at zero elapsed active time and stores it
     * as Active, the Start Trip transition of TripStatus.
     *
     * Another start cannot replace the existing active trip.
     */
    fun start(trip: Trip): TripActionResult = startTrip(trip, null)

    /** Starts a separately routed return without changing its completed outbound record.
     * The pending outbound review is deferred atomically only after the return is validated.
     * @param trip Fresh generated route with a return relationship and the exact stored origin as its target.
     * @param outboundTripId Completed trip whose original start is being revisited.
     */
    fun startReturn(trip: Trip, outboundTripId: TripId): TripActionResult = startTrip(trip, outboundTripId)

    /** An exploration has its own active UI until arrival, then finishes like any other trip. */
    internal fun recordCompletedExploration(trip: Trip): TripActionResult = startTrip(trip, null, arrived = true)

    private fun startTrip(trip: Trip, outboundTripId: TripId?, arrived: Boolean = false): TripActionResult {
        val current = mutableState.value

        if (outboundTripId != null) {
            val outbound = current.completedTrips.firstOrNull { it.id == outboundTripId }
                ?: return TripActionResult.MissingTrip(outboundTripId)
            if (trip.journey?.kind != com.example.rnd_transit_mtl.model.trip.TripJourneyKind.Return ||
                trip.journey.outboundTripId != outboundTripId || trip.destination != outbound.origin) {
                return TripActionResult.InvalidInput("Return destination must be the saved original start.")
            }
        }

        current.activeTrip?.let {
            return TripActionResult.ActiveTripExists(it.trip.id)
        }

        if (current.pendingReviewTripId != null && current.pendingReviewTripId != outboundTripId) {
            return TripActionResult.InvalidInput(
                "Handle the pending trip review before starting another trip."
            )
        }
        if (current.completedTrips.any { it.id == trip.id } ||
            current.cancelledTrips.any { it.id == trip.id }
        ) {
            return TripActionResult.InvalidInput(
                "A saved trip already uses this ID."
            )
        }
        if (!trip.status.canMoveTo(TripStatus.Active) || trip.review != null) {
            return TripActionResult.InvalidInput(
                "Only a generated trip can be started."
            )
        }

        val ownedTrip = try {
            detachedTrip(trip.copy(status = TripStatus.Active))
        } catch (invalid: IllegalArgumentException) {
            return TripActionResult.InvalidInput(
                invalid.message ?: "Invalid trip record."
            )
        }

        val active = ActiveTripState(ownedTrip, elapsedMillis = 0L)
        if (arrived) return commitCompletion(current, active)

        mutableState.value = current.copy(
            activeTrip = active,
            pendingReviewTripId = if (outboundTripId != null) null else current.pendingReviewTripId
        )
        return TripActionResult.Applied
    }

    /**
     * Receives total accumulated active time, not a per-frame delta.
     *
     * Negative or regressing time is rejected. Values above the demo
     * duration are clamped. Reaching 10000 milliseconds immediately
     * records completion in one snapshot update.
     *
     * Pausing means that the caller stops sending updates. Resuming
     * continues from elapsedMillis without counting the paused interval.
     */
    fun updateElapsed(
        tripId: TripId,
        elapsedMillis: Long
    ): TripActionResult {
        if (elapsedMillis < 0L) {
            return TripActionResult.InvalidInput(
                "Elapsed active time must not be negative."
            )
        }

        val current = mutableState.value

        if (current.completedTrips.any { it.id == tripId }) {
            return TripActionResult.AlreadyCompleted
        }

        val active = current.activeTrip
        if (active == null || active.trip.id != tripId) {
            return TripActionResult.MissingTrip(tripId)
        }
        if (elapsedMillis < active.elapsedMillis) {
            return TripActionResult.InvalidInput(
                "Elapsed active time cannot move backwards."
            )
        }

        val boundedElapsed = elapsedMillis.coerceAtMost(
            TRIP_SIMULATION_DURATION_MILLIS
        )

        if (boundedElapsed == TRIP_SIMULATION_DURATION_MILLIS) {
            return commitCompletion(current, active)
        }

        if (boundedElapsed != active.elapsedMillis || active.routeProgress != null) {
            mutableState.value = current.copy(
                activeTrip = active.copy(
                    elapsedMillis = boundedElapsed,
                    routeProgress = null,
                )
            )
        }

        return TripActionResult.Applied
    }

    /**
     * Saves an actual GPS distance fraction without advancing the debug clock.
     * Only the location coordinator supplies fresh, accurate, on-route readings.
     * @param tripId Accepted active-trip identity.
     * @param progress Distance fraction in 0..1; reaching 1 completes the trip once.
     */
    fun updateRouteProgress(tripId: TripId, progress: Float): TripActionResult {
        if (!progress.isFinite() || progress !in 0f..1f) return TripActionResult.InvalidInput("Invalid route progress.")
        val current = mutableState.value
        if (current.completedTrips.any { it.id == tripId }) return TripActionResult.AlreadyCompleted
        val active = current.activeTrip?.takeIf { it.trip.id == tripId } ?: return TripActionResult.MissingTrip(tripId)
        if (progress == 1f) return commitCompletion(current, active)
        mutableState.value = current.copy(activeTrip = active.copy(routeProgress = progress))
        return TripActionResult.Applied
    }

    /**
     * Links the host's active trip to the group trip it was just shared as, so its
     * History row points to the shared route. A trip is linked at most once.
     *
     * @param tripId The active trip that was shared.
     * @param groupTripId The shared group trip the server created for it.
     */
    fun attachGroupTrip(tripId: TripId, groupTripId: GroupTripId): TripActionResult {
        val current = mutableState.value
        val active = current.activeTrip?.takeIf { it.trip.id == tripId }
            ?: return TripActionResult.MissingTrip(tripId)
        if (active.trip.groupTripId != null) {
            return TripActionResult.InvalidInput("This trip is already shared with a group.")
        }
        val linked = try {
            active.trip.copy(groupTripId = groupTripId)
        } catch (invalid: IllegalArgumentException) {
            return TripActionResult.InvalidInput(invalid.message ?: "This trip can't be shared.")
        }
        mutableState.value = current.copy(activeTrip = active.copy(trip = linked))
        return TripActionResult.Applied
    }

    /**
     * Completes a trip only after its full active-time duration.
     *
     * updateElapsed() normally performs this transition automatically.
     * This operation also supports an explicit completion check.
     * Repeated completion cannot append a second record.
     */
    fun complete(tripId: TripId): TripActionResult {
        val current = mutableState.value

        if (current.completedTrips.any { it.id == tripId }) {
            return TripActionResult.AlreadyCompleted
        }

        val active = current.activeTrip
        if (active == null || active.trip.id != tripId) {
            return TripActionResult.MissingTrip(tripId)
        }
        if (active.elapsedMillis < TRIP_SIMULATION_DURATION_MILLIS) {
            return TripActionResult.InvalidInput(
                "The trip has not reached 10000 milliseconds of active time."
            )
        }

        return commitCompletion(current, active)
    }

    /**
     * Cancels only an unfinished active trip.
     *
     * Cancellation never adds to completedTrips. With keepInHistory the
     * trip is stored in cancelledTrips as Cancelled with its cancellation
     * time; otherwise it is discarded.
     *
     * @param tripId Active trip to cancel.
     * @param keepInHistory Whether the user chose to save the cancelled trip.
     */
    fun cancel(tripId: TripId, keepInHistory: Boolean = false): TripActionResult {
        val current = mutableState.value

        if (current.completedTrips.any { it.id == tripId }) {
            return TripActionResult.AlreadyCompleted
        }

        val active = current.activeTrip
        if (active == null || active.trip.id != tripId) {
            return TripActionResult.MissingTrip(tripId)
        }

        mutableState.value = if (keepInHistory) {
            val cancelledTrip = active.trip.copy(
                status = TripStatus.Cancelled,
                // Wall-clock adjustments must not place cancellation before creation.
                cancelledAt = nowEpochMillis().coerceAtLeast(active.trip.createdAt)
            )
            current.copy(
                activeTrip = null,
                cancelledTrips = current.cancelledTrips + cancelledTrip,
                pendingFinalTripIds = if (queueFinalTrips) current.pendingFinalTripIds + tripId
                    else current.pendingFinalTripIds
            )
        } else {
            current.copy(activeTrip = null)
        }
        if (keepInHistory) onPendingFinalTripsChanged?.invoke(pendingFinalTrips())
        return TripActionResult.Applied
    }

    /**
     * Initializes a draft only when one does not already exist.
     *
     * Opening an existing draft preserves its unsaved edits.
     * Otherwise, editing starts from the saved review or empty ratings.
     */
    fun beginReview(tripId: TripId): TripActionResult {
        val current = mutableState.value
        val trip = current.completedTrips.firstOrNull {
            it.id == tripId
        } ?: return TripActionResult.MissingTrip(tripId)

        if (tripId in current.reviewDrafts) {
            return TripActionResult.Applied
        }

        val savedReview = trip.review
        val draft = if (savedReview == null) {
            ReviewDraft()
        } else {
            ReviewDraft(
                overall = savedReview.overall,
                quality = savedReview.quality,
                interesting = savedReview.interesting,
                `fun` = savedReview.`fun`,
                comment = savedReview.comment,
                imageUrl = savedReview.imageUrl
            )
        }

        mutableState.value = current.copy(
            reviewDrafts = current.reviewDrafts + (tripId to draft)
        )
        onReviewDraftsChanged?.invoke()
        return TripActionResult.Applied
    }

    fun updateReviewDraft(
        tripId: TripId,
        draft: ReviewDraft
    ): TripActionResult {
        val current = mutableState.value

        if (current.completedTrips.none { it.id == tripId }) {
            return TripActionResult.MissingTrip(tripId)
        }

        mutableState.value = current.copy(
            reviewDrafts = current.reviewDrafts + (tripId to draft)
        )
        onReviewDraftsChanged?.invoke()
        return TripActionResult.Applied
    }

    /**
     * Saves the stored draft using the agreed one-argument operation.
     *
     * Missing overall feedback leaves the draft and saved review intact.
     */
    fun saveReview(tripId: TripId): TripActionResult =
        prepareReview(tripId) { saveReview(tripId, it) }

    internal fun prepareReview(
        tripId: TripId,
        onValid: (TripReview) -> TripActionResult
    ): TripActionResult {
        val current = mutableState.value

        if (current.completedTrips.none { it.id == tripId }) {
            return TripActionResult.MissingTrip(tripId)
        }

        val draft = current.reviewDrafts[tripId]
            ?: return TripActionResult.InvalidInput(
                "Open a review before saving it."
            )

        val overall = draft.overall
            ?: return TripActionResult.InvalidInput(
                "Select an overall rating before saving."
            )

        val imageUrl = draft.imageUrl.trim()
        if (imageUrl.isNotEmpty() && !Trip.isSupportedImageUrl(imageUrl)) {
            return TripActionResult.InvalidInput(
                "Enter a valid HTTPS image link, or leave it empty."
            )
        }

        val review = TripReview(
            overall = overall,
            quality = draft.quality,
            interesting = draft.interesting,
            `fun` = draft.`fun`,
            comment = draft.comment.trim(),
            imageUrl = imageUrl
        )

        return onValid(review)
    }

    /**
     * Saves/replaces supplied valid feedback on the same Trip ID.
     *
     * This overload supports callers that already have a TripReview.
     * It cannot recreate a removed trip.
     */
    fun saveReview(
        tripId: TripId,
        review: TripReview
    ): TripActionResult {
        val current = mutableState.value

        if (current.completedTrips.none { it.id == tripId }) {
            return TripActionResult.MissingTrip(tripId)
        }

        mutableState.value = current.copy(
            completedTrips = current.completedTrips.map { trip ->
                if (trip.id == tripId) {
                    trip.copy(
                        review = review.copy(
                            comment = review.comment.trim()
                        )
                    )
                } else {
                    trip
                }
            },
            pendingReviewTripId = current.pendingReviewTripId
                .takeUnless { it == tripId },
            reviewDrafts = current.reviewDrafts - tripId
        )

        onReviewDraftsChanged?.invoke()
        return TripActionResult.Applied
    }

    /**
     * Discards unsaved feedback while preserving the completed Trip.
     *
     * On an initial review, review remains null. When skipping edits,
     * any previously saved review remains unchanged.
     */
    fun skipReview(tripId: TripId): TripActionResult {
        val current = mutableState.value

        if (current.completedTrips.none { it.id == tripId }) {
            return TripActionResult.MissingTrip(tripId)
        }

        mutableState.value = current.copy(
            pendingReviewTripId = current.pendingReviewTripId
                .takeUnless { it == tripId },
            reviewDrafts = current.reviewDrafts - tripId
        )

        onReviewDraftsChanged?.invoke()
        return TripActionResult.Applied
    }

    /**
     * Removes a completed record and all associated transient state.
     */
    /**
     * Removes a completed or kept cancelled trip from History.
     *
     * @param tripId Trip shown in History.
     */
    fun removeFromHistory(tripId: TripId): TripActionResult {
        val current = mutableState.value
        if (current.cancelledTrips.none { it.id == tripId }) {
            return removeCompleted(tripId)
        }

        mutableState.value = current.copy(
            cancelledTrips = current.cancelledTrips.filterNot { it.id == tripId },
            pendingFinalTripIds = current.pendingFinalTripIds - tripId
        )
        onPendingFinalTripsChanged?.invoke(pendingFinalTrips())
        return TripActionResult.Applied
    }

    fun removeCompleted(tripId: TripId): TripActionResult {
        val current = mutableState.value

        if (current.completedTrips.none { it.id == tripId }) {
            return TripActionResult.MissingTrip(tripId)
        }

        mutableState.value = current.copy(
            completedTrips = current.completedTrips.filterNot {
                it.id == tripId
            },
            pendingReviewTripId = current.pendingReviewTripId
                .takeUnless { it == tripId },
            reviewDrafts = current.reviewDrafts - tripId,
            pendingFinalTripIds = current.pendingFinalTripIds - tripId
        )

        liveCompletions.remove(tripId)
        onPendingFinalTripsChanged?.invoke(pendingFinalTrips())

        return TripActionResult.Applied
    }

    /**
     * Acknowledges that navigation has handled this automatic review.
     *
     * Call after the matching review destination exists. A repeated
     * acknowledgement succeeds without changing anything. An
     * acknowledgement for another pending trip is rejected.
     */
    fun acknowledgeReviewNavigation(
        tripId: TripId
    ): TripActionResult {
        val current = mutableState.value

        if (current.completedTrips.none { it.id == tripId }) {
            return TripActionResult.MissingTrip(tripId)
        }

        val pendingId = current.pendingReviewTripId
        if (pendingId == null) {
            return TripActionResult.Applied
        }
        if (pendingId != tripId) {
            return TripActionResult.InvalidInput(
                "This trip does not match the pending review."
            )
        }

        mutableState.value = current.copy(
            pendingReviewTripId = null
        )
        return TripActionResult.Applied
    }

    /**
     * Returns a detached data snapshot for restoration or inspection.
     * Jobs, callbacks, UI components, and clock functions are excluded.
     */
    fun snapshot(): TripsState =
        detachedSnapshot(mutableState.value)

    fun toSavedStateJson(): String =
        savedStateJson.encodeToString(
            TripsState.serializer(),
            snapshot()
        )

    private fun commitCompletion(
        current: TripsState,
        active: ActiveTripState
    ): TripActionResult {
        if (current.completedTrips.any {
                it.id == active.trip.id
            }
        ) {
            return TripActionResult.AlreadyCompleted
        }

        /*
         * Wall-clock adjustments must not create a completion timestamp
         * earlier than creation. Active duration is measured separately.
         */
        val completedAt = nowEpochMillis().coerceAtLeast(
            active.trip.createdAt
        )
        val completedTrip = active.trip.copy(
            status = TripStatus.Completed,
            completedAt = completedAt,
            review = null
        )

        /*
         * One observable assignment publishes the complete transition:
         * final record added, active state cleared, pending review set.
         */
        val updatedProgress = current.guestAchievements?.record(completedTrip)
        if (queueFinalTrips) liveCompletions.add(completedTrip.id)
        mutableState.value = current.copy(
            activeTrip = null,
            completedTrips = current.completedTrips + completedTrip,
            guestAchievements = updatedProgress,
            pendingReviewTripId = completedTrip.id,
            pendingFinalTripIds = if (queueFinalTrips) current.pendingFinalTripIds + completedTrip.id
                else current.pendingFinalTripIds
        )

        onPendingFinalTripsChanged?.invoke(pendingFinalTrips())
        onGuestAchievementsEarned?.let { notify ->
            val earned = updatedProgress?.earnedBadges().orEmpty() - current.guestAchievements?.earnedBadges().orEmpty()
            if (earned.isNotEmpty()) notify(earned)
        }
        return TripActionResult.Applied
    }

    companion object {
        private const val SCHEMA_VERSION_KEY = "schemaVersion"

        private val savedStateJson = Json {
            encodeDefaults = true
            ignoreUnknownKeys = false
        }

        /**
         * Saves the latest store snapshot as a platform-saveable String.
         *
         * A failed/unsupported restoration returns null, allowing
         * rememberSaveable to initialize a fresh empty store.
         */
        val Saver: ComposeSaver<TripsStore, String> = ComposeSaver(
            save = { store -> store.toSavedStateJson() },
            restore = { encoded -> fromSavedStateJson(encoded) }
        )

        /**
         * Explicit restoration entry point for the Saver and manual checks.
         *
         * Decoding invokes record and snapshot validation. Malformed JSON,
         * invalid records, or an unsupported schema return null. A schema 1
         * snapshot from an earlier build is migrated, keeping its trips.
         *
         * A defensive boundary case at exactly 10000 milliseconds is
         * completed immediately. Ordinary saves never expose that
         * intermediate state because completion is committed atomically.
         */
        fun fromSavedStateJson(
            encoded: String,
            nowEpochMillis: () -> Long = {
                Clock.System.now().toEpochMilliseconds()
            }
        ): TripsStore? {
            val decoded = try {
                val savedVersion = savedStateJson.parseToJsonElement(encoded)
                    .jsonObject[SCHEMA_VERSION_KEY]?.jsonPrimitive?.intOrNull
                if (savedVersion == 1) {
                    savedStateJson.decodeFromString(TripsStateV1.serializer(), encoded).migrate()
                } else {
                    savedStateJson.decodeFromString(
                        TripsState.serializer(),
                        encoded
                    )
                }
            } catch (_: SerializationException) {
                return null
            } catch (_: IllegalArgumentException) {
                return null
            }

            val restored = TripsStore(
                initialState = decoded,
                nowEpochMillis = nowEpochMillis
            )

            decoded.activeTrip?.let { active ->
                if (active.elapsedMillis ==
                    TRIP_SIMULATION_DURATION_MILLIS
                ) {
                    restored.complete(active.trip.id)
                }
            }

            return restored
        }

        private fun detachedTrip(trip: Trip): Trip =
            trip.copy(
                legs = trip.legs.toList(),
                selectedTransports = trip.selectedTransports.toList(),
                selectedRoutes = trip.selectedRoutes.toList()
            )

        private fun detachedSnapshot(source: TripsState): TripsState =
            source.copy(
                activeTrip = source.activeTrip?.let {
                    it.copy(trip = detachedTrip(it.trip))
                },
                completedTrips = source.completedTrips.map {
                    detachedTrip(it)
                },
                cancelledTrips = source.cancelledTrips.map {
                    detachedTrip(it)
                },
                reviewDrafts = source.reviewDrafts.toMap()
            )
    }
}
