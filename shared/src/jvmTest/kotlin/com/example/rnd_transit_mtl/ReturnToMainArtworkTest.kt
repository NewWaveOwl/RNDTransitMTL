/*
 * Main author(s): Artiom (98%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.zIndex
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
import com.example.rnd_transit_mtl.View.main.PlannerOriginOverlay
import com.example.rnd_transit_mtl.data.authentication.LocalAuthRepository
import com.example.rnd_transit_mtl.layout.MainLayout
import com.example.rnd_transit_mtl.layout.SharedBottomBar
import com.example.rnd_transit_mtl.layout.MainViewTab
import com.example.rnd_transit_mtl.navigation.AboutScreenKey
import com.example.rnd_transit_mtl.navigation.CompassScreenKey
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.HistoryScreenKey
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.LocalTripNavigation
import com.example.rnd_transit_mtl.navigation.Navigator
import com.example.rnd_transit_mtl.navigation.ProfileScreenKey
import com.example.rnd_transit_mtl.navigation.Router
import com.example.rnd_transit_mtl.navigation.SettingsScreenKey
import com.example.rnd_transit_mtl.navigation.TogetherScreenKey
import com.example.rnd_transit_mtl.navigation.TripNavigation
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.TripsStore
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalSharedTransitMapHost
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield

/** Exercises the actual phone navigation and its stacking above route content. */
class ReturnToMainArtworkTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun phoneAccountPagesSlideOverTheMapWithOpaqueWhiteInsets() = runBlocking(Dispatchers.Main) {
        val owner = object : LifecycleOwner, ViewModelStoreOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this).apply {
                currentState = Lifecycle.State.RESUMED
            }
            override val viewModelStore = ViewModelStore()
        }
        val stack = NavBackStack<NavKey>(MainScreenKey)
        val navigator = Navigator(stack)
        val store = TripsStore(nowEpochMillis = { 2_000L })
        val navigation = TripNavigation(navigator, store)
        val map = Color.Magenta
        val account = GuestAuthRepository()
        val scene = ImageComposeScene(412, 720) {
            RNDTransitTheme {
                CompositionLocalProvider(
                    LocalNavigationEventDispatcherOwner provides rememberNavigationEventDispatcherOwner(parent = null),
                    LocalLifecycleOwner provides owner,
                    LocalViewModelStoreOwner provides owner,
                    LocalNavigator provides navigator,
                    LocalTripNavigation provides navigation,
                    LocalTripsStore provides store,
                    LocalAuthRepository provides account,
                    LocalSharedTransitMapHost provides { modifier, _ -> Box(modifier.background(map)) },
                ) {
                    MainLayout(contentHandlesBarPadding = true) {
                        Router(stack, null, null, loadingError = false, shakeToOpenCompass = false,
                            onShakeToOpenCompassChange = {})
                    }
                }
            }
        }
        var time = 0L
        suspend fun render(frames: Int) {
            repeat(frames) { yield(); time += 16_000_000L; scene.render(time).close() }
        }
        fun image() = scene.render(time + 1).use { image ->
            image.encodeToData()!!.use { data -> data.bytes.inputStream().use { ImageIO.read(it) } }
        }
        fun flatten(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::flatten)
        fun nodes() = scene.semanticsOwners.flatMap { flatten(it.rootSemanticsNode) }
        fun text(label: String) = nodes().first {
            it.config.getOrNull(SemanticsProperties.Text)?.any { value -> value.text == label } == true
        }
        fun profile() = nodes().first {
            it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Profile") == true
        }.boundsInRoot
        try {
            render(4)
            val white = Color.White.toArgb()
            suspend fun assertSlide(description: String) {
                repeat(35) {
                    render(1)
                    val frame = image()
                    assertEquals(TransitWhite.toArgb(), frame.getRGB(2, 695))
                    assertEquals(TransitWhite.toArgb(), frame.getRGB(409, 695))
                    if (frame.getRGB(2, 2) == map.toArgb() && frame.getRGB(409, 2) == white) return
                }
                error("Did not see the white page $description alongside the map")
            }
            for (destination in listOf(SettingsScreenKey, HistoryScreenKey, ProfileScreenKey, TogetherScreenKey)) {
                assertEquals(map.toArgb(), image().getRGB(2, 2))
                navigator.open(destination)
                assertEquals(destination, navigator.current)
                assertSlide("entering $destination")
                render(31)
                image().apply {
                    assertEquals(white, getRGB(2, 2))
                    assertEquals(white, getRGB(409, 2))
                    if (destination == TogetherScreenKey) {
                        val pixels = getRGB(0, 0, width, height, null, 0, width)
                        assertFalse(map.toArgb() in pixels, "The map is visible through Explore together")
                    } else {
                        assertEquals(white, getRGB(2, 600))
                    }
                    assertEquals(TransitWhite.toArgb(), getRGB(2, 695))
                }
                val label = when (destination) {
                    SettingsScreenKey -> "Shake to open Compass"
                    HistoryScreenKey -> "0 saved trips"
                    TogetherScreenKey -> "explore together"
                    else -> "Guest"
                }
                val before = text(label).boundsInRoot.top
                val island = profile()
                val scroller = nodes().first { it.config.getOrNull(SemanticsActions.ScrollBy) != null }
                assertTrue(scroller.config[SemanticsActions.ScrollBy].action!!.invoke(0f, 80f))
                render(35)
                val movement = before - text(label).boundsInRoot.top
                assertTrue(movement >= 75f, "$destination moved by $movement px")
                assertEquals(island, profile())
                assertTrue(navigation.back())
                assertSlide("exiting $destination")
                render(31)
            }
            assertTrue(navigation.openSection(ProfileScreenKey))
            render(35)
            val mapTab = Offset(65f, 680f)
            scene.sendPointerEvent(PointerEventType.Press, mapTab, timeMillis = time / 1_000_000L)
            scene.sendPointerEvent(PointerEventType.Release, mapTab, timeMillis = time / 1_000_000L + 1)
            render(35)
            assertEquals(MainScreenKey, navigator.current)
        } finally {
            scene.close()
            owner.viewModelStore.clear()
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun bottomBarDisablesUnimplementedViewsAndDispatchesMap() {
        var selected: MainViewTab? = null
        val scene = ImageComposeScene(380, 80) {
            RNDTransitTheme {
                SharedBottomBar(MainViewTab.Map, setOf(MainViewTab.Map), { selected = it })
            }
        }
        try {
            scene.render(0).use { image ->
                val out = File("build/planner-previews").apply { mkdirs() }
                image.encodeToData()!!.use { File(out, "Shared-bottom-bar.png").writeBytes(it.bytes) }
            }
            fun click(x: Float, time: Long) {
                scene.sendPointerEvent(PointerEventType.Press, Offset(x, 24f), timeMillis = time)
                scene.sendPointerEvent(PointerEventType.Release, Offset(x, 24f), timeMillis = time + 1)
            }
            click(190f, 1)
            click(316f, 3)
            assertNull(selected)
            click(63f, 5)
            assertEquals(MainViewTab.Map, selected)
        } finally { scene.close() }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun phoneProfileGesturesWorkAboveEachRoute() = runBlocking(Dispatchers.Main) {
        val navigator = Navigator(NavBackStack<NavKey>(MainScreenKey))
        val store = TripsStore(nowEpochMillis = { 2_000L })
        val navigation = TripNavigation(navigator, store)
        var originClicks = 0
        var routeClicks = 0
        val scene = ImageComposeScene(412, 720) {
            RNDTransitTheme {
                CompositionLocalProvider(
                    LocalNavigator provides navigator,
                    LocalTripNavigation provides navigation,
                    LocalTripsStore provides store,
                ) {
                    MainLayout(contentHandlesBarPadding = true) {
                        Box(Modifier.fillMaxSize().zIndex(10f).clickable { routeClicks++ }) {
                            if (navigator.current == MainScreenKey) {
                                PlannerOriginOverlay(true, 1f, "Canal de Lachine", null, true, { originClicks++ }, {})
                            } else {
                                Text("Route content")
                            }
                        }
                    }
                }
            }
        }
        var time = 0L
        suspend fun render(frames: Int = 34) {
            repeat(frames) { yield(); time += 16_000_000L; scene.render(time).close() }
        }
        fun snapshot(name: String) {
            val out = File("build/planner-previews").apply { mkdirs() }
            scene.render(time).use { image ->
                image.encodeToData()!!.use { File(out, name).writeBytes(it.bytes) }
            }
        }
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        fun control(label: String): SemanticsNode? = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.find {
            it.config.getOrNull(SemanticsProperties.Text)?.any { value -> value.text == label } == true ||
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true
        }
        fun visible(label: String) = control(label) != null
        fun frame() = scene.render(time + 1).use { image ->
            image.encodeToData()!!.use { data -> data.bytes.inputStream().use { ImageIO.read(it) } }
        }
        fun islandWidth(): Int {
            val frame = frame()
            val blue = (0 until frame.width).filter { frame.getRGB(it, 34) == TransitMain.toArgb() }
            return if (blue.isEmpty()) 0 else blue.last() - blue.first() + 1
        }
        fun startingPointPixels(): Int {
            val frame = frame()
            return (74..241).sumOf { x -> (17..55).count { y -> frame.getRGB(x, y) == TransitWhite.toArgb() } }
        }
        suspend fun tap(x: Float, y: Float, frames: Int = 34) {
            val point = Offset(x, y)
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000L)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000L + 1)
            render(frames)
        }
        fun profileCenter() = control("Profile")!!.boundsInRoot.center
        suspend fun holdProfile(frames: Int = 34) {
            val point = profileCenter()
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000L)
            delay(550)
            time += 550_000_000L
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000L)
            render(frames)
        }
        suspend fun dragProfile() {
            val point = profileCenter()
            val start = time / 1_000_000L
            val destination = point + Offset(-160f, 210f)
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = start)
            scene.sendPointerEvent(PointerEventType.Move, point + Offset(-80f, 105f), timeMillis = start + 16)
            render(1)
            scene.sendPointerEvent(PointerEventType.Move, destination, timeMillis = start + 32)
            scene.sendPointerEvent(PointerEventType.Release, destination, timeMillis = start + 33)
            render()
        }
        try {
            render()
            assertTrue(visible("Canal de Lachine"))
            snapshot("phone-navigation-map.png")
            tap(126f, 36f)
            assertEquals(1, originClicks)
            val wideWidth = islandWidth()
            tap(320f, 36f, frames = 15)
            assertEquals(SettingsScreenKey, navigator.current)
            val midWidth = islandWidth()
            assertTrue(midWidth in 80 until wideWidth, "Island width mid-transition: $midWidth, initial: $wideWidth")
            render()
            val originalCircle = profileCenter()
            assertFalse(visible("Open profile"))
            snapshot("phone-navigation-compact.png")

            holdProfile()
            assertEquals(SettingsScreenKey, navigator.current)
            assertTrue(visible("History"))
            assertFalse(visible("Open profile"))
            snapshot("phone-navigation-expanded.png")
            holdProfile()
            assertEquals(originalCircle, profileCenter())

            dragProfile()
            val parked = profileCenter()
            assertTrue(parked.x < originalCircle.x - 120f && parked.y > originalCircle.y + 160f)
            holdProfile(frames = 12)
            assertTrue(profileCenter().y in 37f..(parked.y - 1f))
            render()
            holdProfile()
            assertEquals(parked, profileCenter())

            tap(parked.x, parked.y, frames = 5)
            tap(parked.x, parked.y)
            delay(350)
            render()
            assertEquals(originalCircle, profileCenter())
            assertEquals(SettingsScreenKey, navigator.current)

            tap(originalCircle.x, originalCircle.y)
            delay(350)
            render()
            assertEquals(ProfileScreenKey, navigator.current)

            dragProfile()
            val parkedOnProfile = profileCenter()
            assertFalse(visible("History"))
            assertEquals("Expand navigation", control("Profile")!!.config[SemanticsActions.OnClick].label)
            tap(parkedOnProfile.x, parkedOnProfile.y, frames = 1)
            delay(350)
            render(12)
            assertTrue(profileCenter().y in 37f..(parkedOnProfile.y - 1f), "Profile should expand from the circle")
            render()
            assertEquals(ProfileScreenKey, navigator.current)
            assertTrue(visible("History"))
            holdProfile()
            assertEquals(parkedOnProfile, profileCenter())

            for (route in listOf(HistoryScreenKey, TogetherScreenKey, AboutScreenKey)) {
                navigator.open(route)
                render()
                assertEquals(parkedOnProfile, profileCenter())
                holdProfile(frames = 12)
                assertTrue(profileCenter().y in 37f..(parkedOnProfile.y - 1f), "$route should expand from the circle")
                render()
                assertFalse(visible("Open profile"))
            }
            val widenedSecondary = islandWidth()
            navigator.open(MainScreenKey)
            render(7)
            val entering = startingPointPixels()
            assertEquals(widenedSecondary, islandWidth())
            render()
            val settled = startingPointPixels()
            assertTrue(entering < settled, "Starting-point pixels during entry: $entering, settled: $settled")
            assertEquals(0, routeClicks)
            navigator.open(CompassScreenKey)
            render(1)
            assertFalse(visible("Profile"))
            assertFalse(visible("Settings"))
            assertEquals(0, islandWidth())
            render()
            tap(65f, 675f)
            assertEquals(MainScreenKey, navigator.current)
            assertEquals(wideWidth, islandWidth())
            assertTrue(visible("Canal de Lachine"))
            assertEquals(0, routeClicks)
            navigator.open(SettingsScreenKey)
            render()
            assertEquals(parkedOnProfile, profileCenter())
        } finally {
            scene.close()
        }
    }
}
