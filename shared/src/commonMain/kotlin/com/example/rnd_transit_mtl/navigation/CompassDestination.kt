package com.example.rnd_transit_mtl.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.example.rnd_transit_mtl.View.compass.ActiveCompassScreen
import com.example.rnd_transit_mtl.View.compass.CompassFeedbackHost
import com.example.rnd_transit_mtl.View.compass.CompassScreen
import com.example.rnd_transit_mtl.View.main.MainPlannerSession
import com.example.rnd_transit_mtl.View.main.TransitOpeningScreen
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.model.transport.TransportRoute
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore

/** Resolve the current trip before consuming a launch request. A pending review takes priority. */
@Composable
internal fun CompassDestination(
    navigator: Navigator,
    navigation: TripNavigation,
    plannerSession: MainPlannerSession,
    transportTypes: List<TransportType>?,
    transportRoutes: List<TransportRoute>?,
    consumeRandomTripRequest: () -> (() -> Unit)?,
) {
    val trips by LocalTripsStore.current.state
    val active = trips.activeTrip
    val completedId = trips.pendingReviewTripId
    val desktopLayout = LocalBrowserLayout.current
    val previousReview = navigator.findLast { it is TripReviewScreenKey } as? TripReviewScreenKey
    CompassFeedbackHost(
        activeTripId = active?.trip?.id,
        completedTripId = completedId,
        visible = navigator.current == CompassScreenKey,
    ) {
        if (desktopLayout && (active != null || completedId != null || previousReview != null)) {
            val returnToReview: (() -> Unit)? = when {
                completedId != null -> { { navigation.recoverPendingReview() } }
                previousReview != null -> { { navigator.open(previousReview) } }
                else -> null
            }
            com.example.rnd_transit_mtl.View.compass.WebCompassScreen(
                trip = trips.activeTrip?.trip,
                onReview = returnToReview,
                onOpenMap = { navigation.returnToPlanner(preserveReviewDraft = true) },
            )
        } else if (active != null) {
            ActiveCompassScreen(
                active = active,
                isDestinationActive = navigator.current == CompassScreenKey,
                onOpenMap = {
                    if (navigator.current == CompassScreenKey) navigation.openCurrentTrip(active.trip)
                },
            )
        } else if (completedId == null && transportTypes != null && transportRoutes != null) {
            TransitOpeningScreen(
                transportTypes = transportTypes,
                transportRoutes = transportRoutes,
                plannerSession = plannerSession,
                isDestinationActive = navigator.current == CompassScreenKey,
                consumeRandomTripRequest = consumeRandomTripRequest(),
                onReturnToMap = {
                    if (navigator.current == CompassScreenKey) {
                        navigation.returnToPlanner(preserveReviewDraft = desktopLayout)
                    }
                },
            )
        } else CompassScreen(
            completedTripAvailable = completedId != null,
            onOpenMap = {
                if (navigator.current == CompassScreenKey) {
                    if (completedId == null) navigation.returnToPlanner()
                    else navigation.openCompletedTrip(completedId)
                }
            },
        )
    }
}
