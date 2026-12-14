/*
 * Main author(s): Artiom (83%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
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
import com.example.rnd_transit_mtl.View.compass.AutomaticCompassExchange
import com.example.rnd_transit_mtl.View.compass.LocalCompassHeadings
import com.example.rnd_transit_mtl.ViewModels.compass.CompassHeading
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerViewModel
import com.example.rnd_transit_mtl.data.generation.BackendGenerationRequest
import com.example.rnd_transit_mtl.data.generation.BackendGenerationResponse
import com.example.rnd_transit_mtl.data.generation.BackendTripGenerator
import com.example.rnd_transit_mtl.data.generation.LocalBackendTripGenerator
import com.example.rnd_transit_mtl.layout.MainLayout
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.navigation.CompassScreenKey
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.LocalTripNavigation
import com.example.rnd_transit_mtl.navigation.LocalTripShakeEffect
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.Navigator
import com.example.rnd_transit_mtl.navigation.Router
import com.example.rnd_transit_mtl.navigation.TripNavigation
import com.example.rnd_transit_mtl.state.debug.DebugModeState
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.TripsStore
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalSharedTransitMapHost
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

/** Exercises manual, shake and external compass launches. */
@OptIn(ExperimentalComposeUiApi::class)
class CompassGenerationFlowTest {
    @Test
    fun compassCancelsThenStartsAMysteryTripWithTheMapDraft() = exerciseCompassGeneration(shakeToStart = false)

    @Test
    fun idleShakeOpensCompassAndStartsOneRandomizedTrip() = exerciseCompassGeneration(shakeToStart = true)

    @Test
    fun deepLinkStartsOneRandomizedTripAndReturnsItsFirstFreshHeading() =
        exerciseCompassGeneration(shakeToStart = false, externalLaunch = true)

    @Test
    fun deepLinkIgnoresHeadingAfterSelectedTripIsCancelled() =
        exerciseCompassGeneration(shakeToStart = false, externalLaunch = true, cancelBeforeHeading = true)

