/*
 * Main author(s): Artiom (99%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import com.example.rnd_transit_mtl.View.main.Trip33Sample
import com.example.rnd_transit_mtl.data.assets.toSampleMapPlace
import com.example.rnd_transit_mtl.data.generation.BackendGenerationRequest
import com.example.rnd_transit_mtl.data.generation.BackendGenerationResponse
import com.example.rnd_transit_mtl.data.generation.BackendTripGenerator
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.state.trip.*
import kotlin.test.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

/** Runs proposal, pin selection and failure flows against the real coordinator. */
@OptIn(ExperimentalComposeUiApi::class)
class Trip33FlowTest : PlannerFlowFixture() {
    @Test
    fun failedFetchAndGuestLimitKeepTheLastRouteAvailableToStart() = runBlocking(Dispatchers.Main) {
        for (reason in listOf("offline", "guest_daily_limit")) {
            var calls = 0
            val backend = BackendTripGenerator(post = { body, _ ->
                calls++
                if (calls > 1) {
                    if (reason == "offline") error("Fixture fetch failure")
                    throw com.example.rnd_transit_mtl.data.generation.GenerationHttpFailure(429, 3600, reason)
                }
                val request = Json.decodeFromString<BackendGenerationRequest>(body)
                val otp = Json.parseToJsonElement("""
                    {"data":{"planConnection":{"routingErrors":[],"edges":[{"node":{
                      "duration":600,"waitingTime":0,"legs":[{"mode":"WALK","distance":560,"duration":600,
                        "legGeometry":{"length":2,"points":"_vutG~~e`Mg^?"}}]
                    }}]}}}
                """.trimIndent()).jsonObject
                Json.encodeToString(BackendGenerationResponse("success", origin = request.origin,
                    destination = Place("Last valid destination", GeoPoint(45.505, -73.6)), elapsedSeconds = 600, otp = otp))
            })
            Host(Trip33Sample.Normal, liveMap = true, backend = backend).use { host ->
                host.render()
                host.planner.setOrigin(Place("Confirmed origin", GeoPoint(45.5, -73.6)))
                host.render()
                host.click("GO")
                host.await("Start Trip")
                val accepted = assertNotNull(host.mapData.trip)
                host.click("Generate another")
                host.await("retained proposal after $reason") {
                    host.has("Start Trip") && host.has(if (reason == "offline")
                        "Could not reach the trip planner. Check your connection and retry." else
                        "Guests can generate five trips per day. Try again after midnight in Montréal or sign in. Your last trip is still available.")
                }
                assertEquals(accepted, host.mapData.trip)
                assertEquals(2, calls)
                host.render(30) // Settle the proposal entrance before recording visual evidence.
                host.snapshot("Issue99-retained-$reason.png")
                host.click("Start Trip")
                host.render(20)
                assertEquals(accepted.id, host.store.activeTrip?.id)
            }
        }
    }
    @Test
    fun goGeneratesTwoBackendProposalsFromTheSamePinAndStartsTheAcceptedRoute() = runBlocking(Dispatchers.Main) {
        val origin = Place("Confirmed origin", GeoPoint(45.5, -73.6))
        val requests = mutableListOf<BackendGenerationRequest>()
        val backend = BackendTripGenerator(post = { body, _ ->
            val request = Json.decodeFromString<BackendGenerationRequest>(body)
            requests.add(request)
            val destination = Place("Destination ${requests.size}", GeoPoint(45.5 + requests.size * .005, -73.6))
            val delta = if (requests.size == 1) "g^" else "o}@"
            val otp = Json.parseToJsonElement("""
                {"data":{"planConnection":{"routingErrors":[],"edges":[{"node":{
                  "duration":600,"waitingTime":0,"legs":[{"mode":"WALK","distance":1000,"duration":600,
                    "legGeometry":{"length":2,"points":"_vutG~~e`M$delta?"}}]
                }}]}}}
            """.trimIndent()).jsonObject
            Json.encodeToString(BackendGenerationResponse("success", origin = request.origin,
                destination = destination, elapsedSeconds = 600, otp = otp))
        })
        Host(Trip33Sample.Normal, liveMap = true, backend = backend).use { host ->
            host.render()
            host.planner.setOrigin(origin)
            host.render()
            host.click("GO")
            host.await("Start Trip")
            val first = assertNotNull(host.mapData.trip)
            assertEquals(origin, first.origin)
            assertTrue(first.legs.any { it.isRouted })
            assertNull(host.store.activeTrip)
            host.snapshot("Backend-first-proposal.png")
            host.click("Generate another")
            // The preview shows an editable trip name, not the destination label.
            // Wait for both the proposal actions and the newly published route.
            host.await("second backend proposal") {
                host.has("Start Trip") && host.mapData.trip?.destination?.label == "Destination 2"
            }
            val second = assertNotNull(host.mapData.trip)
            assertEquals(origin, second.origin)
            assertNotEquals(first.destination, second.destination)
            assertEquals(listOf(first.destination.point), requests.last().excludedDestinations)
            host.snapshot("Backend-second-proposal.png")
            host.click("Start Trip")
            host.render(20)
            assertEquals(second.copy(status = com.example.rnd_transit_mtl.model.trip.TripStatus.Active), host.store.activeTrip)
            assertEquals(2, requests.size)
        }
    }

