package com.example.rnd_transit_mtl

import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.lifecycle.*
import com.example.rnd_transit_mtl.View.main.Trip33Sample
import com.example.rnd_transit_mtl.data.generation.BackendGenerationRequest
import com.example.rnd_transit_mtl.data.generation.BackendTripGenerator
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.data.location.PlannerLocation
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.state.trip.*
import kotlin.test.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

/** Checks when fresh GPS readings may replace a saved or manually chosen origin. */
@OptIn(ExperimentalComposeUiApi::class)
class PlannerLocationFlowTest : PlannerFlowFixture() {
    @Test
    fun goWaitsForFreshPositionAndRoutesFromItInsteadOfTheEarlierAutomaticOrigin() = runBlocking(Dispatchers.Main) {
        val old = LocationUpdate.Fix(GeoPoint(45.5, -73.6), 5.0)
        val fresh = LocationUpdate.Fix(GeoPoint(45.51, -73.59), 5.0)
        val updates = kotlinx.coroutines.flow.MutableStateFlow<LocationUpdate>(old)
        var requested: ((LocationUpdate.Fix?) -> Unit)? = null
        val location = object : PlannerLocation {
            override val fix = old
            override val automaticOriginUpdates = updates
            override val containsPoint: (GeoPoint) -> Boolean = { true }
            override fun request(onResult: ((LocationUpdate.Fix?) -> Unit)?) { requested = onResult }
        }
        val requests = mutableListOf<BackendGenerationRequest>()
        val backend = BackendTripGenerator(post = { body, _ ->
            requests += Json.decodeFromString<BackendGenerationRequest>(body)
            """{"status":"no_trip"}"""
        })
        Host(Trip33Sample.Normal, liveMap = true, backend = backend, providedLocation = location).use { host ->
            host.render()
            assertEquals(old.point, host.planner.uiState.value.originPlace?.point)
            host.click("GO")
            host.render()
            assertTrue(requests.isEmpty(), "GO must wait for a fresh measurement")
            assertNotNull(requested).invoke(fresh)
            host.await("No trip fits these choices")
            assertEquals(fresh.point, requests.single().origin.point)
            assertFalse(host.planner.uiState.value.originIsManual)
        }
    }

    @Test
    fun repeatedRecenterReplacesManualOriginAndRoutesFromTheCameraTarget() = runBlocking(Dispatchers.Main) {
        val location = RecenterLocation()
        val requests = mutableListOf<BackendGenerationRequest>()
        val allowResponse = kotlinx.coroutines.CompletableDeferred<Unit>()
        val backend = BackendTripGenerator(post = { body, _ ->
            requests += Json.decodeFromString<BackendGenerationRequest>(body)
            allowResponse.await()
            """{"status":"no_trip"}"""
        })
        Host(Trip33Sample.Normal, liveMap = true, backend = backend, providedLocation = location).use { host ->
            host.render()
            host.planner.setOrigin(Place("Manual pin", GeoPoint(45.5, -73.6)))
            host.render()
            for ((index, point) in listOf(GeoPoint(45.51, -73.59), GeoPoint(45.52, -73.58)).withIndex()) {
                host.recenter()
                host.render()
                assertTrue(host.has("Finding your current location…"))
                assertTrue(host.mapData.interactive)
                if (index == 0) {
                    host.click("Round trip")
                    host.render()
                    assertTrue(host.planner.uiState.value.roundTrip)
                    assertTrue(host.has("Finding your current location…"))
                }
                host.click("GO")
                host.render()
                assertTrue(requests.isEmpty(), "GO must not route from the old pin while recenter is pending")
                location.complete(point)
                host.render()
                assertEquals(point, host.planner.uiState.value.originPlace?.point)
                assertEquals(point, host.mapData.pin)
                assertEquals(index + 1, host.mapData.recenterRequest)
                assertFalse(host.planner.uiState.value.originIsManual)
            }
            host.click("GO")
            host.await("generation request") { requests.size == 1 }
            assertEquals(requests.single().origin.point, host.mapData.pin)
            assertEquals(3, host.mapData.recenterRequest, "Loading must preserve the camera request for the routing origin")
            allowResponse.complete(Unit)
            host.await("No trip fits these choices")
            assertEquals(host.planner.uiState.value.originPlace?.point, requests.single().origin.point)
        }
    }

    @Test
    fun choosingAPinDuringRecenterIgnoresTheLateFix() = runBlocking(Dispatchers.Main) {
        val location = RecenterLocation()
        Host(Trip33Sample.Normal, liveMap = true, providedLocation = location).use { host ->
            host.render()
            val old = Place("Manual pin", GeoPoint(45.5, -73.6))
            val replacement = GeoPoint(45.52, -73.58)
            host.planner.setOrigin(old)
            host.render()
            host.recenter()
            host.render()
            assertNotNull(host.mapData.onPick).invoke(replacement)
            host.render()
            assertTrue(host.mapData.pickerOpen)
            location.complete(GeoPoint(45.51, -73.59))
            host.render()
            assertEquals(old, host.planner.uiState.value.originPlace)
            assertEquals(0, host.mapData.recenterRequest)
            host.click("Start here")
            host.render()
            assertEquals(replacement, host.planner.uiState.value.originPlace?.point)
        }
    }

