/*
 * Main author(s): Artiom (71%), Caio (29%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.history.previews
import com.example.rnd_transit_mtl.model.ids.RouteId
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.ids.TripId

import com.example.rnd_transit_mtl.data.assets.toSampleMapPlace
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.model.trip.RouteLeg
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.model.trip.TripPoint
import com.example.rnd_transit_mtl.model.review.TripReview
import com.example.rnd_transit_mtl.model.trip.TripRouteSnapshot
import com.example.rnd_transit_mtl.model.trip.TripTransportSnapshot
import com.example.rnd_transit_mtl.state.trip.TripsState
import com.example.rnd_transit_mtl.state.trip.TripsStore
import kotlinx.serialization.json.Json
import kotlin.time.Instant

private val previewCreatedAt =
    Instant.parse("2026-10-04T14:00:00Z").toEpochMilliseconds()

/** One straight walking leg, as the generator creates before routing exists. */
private fun previewWalkingLeg(from: Place, to: Place, plannedMinutes: Int): List<RouteLeg> = listOf(
    RouteLeg.straightLine(TransportId("preview-walking"), from.point, to.point, plannedMinutes * 60L)
)

private val parkEntrance = TripPoint("Park entrance", 0.20f, 0.30f).toSampleMapPlace()
private val riversideStop = TripPoint("Riverside stop", 0.80f, 0.70f).toSampleMapPlace()
private val morningStart = TripPoint("Morning start", 0.25f, 0.65f).toSampleMapPlace()
private val morningDestination = TripPoint("Morning destination", 0.75f, 0.25f).toSampleMapPlace()

internal val reviewedHistoryPreviewTrip = Trip(
    id = TripId("preview-sunday-discovery"),
    status = TripStatus.Completed,
    title = "Sunday discovery walk",
    description = "A relaxed trip combining a short bus ride " +
        "with a walk between two points on the bundled mock map.",
    imageUrl = "https://example.com/sunday-reference.jpg",
    origin = parkEntrance,
    destination = riversideStop,
    legs = previewWalkingLeg(parkEntrance, riversideStop, plannedMinutes = 30),
    plannedMinutes = 30,
    selectedTransports = listOf(
        TripTransportSnapshot(
            id = TransportId("preview-walking"),
            label = "Walking",
            usesRoutes = false
        ),
        TripTransportSnapshot(
            id = TransportId("preview-bus"),
            label = "Bus",
            usesRoutes = true
        )
    ),
    selectedRoutes = listOf(
        TripRouteSnapshot(
            id = RouteId("preview-bus-route"),
            transportTypeId = TransportId("preview-bus"),
            label = "Demo route 24"
        )
    ),
    attractionIntensity = 65f,
    createdAt = previewCreatedAt,
    completedAt = previewCreatedAt + 10_000L,
    review = TripReview(
        overall = 4,
        quality = 4,
        interesting = 5,
        `fun` = 4,
        imageUrl = "https://example.com/review-photo.jpg",
        comment = "Nice route and interesting places. " +
            "The relaxed pace made it easy to enjoy the trip."
    )
)

internal val unreviewedHistoryPreviewTrip =
    reviewedHistoryPreviewTrip.copy(
        id = TripId("preview-morning-trip"),
        title = "Morning transit trip",
        description = "A completed mock trip whose review was skipped.",
        imageUrl = "https://example.com/morning-reference.jpg",
        origin = morningStart,
        destination = morningDestination,
        legs = previewWalkingLeg(morningStart, morningDestination, plannedMinutes = 20),
        plannedMinutes = 20,
        createdAt = previewCreatedAt - 3_600_000L,
        completedAt = previewCreatedAt - 3_590_000L,
        review = null
    )

internal val partialReviewHistoryPreviewTrip =
    reviewedHistoryPreviewTrip.copy(
        id = TripId("preview-afternoon-loop"),
        title = "Afternoon discovery",
        description = "A completed trip with optional categories left unrated.",
        imageUrl = "https://example.com/afternoon-reference.jpg",
        plannedMinutes = 45,
        legs = previewWalkingLeg(parkEntrance, riversideStop, plannedMinutes = 45),
        createdAt = previewCreatedAt - 1_800_000L,
        completedAt = previewCreatedAt - 1_790_000L,
        review = TripReview(
            overall = 3,
            interesting = 4
        )
    )

/**
 * Deliberately unsorted to exercise History's presentation ordering.
 * These values do not populate the real application store.
 */
internal val historyPreviewTrips = listOf(
    unreviewedHistoryPreviewTrip,
    reviewedHistoryPreviewTrip,
    partialReviewHistoryPreviewTrip
)

internal fun createHistoryPreviewStore(
    trips: List<Trip> = historyPreviewTrips
): TripsStore {
    val encoded = Json.encodeToString(
        TripsState.serializer(),
        TripsState(completedTrips = trips)
    )

    return checkNotNull(
        TripsStore.fromSavedStateJson(
            encoded = encoded,
            nowEpochMillis = { previewCreatedAt + 20_000L }
        )
    )
}
