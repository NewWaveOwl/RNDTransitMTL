package com.example.rnd_transit_mtl

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerViewModel
import com.example.rnd_transit_mtl.data.generation.BackendGenerationRequest
import com.example.rnd_transit_mtl.data.generation.BackendGenerationResponse
import com.example.rnd_transit_mtl.data.generation.BackendTripGenerator
import com.example.rnd_transit_mtl.data.generation.LocalBackendTripGenerator
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.data.location.PlannerLocation
import com.example.rnd_transit_mtl.data.trips.LocalWildModeAchievement
import com.example.rnd_transit_mtl.data.trips.WildModeAchievement
import com.example.rnd_transit_mtl.layout.MainLayout
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.navigation.CompassScreenKey
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.LocalTripNavigation
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.Navigator
import com.example.rnd_transit_mtl.navigation.Router
import com.example.rnd_transit_mtl.navigation.TripNavigation
import com.example.rnd_transit_mtl.state.debug.DebugModeState
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.TripsStore
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalSharedTransitMapHost
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.russhwolf.settings.PropertiesSettings
import java.io.ByteArrayInputStream
import java.util.Properties
import javax.imageio.ImageIO
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

@OptIn(ExperimentalComposeUiApi::class)
class CompassGenerationFlowTest {
    @Test
    fun compassCancelsThenStartsAMysteryTripWithTheMapDraft() = runBlocking(Dispatchers.Main) {
        val requests = Channel<BackendGenerationRequest>(Channel.UNLIMITED)
        val routeReady = CompletableDeferred<Unit>()
        val origin = Place("Selected pin", GeoPoint(45.5, -73.6))
        val destination = Place("Hidden destination", GeoPoint(45.505, -73.6))
        val backend = BackendTripGenerator(post = { body, _ ->
            requests.send(Json.decodeFromString<BackendGenerationRequest>(body))
            routeReady.await()
            Json.encodeToString(BackendGenerationResponse(
                status = "success", origin = origin, destination = destination, elapsedSeconds = 600,
                otp = Json.parseToJsonElement("""{"data":{"planConnection":{"edges":[{"node":{
                    "duration":600,"waitingTime":0,"legs":[{"mode":"WALK","distance":560,"duration":600,
                    "from":{"name":"Start"},"to":{"name":"Hidden destination"},
                    "legGeometry":{"length":2,"points":"_vutG~~e`Mg^?"}}]
                }}]}}}""").jsonObject,
            ))
        })
        val owner = object : LifecycleOwner, ViewModelStoreOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this).apply {
                currentState = Lifecycle.State.RESUMED
            }
            override val viewModelStore = ViewModelStore()
        }
        val backStack = NavBackStack<NavKey>(MainScreenKey)
        val navigator = Navigator(backStack)
        val store = TripsStore(nowEpochMillis = { 2_000L })
        val debugMode = DebugModeState()
        val navigation = TripNavigation(navigator, store)
        val mapHeights = mutableSetOf<Int>()
        val scene = ImageComposeScene(412, 892) {
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides rememberNavigationEventDispatcherOwner(parent = null),
                LocalLifecycleOwner provides owner,
                LocalViewModelStoreOwner provides owner,
                LocalNavigator provides navigator,
                LocalTripNavigation provides navigation,
                LocalTripsStore provides store,
                LocalDebugModeState provides debugMode,
                LocalBackendTripGenerator provides backend,
                LocalTransitMap provides { _, _ -> },
                LocalSharedTransitMapHost provides { modifier, _ ->
                    Box(modifier.onSizeChanged { mapHeights += it.height })
                },
            ) {
                RNDTransitTheme {
                    MainLayout(showTopBar = false, contentHandlesBarPadding = true) {
                        Router(
                            backStack = backStack,
                            transportTypes = listOf(TransportType(TransportId("walk"), "Walk", false)),
                            transportRoutes = emptyList(),
                            loadingError = false,
                            shakeToOpenCompass = false,
                            onShakeToOpenCompassChange = {},
                        )
                    }
                }
            }
        }
        try {
            var time = 0L
            fun nodes() = scene.semanticsOwners.flatMap { descendants(it.rootSemanticsNode) }
            fun find(text: String) = nodes().firstOrNull { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true
            }
            suspend fun render() {
                time += 16_000_000L
                scene.render(time).close()
                delay(5)
            }
            fun imageAtCurrentFrame() = scene.render(time).use { image ->
                image.encodeToData()!!.use { ImageIO.read(ByteArrayInputStream(it.bytes)) }
            }
            suspend fun await(label: String, ready: () -> Boolean = { find(label) != null }) {
                repeat(150) {
                    render()
                    if (ready()) return
                }
                val labels = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }
                error("Timed out waiting for $label on ${navigator.current}. Visible text: $labels")
            }
            fun tap(point: Offset) {
                scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
                scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
            }
            suspend fun doubleTapDial() {
                val dial = Offset(206f, 400f)
                tap(dial)
                repeat(6) { render() }
                tap(dial)
            }
            fun click(label: String) {
                val target = assertNotNull(find(label))
                val action = generateSequence(target) { it.parent }
                    .firstNotNullOf { it.config.getOrNull(SemanticsActions.OnClick)?.action }
                assertTrue(action())
            }

            await("Compass")
            val model = owner.viewModelStore.keys().mapNotNull { owner.viewModelStore[it] as? MainPlannerViewModel }.single()
            model.setOrigin(origin)
            model.setMinutes(37)
            val mapHeight = mapHeights.single()
            click("Compass")
            var sawCompassCoverStationaryBar = false
            repeat(32) { frame ->
                render()
                if (frame in 7..23 && frame % 4 == 3) {
                    val image = imageAtCurrentFrame()
                    // The bar stays at the same height on the left while Compass
                    // covers it on the right.
                    sawCompassCoverStationaryBar = sawCompassCoverStationaryBar || (
                        image.getRGB(1, 838) == TransitWhite.toArgb() &&
                            image.getRGB(1, 891) == TransitWhite.toArgb() &&
                            image.getRGB(410, 838) == TransitComplementary.toArgb() &&
                            image.getRGB(410, 891) == TransitComplementary.toArgb()
                        )
                }
            }
            await("37 min · Walk · From your trip preferences")
            assertTrue(sawCompassCoverStationaryBar, "The Compass should slide over the stationary bottom bar.")
            assertEquals(TransitComplementary.toArgb(), imageAtCurrentFrame().getRGB(410, 891))
            assertEquals(setOf(mapHeight), mapHeights, "Covering the bars must preserve the map viewport.")
            tap(Offset(206f, 400f))
            delay(350)
            render()
            assertNull(find("Open map"))
            doubleTapDial()
            await("revealed controls") { find("Double-tap to hide controls") != null && find("Open map") != null }
            doubleTapDial()
            await("hidden controls") { find("Double-tap to show controls") != null && find("Open map") == null }

            click("GO")
            await("Looking around...")
            assertEquals(37, withTimeout(2_000) { requests.receive() }.plannedMinutes)
            click("Cancel search")
            await("cancelled search") { find("GO") != null && find("Cancel search") == null }
            assertNull(store.activeTrip)

            click("GO")
            await("Looking around...")
            val request = withTimeout(2_000) { requests.receive() }
            assertEquals(37, request.plannedMinutes)
            assertEquals(origin, request.origin)
            routeReady.complete(Unit)
            await("active mystery trip") { store.activeTrip != null && find("Cancel search") == null }
            assertEquals(CompassScreenKey, navigator.current)
            assertEquals(destination, store.activeTrip?.destination)
            assertFalse(nodes().any { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any {
                    it.text == "Start Trip" || it.text.contains(destination.label)
                } == true
            })

            doubleTapDial()
            await("Back to map")
            assertNull(find("Simulate trip"))
            debugMode.selectSimulation(true)
            await("Simulate trip")
            assertEquals(0L, store.state.value.activeTrip?.elapsedMillis)
            click("Simulate trip")
            await("simulation progress") { (store.state.value.activeTrip?.elapsedMillis ?: 0) > 0 }
            click("Pause simulation")
            await("Simulate trip")
            val pausedAt = store.state.value.activeTrip?.elapsedMillis
            repeat(12) { render() }
            assertEquals(pausedAt, store.state.value.activeTrip?.elapsedMillis)
            assertEquals(CompassScreenKey, navigator.current)
        } finally {
            scene.close()
            owner.viewModelStore.clear()
        }
    }

    private fun descendants(node: SemanticsNode): List<SemanticsNode> =
        listOf(node) + node.children.flatMap(::descendants)

    @Test
    fun wildModeStaysOnTheSelectedScreenAndSharesDebugPlayback() = runBlocking(Dispatchers.Main) {
        val origin = Place("Forest clearing", GeoPoint(45.5, -73.6))
        val destination = GeoPoint(45.503, -73.599)
        var request: BackendGenerationRequest? = null
        val backend = BackendTripGenerator(post = { body, _ ->
            request = Json.decodeFromString<BackendGenerationRequest>(body)
            Json.encodeToString(BackendGenerationResponse(
                status = "no_trip",
                reason = "unlinked_walking_origin",
                wildDestinations = listOf(destination),
            ))
        })
        val owner = object : LifecycleOwner, ViewModelStoreOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
            override val viewModelStore = ViewModelStore()
        }
        val backStack = NavBackStack<NavKey>(MainScreenKey)
        val navigator = Navigator(backStack)
        val store = TripsStore(nowEpochMillis = { 2_000L })
        val navigation = TripNavigation(navigator, store)
        val debugMode = DebugModeState()
        val achievement = WildModeAchievement("guest", PropertiesSettings(Properties()))
        val location = object : PlannerLocation {
            override var fix by mutableStateOf<LocationUpdate.Fix?>(null)
            override val containsPoint: (GeoPoint) -> Boolean = { true }
            override fun request(onResult: ((LocationUpdate.Fix?) -> Unit)?) { onResult?.invoke(fix) }
        }
        var lastMap: TransitMapData? = null
        val scene = ImageComposeScene(412, 892) {
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides rememberNavigationEventDispatcherOwner(parent = null),
                LocalLifecycleOwner provides owner,
                LocalViewModelStoreOwner provides owner,
                LocalNavigator provides navigator,
                LocalTripNavigation provides navigation,
                LocalTripsStore provides store,
                LocalDebugModeState provides debugMode,
                LocalPlannerLocation provides location,
                LocalWildModeAchievement provides achievement,
                LocalBackendTripGenerator provides backend,
                LocalTransitMap provides { data, _ -> lastMap = data },
            ) {
                RNDTransitTheme {
                    MainLayout(showTopBar = false, contentHandlesBarPadding = true) {
                        Router(backStack = backStack,
                            transportTypes = listOf(TransportType(TransportId("walk"), "Walk", false)),
                            transportRoutes = emptyList(), loadingError = false, shakeToOpenCompass = false,
                            onShakeToOpenCompassChange = {},
                        )
                    }
                }
            }
        }
        try {
            var time = 0L
            fun nodes() = scene.semanticsOwners.flatMap { descendants(it.rootSemanticsNode) }
            fun find(label: String) = nodes().firstOrNull { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true ||
                    node.config.getOrNull(SemanticsActions.OnClick)?.label == label
            }
            suspend fun render(millis: Long = 16L) {
                time += millis * 1_000_000L
                scene.render(time).close()
                delay(10)
            }
            suspend fun await(label: String, condition: () -> Boolean = { find(label) != null }) {
                withTimeout(8_000) {
                    while (!condition()) render()
                }
            }
            suspend fun click(label: String) {
                await(label)
                val target = assertNotNull(find(label))
                val action = generateSequence(target) { it.parent }
                    .firstNotNullOf { it.config.getOrNull(SemanticsActions.OnClick)?.action }
                assertTrue(action())
            }

            await("Generate trip")
            val planner = owner.viewModelStore.keys().mapNotNull { owner.viewModelStore[it] as? MainPlannerViewModel }.single()
            planner.setOrigin(origin)
            planner.setMinutes(37)
            planner.setWalkingPreference("Dash")
            delay(50)
            render()

            click("Generate trip")
            await("No walking route from this start")
            assertEquals(origin, request?.origin)
            assertEquals(37, request?.plannedMinutes)
            assertEquals("Dash", request?.walkingPreference)
            click("WILD MODE")
            await("37 min · Dash pace")
            click("Cancel search")
            await("Choose a new start")
            click("WILD MODE")
            await("End exploration")
            assertEquals(MainScreenKey, navigator.current)
            assertEquals(listOf(origin.point, destination), lastMap?.directionLine)
            assertNull(lastMap?.trip)
            assertNull(lastMap?.userPosition)
            assertNull(find("Simulate trip"))
            assertNull(store.activeTrip)

            click("Compass")
            await("Mystery destination")
            await("Bearing from starting point")
            assertEquals(CompassScreenKey, navigator.current)
            // Both views can remain composed until the Compass slide has covered Map.
            repeat(32) { render() }
            click("Show compass controls")
            await("Back to map")
            assertNull(find("Simulate trip"))

            debugMode.selectSimulation(true)
            await("Simulate trip")
            val initialDistance = origin.point.distanceMetersTo(destination).roundToInt()
            await("$initialDistance m")
            click("Simulate trip")
            await("Pause simulation")
            render(2_000)
            await("decreasing distance") { find("$initialDistance m") == null }
            click("Pause simulation")
            await("Simulate trip")
            assertEquals(CompassScreenKey, navigator.current)

            click("Back to map")
            await("partway along the direction line") {
                lastMap?.userPosition?.latitude?.let { it > origin.point.latitude && it < destination.latitude } == true
            }
            assertEquals(MainScreenKey, navigator.current)
            val pausedAt = lastMap?.userPosition
            repeat(32) { render() }
            assertEquals(pausedAt, lastMap?.userPosition)

            click("Simulate trip")
            await("Pause simulation")
            await("playback resumed from the paused position") { lastMap?.userPosition != pausedAt }
            render(10_000)
            await("Replay simulation")
            assertEquals(destination, lastMap?.userPosition)
            assertEquals(MainScreenKey, navigator.current)
            assertNull(store.activeTrip)
            assertTrue(store.state.value.completedTrips.isEmpty())
            assertFalse(achievement.earned)

            click("Replay simulation")
            await("playback restarted") { lastMap?.userPosition?.latitude?.let { it < destination.latitude } == true }
            debugMode.selectSimulation(false)
            await("live map restored") { lastMap?.userPosition == null && find("Pause simulation") == null }
            location.fix = LocationUpdate.Fix(destination, 10.0, Clock.System.now().toEpochMilliseconds() - 60_000)
            repeat(4) { render() }
            assertFalse(achievement.earned)
            location.fix = LocationUpdate.Fix(destination, 100.0, Clock.System.now().toEpochMilliseconds())
            repeat(4) { render() }
            assertFalse(achievement.earned)
            location.fix = LocationUpdate.Fix(destination, 10.0, Clock.System.now().toEpochMilliseconds())
            await("first Wild Mode achievement earned") { achievement.earned }
            click("End exploration")
            await("Generate trip")
            assertNull(store.activeTrip)
        } finally {
            scene.close()
            owner.viewModelStore.clear()
        }
    }
}
