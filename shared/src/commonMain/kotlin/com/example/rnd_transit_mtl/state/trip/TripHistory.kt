package com.example.rnd_transit_mtl.state.trip

import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.review.TripReview
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.state.review.ReviewDraft

/** Owns history and review transitions on the store's single observable snapshot.
 * Persistence callbacks run only after the new snapshot is published.
 */
internal class TripHistory(
    private val mutableState: androidx.compose.runtime.MutableState<TripsState>,
    private val liveCompletions: MutableSet<TripId>,
    private val pendingChanged: () -> Unit,
    private val draftsChanged: () -> Unit,
) {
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
        progress: GuestAchievementProgress = mutableState.value.guestAchievements ?: GuestAchievementProgress(),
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
            pendingChanged()
        }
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
        draftsChanged()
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
        draftsChanged()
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

        draftsChanged()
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

        draftsChanged()
        return TripActionResult.Applied
    }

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
        pendingChanged()
        return TripActionResult.Applied
    }

    /**
     * Removes a completed record and all associated transient state.
     */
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
        pendingChanged()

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

    fun findInHistory(tripId: TripId): Trip? =
        mutableState.value.completedTrips.firstOrNull { it.id == tripId }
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
}
