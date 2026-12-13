package com.example.rnd_transit_mtl

import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.lifecycle.*
import com.example.rnd_transit_mtl.View.main.Trip33Sample
import com.example.rnd_transit_mtl.data.assets.toSampleMapPlace
import com.example.rnd_transit_mtl.data.generation.BackendGenerationRequest
import com.example.rnd_transit_mtl.data.generation.BackendTripGenerator
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.ids.ZoneId
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.model.trip.TripPoint
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.state.trip.*
import kotlin.test.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

/** Checks routing, layout and trip continuity across browser views. */
@OptIn(ExperimentalComposeUiApi::class)
class WebPlannerFlowTest : BrowserFlowFixture() {
    @Test fun browserMapPinReachesTheSharedRoutingBackend() = runBlocking(Dispatchers.Main) {
        val pin = TripPoint("Selected map pin", 0.42f, 0.58f)
        val request = CompletableDeferred<BackendGenerationRequest>()
        val backend = BackendTripGenerator(post = { body, _ ->
            request.complete(Json.decodeFromString<BackendGenerationRequest>(body))
            """{"status":"no_trip"}"""
        })
        Host(Trip33Sample.Normal, backend = backend).use { host ->
            host.render()
            host.planner.setOrigin(pin)
            host.render()
            host.click("Generate trip")
            host.await("No trip fits these choices")
            assertTrue(request.isCompleted)
            assertEquals(pin.toSampleMapPlace(), request.await().origin)
            assertNull(host.store.activeTrip)
        }
    }

    @Test fun failedSearchKeepsTheStreetMapAtTheConfirmedOrigin() = runBlocking(Dispatchers.Main) {
        val origin = Place("Confirmed pin", GeoPoint(45.50, -73.60))
        val backend = BackendTripGenerator(post = { _, _ -> """{"status":"no_trip"}""" })
        Host(Trip33Sample.Normal, liveMap = true, backend = backend).use { host ->
            host.render()
            host.planner.setOrigin(origin)
            host.render()
            host.click("Generate trip")
            host.await("No trip fits these choices")
            assertFalse(host.has("© OpenStreetMap contributors · Sample map"))
            assertEquals(origin.point, host.mapData.pin)
            assertTrue(host.mapData.browsing && host.mapData.interactive && host.mapData.sharedTripFlow)
            host.await("Measured error panel") { host.mapData.cameraInsetsReady && host.mapData.bottomInset.value > 0 }
            assertNull(host.mapData.trip)
        }
    }

    @Test fun compassSetupAndCurrentTripFollowTheTripLifecycle() = runBlocking(Dispatchers.Main) {
        Host(Trip33Sample.Normal, width = 650).use { host ->
            host.render()
            host.click("Menu")
            host.render()
            assertFalse(host.has("Current trip"))
            host.click("Compass")
            host.await("Ready to explore?")
            assertTrue(host.has("30 min · Walk · From your trip preferences"))
            assertNull(host.store.activeTrip)
            host.click("GO")
            host.await("Mystery destination")
            assertTrue(host.has(assertNotNull(host.store.activeTrip).title))
            host.click("Menu")
            host.await("Current trip")
            host.click("Current trip")
            host.render()
            assertTrue(host.navigator.current is CurrentTripScreenKey)
        }
    }

    @Test fun webTransportZonesRemainIndependentAcrossMenus() = runBlocking(Dispatchers.Main) {
        Host(Trip33Sample.Normal).use { host ->
            host.render()
            host.click("Bus")
            host.await("Bus zones")
            host.activate("Zone B")
            host.render()
            host.activate("Done")
            host.render(24)
            host.render()
            host.click("Metro")
            host.await("Metro zones")
            host.activate("Zone C")
            host.render()
            val draft = host.planner.uiState.value
            assertEquals(listOf(ZoneId("B")), draft.zonesForTransport(TransportId("bus")))
            assertEquals(listOf(ZoneId("C")), draft.zonesForTransport(TransportId("metro")))
        }
    }