    @Test
    fun currentLocationFieldOpensDockedChoicesBeforePinConfirmation() = runBlocking(Dispatchers.Main) {
        val current = Place("Current location", GeoPoint(45.50, -73.58))
        val pin = GeoPoint(45.52, -73.56)
        Host(Trip33Sample.Normal, liveMap = true).use { host ->
            host.render()
            host.planner.setDefaultOrigin(current)
            host.await("Current location")
            host.click("Current location")
            host.await("Choose a starting point")
            assertTrue(host.has("Use my location"))
            assertTrue(host.mapData.bottomInset > 0.dp)
            assertEquals(current, host.planner.uiState.value.originPlace)

            host.click("Choose a point on the map")
            host.await("Start here")
            assertNotNull(host.mapData.onPick).invoke(pin)
            host.await("Pinned location")
            host.click("Start here")
            host.await("GO")
            assertEquals(Place("Pinned location", pin), host.planner.uiState.value.originPlace)
        }
    }

    @Test
    fun liveErrorPickerKeepsTheOldOriginOnBackAndShowsTheConfirmedPin() = runBlocking(Dispatchers.Main) {
        val oldOrigin = Place("Previous origin", GeoPoint(45.50, -73.58))
        val newPoint = GeoPoint(45.52, -73.56)
        Host(Trip33Sample.Normal, liveMap = true).use { host ->
            host.render()
            host.planner.setOrigin(oldOrigin)
            val walking = TransportId("walk")
            host.planner.toggleTransport(walking, setOf(walking))
            host.render()
            host.click("GO")
            host.await("Check your trip settings")

            host.click("Change starting point")
            host.render()
            assertTrue(host.mapData.pickerOpen)
            assertNotNull(host.mapData.onPick).invoke(newPoint)
            host.render()
            host.back()
            host.await("GO")
            assertEquals(oldOrigin, host.planner.uiState.value.originPlace)

            host.click("GO")
            host.await("Check your trip settings")
            host.click("Change starting point")
            host.render()
            assertNotNull(host.mapData.onPick).invoke(newPoint)
            host.render()
            host.click("Start here")
            host.await("GO")
            assertEquals(Place("Pinned location", newPoint), host.planner.uiState.value.originPlace)
            assertNull(host.planner.uiState.value.origin)
            assertFalse(host.mapData.pickerOpen)
            assertEquals(newPoint, host.mapData.pin)
            host.click("GO")
            host.await("Check your trip settings")
        }
    }

