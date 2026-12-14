/*
 * Main author(s): Artiom (86%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.lifecycle.*
import com.example.rnd_transit_mtl.View.main.Trip33Sample
import com.example.rnd_transit_mtl.ViewModels.compass.CompassHeading
import com.example.rnd_transit_mtl.data.generation.BackendGenerationRequest
import com.example.rnd_transit_mtl.data.generation.BackendGenerationResponse
import com.example.rnd_transit_mtl.data.generation.BackendTripGenerator
import com.example.rnd_transit_mtl.data.location.BrowserLocationStart
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.data.location.PlannerLocation
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.state.review.ReviewDraft
import com.example.rnd_transit_mtl.state.trip.*
import kotlin.test.*
import kotlin.time.Clock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

/** Checks browser-specific compass controls, permissions and feedback. */
@OptIn(ExperimentalComposeUiApi::class)
class WebCompassFlowTest : BrowserFlowFixture() {
    @Test fun desktopAsksBeforeStartingLocationAndHonoursSkip() = runBlocking(Dispatchers.Main) {
        for (allow in listOf(false, true)) {
            Host(Trip33Sample.Normal, liveMap = true).use { host ->
                host.locationStart.value = BrowserLocationStart.Checking
                host.render()
                assertEquals(0, host.locationRequests)
                host.locationStart.value = BrowserLocationStart.Ask
                host.await("Use your location?")
                assertEquals(0, host.locationRequests)
                host.activate(if (allow) "Use my location" else "Not now")
                host.render()
                assertFalse(host.has("Use your location?"))
                assertEquals(if (allow) 1 else 0, host.locationRequests)
            }
        }
    }

    @Test fun sidebarOpensPersonalTotalsAndProtectsGuestRankings() = runBlocking(Dispatchers.Main) {
        Host(Trip33Sample.Normal).use { host ->
            host.render()
            host.click("personal statistics")
            host.await("Completed trips")
            assertEquals(PersonalStatisticsKey, host.navigator.current)
            assertTrue(host.has("achievements"))
            host.click("leaderboard")
            host.await("Sign in to view the leaderboard.")
            assertEquals(LeaderboardKey, host.navigator.current)
            assertFalse(host.has("Walking"))
        }
    }

    @Test fun mapGoThenCompassStartsTheDisplayedProposal() = runBlocking(Dispatchers.Main) {
        val request = CompletableDeferred<BackendGenerationRequest>()
        val release = CompletableDeferred<Unit>()
        val origin = Place("Confirmed pin", GeoPoint(45.500000001, -73.6))
        val destination = Place("Public stop", GeoPoint(45.505, -73.6))
        val backend = BackendTripGenerator(post = { body, _ ->
            check(request.complete(Json.decodeFromString<BackendGenerationRequest>(body)))
            release.await()
            Json.encodeToString(BackendGenerationResponse(
                status = "success", origin = origin, destination = destination, elapsedSeconds = 600,
                otp = Json.parseToJsonElement("""{"data":{"planConnection":{"edges":[{"node":{
                    "duration":600,"waitingTime":0,"legs":[{"mode":"WALK","distance":560,"duration":600,
                    "from":{"name":"Start"},"to":{"name":"Public stop"},
                    "legGeometry":{"length":2,"points":"_vutG~~e`Mg^?"}}]
                }}]}}}""").jsonObject,
            ))
        })
        Host(Trip33Sample.Normal, liveMap = true, backend = backend).use { host ->
            host.render()
            host.planner.setOrigin(origin)
            host.render()
            host.click("Generate trip")
            host.await("Looking around...")
            assertEquals(origin.point, host.mapData.pin)
            assertFalse(host.mapData.interactive)
            assertEquals(30, request.await().plannedMinutes)
            release.complete(Unit)
            host.await("Start Trip")
            val displayed = assertNotNull(host.mapData.trip)
            assertTrue(host.mapData.cameraInsetsReady, "The preview must fit the entire route in the web map.")
            assertNull(host.store.activeTrip)
            host.click("Compass")
            host.await("Mystery destination")
            assertTrue(host.has(displayed.title))
            assertEquals(displayed.id, host.store.activeTrip?.id)
            assertEquals(displayed.destination, host.store.activeTrip?.destination)
        }
    }

    @Test fun revealedCompassLabelsItsStaleBearingWithoutClaimingProximity() = runBlocking(Dispatchers.Main) {
        val trip = guidanceTestTrip()
        val location = object : PlannerLocation {
            override val fix = LocationUpdate.Fix(GeoPoint(45.51, -73.62), 5.0, timestampEpochMillis = 1000)
            override val containsPoint: (GeoPoint) -> Boolean = { true }
            override fun request(onResult: ((LocationUpdate.Fix?) -> Unit)?) { onResult?.invoke(fix) }
        }
        Host(Trip33Sample.Normal, liveMap = true, providedLocation = location).use { host ->
            host.render()
            assertEquals(TripActionResult.Applied, host.store.start(trip))
            host.browserActions.revealedTripIds += trip.id.value
            host.navigator.open(CompassScreenKey)
            host.await("Showing the direction from your last known location")
            assertTrue(host.has(trip.destination.label))
            assertTrue(host.has("Destination revealed"))
            assertFalse(host.has("you’re within 250 m"))
        }
    }