    @Test fun compassGeneratesOnceAndMapSwitchesKeepIdentityAndProgress() = runBlocking(Dispatchers.Main) {
        Host(Trip33Sample.Normal).use { host ->
            host.render()
            host.planner.setMinutes(37)
            host.render()
            host.click("Compass")
            host.await("Ready to explore?")
            host.click("GO")
            host.await("Mystery destination")
            assertEquals(CompassScreenKey, host.navigator.current)
            val trip = assertNotNull(host.store.activeTrip)
            assertTrue(host.has(trip.title))
            assertEquals(37,trip.plannedMinutes)
            assertEquals(TripActionResult.Applied,host.store.updateRouteProgress(trip.id,0.3f))
            assertTrue(host.navigation.openCurrentTrip(trip))
            assertEquals(trip.id,(host.navigator.current as CurrentTripScreenKey).trip.id)
            host.navigator.open(CompassScreenKey)
            assertEquals(trip,host.store.activeTrip)
            assertTrue(host.navigation.openCurrentTrip(trip))
            assertEquals(0.3f,host.store.state.value.activeTrip?.routeProgress)
            assertEquals(trip,host.store.activeTrip)
            assertTrue(host.store.completedTrips.isEmpty())
        }
    }
    @Test fun compassSearchShowsSharedLoadingAndCancelsWithoutOpeningMap() = runBlocking(Dispatchers.Main) {
        val request = CompletableDeferred<BackendGenerationRequest>()
        val cancelled = CompletableDeferred<Unit>()
        val backend = BackendTripGenerator(post = { body, _ ->
            request.complete(Json.decodeFromString<BackendGenerationRequest>(body))
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                cancelled.complete(Unit)
            }
        })
        val origin = Place("Confirmed pin", GeoPoint(45.50, -73.60))
        Host(Trip33Sample.Normal, liveMap = true, backend = backend).use { host ->
            host.render()
            host.planner.setOrigin(origin)
            host.planner.setMinutes(37)
            host.render()
            host.click("Compass")
            host.await("Ready to explore?")
            host.click("GO")
            host.await("Looking around...")
            assertTrue(host.has("Compass · Generating a trip"))
            assertEquals(CompassScreenKey, host.navigator.current)
            assertNull(host.store.activeTrip)
            assertEquals(origin, request.await().origin)
            assertEquals(37, request.await().plannedMinutes)
            host.click("Cancel search")
            host.await("Ready to explore?")
            assertTrue(cancelled.isCompleted)
            assertEquals(CompassScreenKey, host.navigator.current)
        }
    }

    @Test fun desktopSharedOpensGroupControlsAtDifferentDensities() = runBlocking(Dispatchers.Main) {
        for (scale in listOf(1f, 1.25f, 2f)) {
            Host(Trip33Sample.Normal, density = scale).use { host ->
                host.render()
                host.click("Shared")
                host.await("Sign in to create a group")
                assertEquals(TogetherScreenKey, host.navigator.current)
                host.click("Set Shared choices")
                host.await("Generate trip")
                host.click("Shared")
                host.await("Join with a code")
                host.click("Join with a code")
                host.render()
                assertTrue(host.navigator.current is AuthScreenKey)
            }
        }
    }

    @Test fun compactBrowserKeepsMapInMenuAndOnePlannerGo() = runBlocking(Dispatchers.Main) {
        Host(Trip33Sample.Normal, width = 480).use { host ->
            host.render()
            host.click("Shared")
            host.await("Join with a code")
            assertFalse(host.has("GO"))
            assertFalse(host.has("Map"))

            host.click("Menu")
            host.render()
            host.click("Map")
            host.await("Generate trip")
            assertEquals(MainScreenKey, host.navigator.current)
            assertEquals(1, host.count("GO"))
        }
    }

    @Test fun compassFailureKeepsPlannerChoicesAndNoActiveTrip() = runBlocking(Dispatchers.Main) {
        Host(Trip33Sample.NoRoute).use { host ->
            host.render(); host.planner.setMinutes(45); host.render()
            val choices = host.planner.uiState.value
            host.click("Compass")
            host.await("Ready to explore?")
            host.click("GO")
            host.await("No trip fits these choices. Try more time or different transport.")
            assertNull(host.store.activeTrip)
            assertEquals(choices, host.planner.uiState.value)
            assertEquals(CompassScreenKey, host.navigator.current)
            assertEquals(1, host.count("GO"))
            host.click("Map")
            host.render()
            assertEquals(MainScreenKey, host.navigator.current)
            assertEquals(1, host.count("GO"))
            assertEquals(choices,host.planner.uiState.value)
        }
    }
}