    @Test
    fun browsingLiveMapStagesEachPinUntilConfirmedAndCancelOrBackKeepsTheDraft() = runBlocking(Dispatchers.Main) {
        Host(Trip33Sample.Normal, liveMap = true).use { host ->
            host.render()
            host.planner.setOrigin(Place("Previous origin", GeoPoint(45.50, -73.58)))
            host.planner.setMinutes(45)
            host.render()
            val previous = host.planner.uiState.value
            val first = GeoPoint(45.52, -73.56)
            val second = GeoPoint(45.53, -73.57)

            assertNotNull(host.mapData.onPick).invoke(first)
            host.render()
            assertTrue(host.has("Start here"))
            assertEquals(first, host.mapData.pin)
            assertEquals(previous, host.planner.uiState.value)
            host.click("Cancel")
            host.render()
            assertTrue(host.has("GO"))
            assertEquals(previous, host.planner.uiState.value)
            assertEquals(previous.originPlace?.point, host.mapData.pin)

            assertNotNull(host.mapData.onPick).invoke(first)
            host.render()
            host.back()
            assertTrue(host.has("GO"))
            assertEquals(previous, host.planner.uiState.value)

            assertNotNull(host.mapData.onPick).invoke(first)
            host.render()
            assertNotNull(host.mapData.onPick).invoke(second)
            host.render()
            assertEquals(previous, host.planner.uiState.value)
            host.click("Start here")
            host.render()
            assertEquals(previous.copy(origin = null, originPlace = Place("Pinned location", second), originIsManual = true),
                host.planner.uiState.value)
            assertEquals(second, host.mapData.pin)
            assertFalse(host.mapData.pickerOpen)
            assertNull(host.store.activeTrip)
        }
    }

    @Test
    fun browsingSampleMapStagesATapAndCancelPreservesTheSavedOrigin() = runBlocking(Dispatchers.Main) {
        Host(Trip33Sample.Normal).use { host ->
            host.render()
            val previous = host.planner.uiState.value
            host.tap(Offset(130f, 150f))
            host.render()
            assertTrue(host.has("Start here"))
            assertEquals(previous, host.planner.uiState.value)
            host.click("Cancel")
            host.render()
            assertTrue(host.has("GO"))
            assertEquals(previous, host.planner.uiState.value)

            host.tap(Offset(160f, 160f))
            host.render()
            host.click("Start here")
            host.render()
            val selected = host.planner.uiState.value
            assertNotEquals(previous.origin, selected.origin)
            assertEquals(previous.copy(origin = selected.origin, originIsManual = true), selected)
            assertNull(host.store.activeTrip)
        }
    }

    @Test
    fun explicitFailuresKeepTheDraftAndNeverStartATrip() = runBlocking(Dispatchers.Main) {
        for ((outcome, heading) in listOf(
            Trip33Sample.NoRoute to "No trip fits these choices",
            Trip33Sample.ProviderError to "Routing service unavailable"
        )) {
            Host(outcome).use { host ->
                host.render()
                host.planner.setMinutes(45)
                host.render()
                val before = host.planner.uiState.value
                host.click("GO")
                host.await(heading)
                host.snapshot("Trip33-${outcome.name}.png")
                assertNull(host.store.activeTrip)
                assertEquals(before, host.planner.uiState.value)
                host.back()
                assertTrue(host.has("GO"))
                assertNull(host.store.activeTrip)
            }
        }
    }

    @Test
    fun deniedPermissionAllowsManualOriginAndBackDiscardsOnlyTheDraft() = runBlocking(Dispatchers.Main) {
        Host(Trip33Sample.PermissionDenied).use { host ->
            host.render()
            host.planner.setMinutes(45)
            host.render()
            val previous = host.planner.uiState.value
            host.click("GO")
            host.await("Location access is off")
            assertTrue(host.hasOpenSheet("Location options panel"))
            host.snapshot("Trip33-permission.png")
            host.click("Choose a point on the map")
            host.render()
            assertTrue(host.hasOpenSheet("Location picker panel"))
            host.tap(Offset(130f, 180f))
            host.render()
            host.back()
            assertEquals(previous, host.planner.uiState.value)
            host.click("GO")
            host.await("Location access is off")
            host.click("Choose a point on the map")
            host.render()
            host.tap(Offset(200f, 220f))
            host.render()
            host.click("Use this starting point")
            host.render()
            val selected = host.planner.uiState.value
            assertTrue(selected.originIsManual)
            assertEquals(previous.copy(origin = selected.origin, originIsManual = true), selected)
            assertNull(host.store.activeTrip)
            host.click("GO")
            host.await("Start Trip")
            host.snapshot("Trip33-manual-preview.png")
            assertNull(host.store.activeTrip)
            host.back()
            assertTrue(host.has("GO"))
            assertEquals(selected, host.planner.uiState.value)
            host.click("GO")
            host.await("Start Trip")
            host.click("Start Trip")
            host.render()
            assertEquals(selected.origin?.toSampleMapPlace(), assertNotNull(host.store.activeTrip).origin)
            assertTrue(host.store.completedTrips.isEmpty())
        }
    }
}
