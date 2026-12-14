/*
 * Main author(s): Artiom (95%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.ids.TripId
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripPoint
import com.example.rnd_transit_mtl.model.review.TripReview
import com.example.rnd_transit_mtl.model.review.TripReviewMode
import com.example.rnd_transit_mtl.model.trip.TripTransportSnapshot
import com.example.rnd_transit_mtl.state.review.ReviewDraft
import com.example.rnd_transit_mtl.state.trip.TripActionResult
import com.example.rnd_transit_mtl.state.trip.TripsStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.example.rnd_transit_mtl.navigation.CurrentTripScreenKey
import com.example.rnd_transit_mtl.navigation.HistoryScreenKey
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.Navigator
import com.example.rnd_transit_mtl.navigation.ProfileScreenKey
import com.example.rnd_transit_mtl.navigation.ReviewOrigin
import com.example.rnd_transit_mtl.navigation.SettingsScreenKey
import com.example.rnd_transit_mtl.navigation.TripDetailsScreenKey
import com.example.rnd_transit_mtl.navigation.TripNavigation
import com.example.rnd_transit_mtl.navigation.TripReviewScreenKey
import com.example.rnd_transit_mtl.model.trip.TripStatus

class TripNavigationRegressionTest {
    @Test
    fun completionBoundaryBackPreservesThePrecedingPage() {
        val trip = fixtureTrip()
        val store = fixtureStore()
        complete(store, trip)

        val stack = NavBackStack<NavKey>(
            MainScreenKey,
            ProfileScreenKey,
            CurrentTripScreenKey(trip)
        )
        val navigator = Navigator(stack)
        val navigation = TripNavigation(navigator, store)

        assertTrue(navigation.back())

        assertEquals(
            listOf<NavKey>(
                MainScreenKey,
                ProfileScreenKey,
                HistoryScreenKey
            ),
            stack.toList()
        )
        assertEquals(1, store.completedTrips.size)
        assertNull(store.pendingReviewTripId)
        assertNull(store.findCompleted(trip.id)?.review)

        assertTrue(navigation.back())
        assertEquals(ProfileScreenKey, navigator.current)

        assertTrue(navigation.back())
        assertEquals(MainScreenKey, navigator.current)
        assertFalse(navigation.back())
    }

    @Test
    fun headerShortcutClosesInitialReviewBeforeOpeningAnotherSection() {
        val trip = fixtureTrip()
        val store = fixtureStore()
        complete(store, trip)

        val reviewKey = TripReviewScreenKey(
            tripId = trip.id,
            mode = TripReviewMode.INITIAL
        )
        val stack = NavBackStack<NavKey>(MainScreenKey, reviewKey)
        val navigator = Navigator(stack)
        val navigation = TripNavigation(navigator, store)

        assertEquals(TripActionResult.Applied, store.beginReview(trip.id))
        assertEquals(
            TripActionResult.Applied,
            store.updateReviewDraft(
                trip.id,
                ReviewDraft(overall = 3, comment = "Unsaved")
            )
        )

        assertTrue(navigation.openSection(ProfileScreenKey))

        assertEquals(
            listOf<NavKey>(
                MainScreenKey,
                HistoryScreenKey,
                ProfileScreenKey
            ),
            stack.toList()
        )
        assertNull(store.reviewDrafts[trip.id])
        assertNull(store.pendingReviewTripId)
        assertNull(store.findCompleted(trip.id)?.review)

        assertTrue(navigation.back())
        assertEquals(HistoryScreenKey, navigator.current)
        assertTrue(stack.none { it is TripReviewScreenKey })
    }

    @Test
    fun headerShortcutClosesEditingAndPreservesSavedReviewAndOrigin() {
        val trip = fixtureTrip()
        val store = fixtureStore()
        complete(store, trip)

        val savedReview = TripReview(overall = 4, comment = "Saved")
        assertEquals(
            TripActionResult.Applied,
            store.saveReview(trip.id, savedReview)
        )
        assertEquals(TripActionResult.Applied, store.beginReview(trip.id))
        assertEquals(
            TripActionResult.Applied,
            store.updateReviewDraft(
                trip.id,
                ReviewDraft(overall = 1, comment = "Unsaved")
            )
        )

        val detailsKey = TripDetailsScreenKey(trip.id)
        val reviewKey = TripReviewScreenKey(
            tripId = trip.id,
            mode = TripReviewMode.EDIT,
            origin = ReviewOrigin.Details(trip.id)
        )
        val stack = NavBackStack<NavKey>(
            MainScreenKey,
            HistoryScreenKey,
            detailsKey,
            reviewKey
        )
        val navigator = Navigator(stack)
        val navigation = TripNavigation(navigator, store)

        assertTrue(navigation.openSection(SettingsScreenKey))

        assertEquals(
            listOf<NavKey>(
                MainScreenKey,
                HistoryScreenKey,
                detailsKey,
                SettingsScreenKey
            ),
            stack.toList()
        )
        assertEquals(savedReview, store.findCompleted(trip.id)?.review)
        assertNull(store.reviewDrafts[trip.id])

        assertTrue(navigation.back())
        assertEquals(detailsKey, navigator.current)
        assertTrue(stack.none { it is TripReviewScreenKey })
    }

    private fun fixtureStore(): TripsStore =
        TripsStore(nowEpochMillis = { 12_000L })

    private fun complete(store: TripsStore, trip: Trip) {
        assertEquals(TripActionResult.Applied, store.start(trip))
        assertEquals(
            TripActionResult.Applied,
            store.updateElapsed(trip.id, 10_000L)
        )
    }

    private fun fixtureTrip(): Trip = Trip(
        id = TripId("navigation-regression-trip"),
        status = TripStatus.Generated,
        title = "Navigation regression",
        description = "Fixed record for navigation boundary verification.",
        imageUrl = "https://example.com/reference.jpg",
        origin = testOrigin,
        destination = testDestination,
        legs = testLegs(TransportId("walk")),
        plannedMinutes = 30,
        selectedTransports = listOf(
            TripTransportSnapshot(TransportId("walk"), "Walk", false)
        ),
        selectedRoutes = emptyList(),
        attractionIntensity = 65f,
        createdAt = 1_000L
    )
}