    @Test
    fun failedRecenterExplainsStaleMissingAndUnsupportedFixesWithoutMovingTheOrigin() = runBlocking(Dispatchers.Main) {
        for (failure in listOf("stale", "future", "missing", "denied", "outside")) {
            val location = RecenterLocation()
            Host(Trip33Sample.Normal, liveMap = true, providedLocation = location).use { host ->
                host.render()
                val old = Place("Manual pin", GeoPoint(45.5, -73.6))
                host.planner.setOrigin(old)
                host.render()
                host.recenter()
                host.render()
                when (failure) {
                    "denied" -> {
                        location.denied = true
                        assertNotNull(location.callback).invoke(null)
                    }
                    "future" -> location.complete(GeoPoint(45.51, -73.59), -60_000L)
                    "missing" -> assertNotNull(location.callback).invoke(null)
                    "stale" -> location.complete(GeoPoint(45.51, -73.59), 60_000L)
                    else -> location.complete(GeoPoint(47.0, -73.59))
                }
                host.render()
                assertTrue(host.has(if (failure == "outside") "Outside the supported area. Choose a starting point."
                    else if (failure == "denied") "Location permission is off. Choose a starting point."
                    else "Current location unavailable or stale. Try recenter again or choose a starting point."))
                assertEquals(old, host.planner.uiState.value.originPlace)
                assertEquals(0, host.mapData.recenterRequest)
                location.denied = false
                // A subsequent successful request must recover normally.
                host.recenter()
                host.render()
                location.complete(GeoPoint(45.52, -73.58))
                host.render()
                assertEquals(1, host.mapData.recenterRequest)
                assertFalse(host.planner.uiState.value.originIsManual)
            }
        }
    }

    @Test
    fun leavingPlannerCancelsRecenterAndIgnoresItsLateCallback() = runBlocking(Dispatchers.Main) {
        val location = RecenterLocation()
        Host(Trip33Sample.Normal, liveMap = true, providedLocation = location).use { host ->
            host.render()
            val old = Place("Manual pin", GeoPoint(45.5, -73.6))
            host.planner.setOrigin(old)
            host.render()
            host.recenter()
            host.render()
            host.isActive = false
            host.render()
            location.complete(GeoPoint(45.51, -73.59))
            host.render()
            host.isActive = true
            host.render()
            assertEquals(old, host.planner.uiState.value.originPlace)
            assertEquals(0, host.mapData.recenterRequest)
            host.recenter()
            host.render()
            location.complete(GeoPoint(45.52, -73.58))
            host.render()
            assertEquals(1, host.mapData.recenterRequest)
        }
    }

    @Test
    fun switchingToRoundTripKeepsARecentGpsOriginWithoutAnotherRefresh() = runBlocking(Dispatchers.Main) {
        val recent = LocationUpdate.Fix(GeoPoint(45.51, -73.59), 5.0,
            timestampEpochMillis = kotlin.time.Clock.System.now().toEpochMilliseconds() - 8_000L)
        var refreshes = 0
        val location = object : PlannerLocation {
            override val fix = recent
            override val automaticOriginUpdates = kotlinx.coroutines.flow.MutableStateFlow<LocationUpdate>(recent)
            override val containsPoint: (GeoPoint) -> Boolean = { true }
            override fun request(onResult: ((LocationUpdate.Fix?) -> Unit)?) {
                refreshes++
                onResult?.invoke(null)
            }
        }
        val requests = mutableListOf<BackendGenerationRequest>()
        val backend = BackendTripGenerator(post = { body, _ ->
            requests += Json.decodeFromString<BackendGenerationRequest>(body)
            """{"status":"no_trip"}"""
        })
        Host(Trip33Sample.Normal, liveMap = true, backend = backend, providedLocation = location).use { host ->
            host.render()
            host.planner.setRoundTrip(true)
            host.render()
            host.click("GO")
            host.await("No trip fits these choices")
            assertTrue(requests.single().roundTrip)
            assertEquals(recent.point, requests.single().origin.point)
            assertEquals(0, refreshes)
            assertFalse(host.has("Location access is off"))
        }
    }

    @Test
    fun roundTripGpsOutageShowsTheCorrectWarningAndRetryRequestsLocationAgain() = runBlocking(Dispatchers.Main) {
        var available = false
        var refreshes = 0
        val fresh = LocationUpdate.Fix(GeoPoint(45.51, -73.59), 5.0)
        val location = object : PlannerLocation {
            override val fix: LocationUpdate.Fix? = null
            override val containsPoint: (GeoPoint) -> Boolean = { true }
            override fun request(onResult: ((LocationUpdate.Fix?) -> Unit)?) {
                refreshes++
                onResult?.invoke(if (available) fresh else null)
            }
        }
        val requests = mutableListOf<BackendGenerationRequest>()
        val backend = BackendTripGenerator(post = { body, _ ->
            requests += Json.decodeFromString<BackendGenerationRequest>(body)
            """{"status":"no_trip"}"""
        })
        Host(Trip33Sample.Normal, liveMap = true, backend = backend, providedLocation = location).use { host ->
            host.render()
            host.planner.setDefaultOrigin(Place("Current location", fresh.point))
            host.planner.setRoundTrip(true)
            host.render()
            host.click("GO")
            host.await("Current location unavailable")
            assertFalse(host.has("Location access is off"))
            assertTrue(requests.isEmpty())
            available = true
            host.click("Try current location again")
            host.await("No trip fits these choices")
            assertEquals(2, refreshes)
            assertTrue(requests.single().roundTrip)
            assertEquals(fresh.point, requests.single().origin.point)
        }
    }
}
