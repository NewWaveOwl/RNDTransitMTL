/*
 * Main author(s): Artiom (86%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.model.ids.ZoneId
import com.example.rnd_transit_mtl.model.ids.TransportId
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import com.example.rnd_transit_mtl.View.main.TransitOpeningScreen
import com.example.rnd_transit_mtl.View.main.Trip33Sample
import com.example.rnd_transit_mtl.View.main.rememberMainPlannerSession
import com.example.rnd_transit_mtl.View.compass.WebCompassScreen
import com.example.rnd_transit_mtl.View.compass.CompassFeedbackHost
import com.example.rnd_transit_mtl.View.compass.CompassSoundPreference
import com.example.rnd_transit_mtl.View.compass.CompassTripFeedback
import com.example.rnd_transit_mtl.View.compass.LocalBrowserCompassPermission
import com.example.rnd_transit_mtl.View.compass.LocalCompassHeadings
import com.example.rnd_transit_mtl.View.compass.LocalCompassSound
import com.example.rnd_transit_mtl.View.compass.LocalCompassSoundPreference
import com.example.rnd_transit_mtl.View.compass.LocalCompassTripFeedback
import com.example.rnd_transit_mtl.ViewModels.compass.CompassHeading
import com.example.rnd_transit_mtl.layout.LocalBrowserPlatform
import com.example.rnd_transit_mtl.layout.BrowserLayout
import com.example.rnd_transit_mtl.layout.MainLayout
import com.example.rnd_transit_mtl.layout.LocalBrowserPlannerActions
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerViewModel
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.state.debug.DebugModeState
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.state.trip.*
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.coroutines.delay
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import kotlin.test.*
import com.example.rnd_transit_mtl.data.assets.toSampleMapPlace
import com.example.rnd_transit_mtl.model.trip.TripPoint
import com.example.rnd_transit_mtl.data.generation.TripGenerationResult
import com.example.rnd_transit_mtl.data.generation.BackendTripGenerator
import com.example.rnd_transit_mtl.data.generation.BackendGenerationRequest
import com.example.rnd_transit_mtl.data.generation.BackendGenerationResponse
import com.example.rnd_transit_mtl.data.generation.LocalBackendTripGenerator
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import com.example.rnd_transit_mtl.state.review.ReviewDraft
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocalBrowserLocationStart
import com.example.rnd_transit_mtl.data.location.BrowserLocationStart
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.data.location.PlannerLocation
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import kotlin.time.Clock
import com.russhwolf.settings.PropertiesSettings
import java.util.Properties

@OptIn(ExperimentalComposeUiApi::class)
class WebCompassFlowTest {
    private class BackInput : NavigationEventInput() {
        fun back() = dispatchOnBackCompleted()
    }

    private class Host(
        initialOutcome: Trip33Sample,
        liveMap: Boolean = false,
        backend: BackendTripGenerator? = null,
        providedLocation: PlannerLocation? = null,
        width: Int = 1280,
        density: Float = 1f,
        phoneBrowser: Boolean = false,
        supportsHeadingPermission: Boolean = phoneBrowser,
    ) : AutoCloseable {
        val locationStart = mutableStateOf(BrowserLocationStart.Automatic)
        var locationRequests = 0
        lateinit var browserActions: com.example.rnd_transit_mtl.layout.BrowserPlannerActions
        var outcome by mutableStateOf(initialOutcome)
        val headings = MutableStateFlow<CompassHeading?>(null)
        var headingPermissionRequests = 0
            private set
        var compassSounds = 0
            private set
        var mapData = TransitMapData()
            private set
        private val location = object : PlannerLocation {
            override val fix: LocationUpdate.Fix? = null
            override val containsPoint: (GeoPoint) -> Boolean = { true }
            override fun request(onResult: ((LocationUpdate.Fix?) -> Unit)?) {
                locationRequests++
                onResult?.invoke(null)
            }
        }
        private val lifecycleOwner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this).apply {
                currentState = Lifecycle.State.RESUMED
            }
        }
        private val models = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
        val debugMode = DebugModeState()
        val store = TripsStore(nowEpochMillis = { 2_000L })
        private val backStack = NavBackStack<NavKey>(MainScreenKey)
        val navigator = Navigator(backStack)
        val navigation = TripNavigation(navigator, store)
        private val input = BackInput()
        private val soundPreference = CompassSoundPreference(PropertiesSettings(Properties()))
        private val scene = ImageComposeScene(
            (width * density).toInt(), (780 * density).toInt(),
            density = androidx.compose.ui.unit.Density(density),
        ) {
            val dispatcher = rememberNavigationEventDispatcherOwner(parent = null)
            val tripId = store.activeTrip?.id
            val feedback = remember(tripId) { tripId?.let(::CompassTripFeedback) }
            DisposableEffect(dispatcher) {
                dispatcher.navigationEventDispatcher.addInput(input)
                onDispose { dispatcher.navigationEventDispatcher.removeInput(input) }
            }
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides dispatcher,
                LocalLifecycleOwner provides lifecycleOwner,
                LocalViewModelStoreOwner provides models,
                com.example.rnd_transit_mtl.layout.LocalBrowserLayout provides !phoneBrowser,
                LocalBrowserPlatform provides true,
                LocalBrowserLocationStart provides locationStart,
                LocalCompassHeadings provides headings,
                LocalBrowserCompassPermission provides if (supportsHeadingPermission) ({ headingPermissionRequests++ }) else null,
                LocalCompassTripFeedback provides feedback,
                LocalCompassSoundPreference provides soundPreference,
                LocalCompassSound provides { compassSounds++ },
                LocalDebugModeState provides debugMode,
                LocalTripsStore provides store,
                LocalNavigator provides navigator,
                LocalTripNavigation provides navigation,
                LocalBackendTripGenerator provides backend,
                LocalPlannerLocation provides (providedLocation ?: location).takeIf { liveMap },
                LocalTransitMap provides if (liveMap) ({ data, _ -> SideEffect { mapData = data } }) else null
            ) {
                RNDTransitTheme {
                    val transports = listOf(
                        TransportType(TransportId("walk"), "Walk", false),
                        TransportType(TransportId("bus"), "Bus", true),
                        TransportType(TransportId("metro"), "Metro", true),
                    )
                    if (phoneBrowser) {
                        MainLayout(contentHandlesBarPadding = true) {
                            Router(backStack, transports, emptyList(), false, false, {})
                        }
                    } else BrowserLayout {
                        val plannerSession = rememberMainPlannerSession()
                        browserActions = LocalBrowserPlannerActions.current
                        when (navigator.current) {
                            TogetherScreenKey -> com.example.rnd_transit_mtl.View.together.TogetherScreen(
                                viewModel = null, currentUserId = null,
                                onSignIn = { navigator.open(AuthScreenKey()) }, onOpenTrip = {},
                            )
                            PersonalStatisticsKey -> com.example.rnd_transit_mtl.View.profile.WebStatisticsScreen(false)
                            LeaderboardKey -> com.example.rnd_transit_mtl.View.profile.WebStatisticsScreen(true)
                            MainScreenKey -> TransitOpeningScreen(
                                transports, emptyList(), plannerSession = plannerSession,
                                onOpenCurrentTrip = { navigation.openCurrentTrip(it) }, sampleOutcome = outcome,
                            )
                            EmptyTripScreenKey -> com.example.rnd_transit_mtl.layout.WebEmptyTripContent { navigation.returnToPlanner() }
                            CompassScreenKey -> if (store.activeTrip != null || store.pendingReviewTripId != null) {
                                CompassFeedbackHost(tripId, store.pendingReviewTripId, visible = true) {
                                    WebCompassScreen(
                                        trip = store.activeTrip,
                                        onReview = store.pendingReviewTripId?.let {
                                            { navigation.recoverPendingReview(); Unit }
                                        },
                                        onOpenMap = { navigation.returnToPlanner() },
                                    )
                                }
                            } else {
                                TransitOpeningScreen(
                                    transports, emptyList(), plannerSession = plannerSession,
                                    onReturnToMap = { navigation.returnToPlanner() }, sampleOutcome = outcome,
                                )
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
        private var time = 0L
        val planner: MainPlannerViewModel
            get() = models.viewModelStore.keys().mapNotNull {
                models.viewModelStore[it] as? MainPlannerViewModel
            }.single()
        suspend fun render(frames: Int = 8) {
            repeat(frames) { yield(); time += 16_000_000; scene.render(time).close() }
        }
        private fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        private fun nodes() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
        private fun SemanticsNode.matches(label: String) =
            config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true ||
                config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true ||
                config.getOrNull(SemanticsActions.OnClick)?.label == label
        fun has(label: String) = nodes().any { it.matches(label) }
        fun count(label: String) = nodes().count { it.matches(label) }
        fun click(label: String) {
            val node = nodes().first { it.matches(label) }
            tap(node.boundsInRoot.center)
        }
        // Popups and dialogs have separate semantics roots and local pointer coordinates.
        fun activate(label: String) {
            val target = nodes().first { it.matches(label) }
            val action = generateSequence(target) { it.parent }
                .firstNotNullOf { it.config.getOrNull(SemanticsActions.OnClick)?.action }
            assertTrue(action())
        }
        fun tap(point: Offset) {
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
        }
        suspend fun back() { input.back(); render() }
        suspend fun await(label: String, ready: () -> Boolean = { has(label) }) {
            repeat(100) {
                render(2)
                if (ready()) return
                delay(5)
            }
            snapshot("Trip33-test-failure.png")
            error("Screen did not show $label; visible: " + nodes().mapNotNull { it.config.getOrNull(SemanticsProperties.Text) }.flatten().joinToString { it.text })
        }
        fun snapshot(name: String) {
            val folder = File("build/planner-previews").apply { mkdirs() }
            scene.render(time + 1).use { image ->
                image.encodeToData()!!.use { File(folder, name).writeBytes(it.bytes) }
            }
        }
        override fun close() {
            scene.close()
            models.viewModelStore.clear()
        }
    }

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