    private fun exerciseCompassGeneration(
        shakeToStart: Boolean,
        externalLaunch: Boolean = false,
        cancelBeforeHeading: Boolean = false,
    ) = runBlocking(Dispatchers.Main) {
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
        var shakeEnabled by mutableStateOf(false)
        var shake: (() -> Unit)? = null
        var requestExternalTrip by mutableStateOf(false)
        val headings = MutableStateFlow<CompassHeading?>(CompassHeading(25.0, 1L, reliable = true))
        val returnedHeadings = mutableListOf<Double?>()
        val scene = ImageComposeScene(412, 892) {
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides rememberNavigationEventDispatcherOwner(parent = null),
                LocalLifecycleOwner provides owner,
                LocalViewModelStoreOwner provides owner,
                LocalNavigator provides navigator,
                LocalTripNavigation provides navigation,
                LocalTripsStore provides store,
                LocalCompassHeadings provides headings,
                LocalDebugModeState provides debugMode,
                LocalBackendTripGenerator provides backend,
                LocalTripShakeEffect provides { _, onShake -> SideEffect { shake = onShake } },
                LocalTransitMap provides { _, _ -> },
                LocalSharedTransitMapHost provides { modifier, _ ->
                    Box(modifier.onSizeChanged { mapHeights += it.height })
                },
            ) {
                RNDTransitTheme {
                    if (requestExternalTrip) AutomaticCompassExchange(store) { returnedHeadings += it }
                    MainLayout(showTopBar = false, contentHandlesBarPadding = true) {
                        Router(
                            backStack = backStack,
                            transportTypes = listOf(TransportType(TransportId("walk"), "Walk", false)),
                            transportRoutes = emptyList(),
                            loadingError = false,
                            shakeToOpenCompass = shakeEnabled,
                            onShakeToOpenCompassChange = {},
                            requestRandomCompassTrip = requestExternalTrip,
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
            if (shakeToStart || externalLaunch) {
                assertNull(shake)
                assertNull(store.activeTrip)
                if (externalLaunch) {
                    requestExternalTrip = true
                } else {
                    shakeEnabled = true
                    await("shake listener") { shake != null }
                    repeat(2) { assertNotNull(shake).invoke() }
                }

                await("Compass search") { navigator.current == CompassScreenKey && find("Cancel search") != null }
                val request = withTimeout(2_000) { requests.receive() }
                assertTrue(request.plannedMinutes in 20..60 step 5)
                assertTrue(request.walkingPreference in MainPlannerViewModel.walkingPreferences)
                assertEquals(origin, request.origin)
                assertEquals(37, model.uiState.value.minutes)
                assertTrue(returnedHeadings.isEmpty())

                routeReady.complete(Unit)
                await("active randomized trip") { store.activeTrip != null && find("Cancel search") == null }
                assertEquals(destination, store.activeTrip?.destination)
                assertEquals(request.plannedMinutes, store.activeTrip?.plannedMinutes)
                assertEquals(listOf(MainScreenKey, CompassScreenKey), backStack.toList())
                assertTrue(requests.tryReceive().isFailure)
                if (externalLaunch) {
                    assertTrue(returnedHeadings.isEmpty())
                    if (cancelBeforeHeading) {
                        val id = assertNotNull(store.activeTrip).id
                        assertEquals(com.example.rnd_transit_mtl.state.trip.TripActionResult.Applied, store.cancel(id))
                        render()
                    }
                    headings.value = CompassHeading(
                        123.0, Clock.System.now().toEpochMilliseconds(), reliable = true, lowAccuracy = true,
                    )
                    if (cancelBeforeHeading) {
                        repeat(5) { render() }
                        assertTrue(returnedHeadings.isEmpty())
                        return@runBlocking
                    }
                    await("heading returned") { returnedHeadings.isNotEmpty() }
                    headings.value = CompassHeading(222.0, Clock.System.now().toEpochMilliseconds(), reliable = true)
                    render()
                    assertEquals(listOf<Double?>(123.0), returnedHeadings)
                }
                return@runBlocking
            }
            val mapHeight = mapHeights.single()
            val leftMapColor = imageAtCurrentFrame().getRGB(1, 150)
            click("Compass")
            var sawCompassSlideAboveMenu = false
            repeat(32) { frame ->
                render()
                if (frame in 7..23 && frame % 4 == 3) {
                    val image = imageAtCurrentFrame()
                    assertEquals(TransitWhite.toArgb(), image.getRGB(1, 891))
                    assertEquals(TransitWhite.toArgb(), image.getRGB(410, 891))
                    sawCompassSlideAboveMenu = sawCompassSlideAboveMenu || (
                        image.getRGB(1, 150) == leftMapColor &&
                            image.getRGB(410, 150) == TransitComplementary.toArgb()
                        )
                }
            }
            await("37 min · Walk · From your trip preferences")
            assertTrue(sawCompassSlideAboveMenu)
            assertEquals(TransitWhite.toArgb(), imageAtCurrentFrame().getRGB(410, 891))
            assertEquals(setOf(mapHeight), mapHeights, "The slide must preserve the map viewport.")
            doubleTapDial()
            delay(350)
            render()
            assertNull(find("Open map"))
            click("Show controls")
            await("revealed controls") { find("Hide controls") != null && find("Open map") != null }
            click("Hide controls")
            await("hidden controls") { find("Show controls") != null && find("Open map") == null }

            click("GO")
            await("Looking around...")
            assertEquals(37, withTimeout(2_000) { requests.receive() }.plannedMinutes)
            click("Cancel search")
            await("cancelled search") { navigator.current == MainScreenKey && find("Cancel search") == null }
            assertNull(store.activeTrip)

            click("Compass")
            await("Ready to explore?")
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

            click("Show controls")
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
}