    @Test fun phoneBrowserUsesAndroidPlannerAndBottomNavigation() = runBlocking(Dispatchers.Main) {
        Host(Trip33Sample.Normal, width = 393, phoneBrowser = true).use { host ->
            host.render()
            host.await("I have")
            assertTrue(host.has("GO"))
            assertTrue(host.has("Map"))
            assertTrue(host.has("Compass"))
            assertTrue(host.has("Together"))
            assertFalse(host.has("Shared"))
            host.click("Together")
            host.await("Join with a code")
            host.click("Map")
            host.await("I have")
        }
    }

    @Test fun phoneBrowserCompassRequestsHeadingAndPlaysAlignmentCue() = runBlocking(Dispatchers.Main) {
        checkBrowserCompassHeading(phoneBrowser = true)
    }

    @Test fun desktopBrowserCompassTurnsNeedleAndPlaysAlignmentCue() = runBlocking(Dispatchers.Main) {
        checkBrowserCompassHeading(phoneBrowser = false)
    }

    private suspend fun checkBrowserCompassHeading(phoneBrowser: Boolean) {
        val trip = guidanceTestTrip()
        val location = object : PlannerLocation {
            override val fix = LocationUpdate.Fix(trip.origin.point, 5.0, Clock.System.now().toEpochMilliseconds())
            override val containsPoint: (GeoPoint) -> Boolean = { true }
            override fun request(onResult: ((LocationUpdate.Fix?) -> Unit)?) { onResult?.invoke(fix) }
        }
        Host(
            Trip33Sample.Normal, liveMap = true, providedLocation = location,
            width = if (phoneBrowser) 393 else 1280,
            phoneBrowser = phoneBrowser, supportsHeadingPermission = true,
        ).use { host ->
            host.render()
            assertEquals(TripActionResult.Applied, host.store.start(trip))
            host.click("Compass")
            assertEquals(CompassScreenKey, host.navigator.current)
            if (phoneBrowser) host.await("Device heading unavailable")
            else host.await("N")
            host.render(40)
            val permissionLabel = "Enable device heading"
            assertTrue(host.has(permissionLabel))
            if (phoneBrowser) assertTrue(host.has("Show controls"))
            assertEquals(0, host.headingPermissionRequests)
            host.click(permissionLabel)
            assertEquals(1, host.headingPermissionRequests)
            host.render()
            assertFalse(host.has(permissionLabel))
            assertEquals(0, host.compassSounds)

            val bearing = trip.origin.point.initialBearingDegreesTo(trip.destination.point)
            fun face(degrees: Double) {
                host.headings.value = CompassHeading(degrees, Clock.System.now().toEpochMilliseconds(), reliable = true)
            }
            face((bearing + 90.0) % 360.0)
            if (phoneBrowser) {
                host.await("Device-relative compass guidance") { !host.has("Device heading unavailable") }
            } else {
                host.await("Compass direction 270 degrees clockwise from the top of the screen")
                assertFalse(host.has("N"))
            }
            assertEquals(0, host.compassSounds)
            face(bearing)
            host.await("Alignment sound") { host.compassSounds == 1 }
            if (!phoneBrowser) host.await("Compass direction 0 degrees clockwise from the top of the screen")
        }
    }

    @Test fun tripleTapOnWebLogoEnablesCompassPlayback() = runBlocking(Dispatchers.Main) {
        for (width in listOf(1280, 393)) {
            Host(Trip33Sample.Normal, width = width).use { host ->
                host.render()
                assertEquals(TripActionResult.Applied, host.store.start(guidanceTestTrip()))
                host.navigator.open(CompassScreenKey)
                host.await("Mystery destination")
                assertTrue(host.has(guidanceTestTrip().title))
                assertFalse(host.has("Simulate trip"))

                if (width < 600) host.click("Menu")
                host.await("RND Tranzit MTL logo")
                repeat(3) { host.click("RND Tranzit MTL logo"); host.render(1) }
                assertTrue(host.debugMode.isModeChooserVisible)
                host.debugMode.selectSimulation(true)
                if (width < 600) host.click("Menu")
                host.await("Simulate trip")
                host.click("Simulate trip")
                host.await("Simulation advancing") {
                    host.has("Pause simulation") &&
                        (host.store.state.value.activeTrip?.elapsedMillis ?: 0) > 0
                }
                host.click("Pause simulation")
                host.await("Simulate trip")
                val pausedElapsed = assertNotNull(host.store.state.value.activeTrip).elapsedMillis
                delay(40)
                host.render()
                assertEquals(pausedElapsed, host.store.state.value.activeTrip?.elapsedMillis)
            }
        }
    }

    @Test fun compassKeepsPendingReviewAndItsDraft() = runBlocking(Dispatchers.Main) {
        Host(Trip33Sample.Normal, width = 650).use { host ->
            host.render()
            host.click("Compass")
            host.await("Ready to explore?")
            assertNull(host.store.activeTrip)
            host.click("GO")
            host.await("Mystery destination")
            val trip = assertNotNull(host.store.activeTrip)
            assertTrue(host.has(trip.title))
            host.store.updateElapsed(trip.id, TRIP_SIMULATION_DURATION_MILLIS)
            val draft = ReviewDraft(comment = "Remember the quiet park")
            assertEquals(TripActionResult.Applied, host.store.updateReviewDraft(trip.id, draft))
            host.click("Map")
            host.await("Review trip")
            host.click("Compass")
            host.await("Continue review")
            assertEquals(trip.id, host.store.pendingReviewTripId)
            assertEquals(draft, host.store.reviewDrafts[trip.id])
            assertNull(host.store.activeTrip)
        }
    }
}
