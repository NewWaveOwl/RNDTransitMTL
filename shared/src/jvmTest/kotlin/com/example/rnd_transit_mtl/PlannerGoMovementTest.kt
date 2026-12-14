/*
 * Main author(s): Artiom (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.example.rnd_transit_mtl.View.main.FigmaOriginMap
import com.example.rnd_transit_mtl.View.main.MainPlannerContent
import com.example.rnd_transit_mtl.layout.MainLayout
import com.example.rnd_transit_mtl.layout.aboveNavigationBar
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.trip.TripPoint
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.LocalTripNavigation
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.Navigator
import com.example.rnd_transit_mtl.navigation.TripNavigation
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.TripsStore
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import java.io.File
import kotlin.test.*

/** Verifies GO is a larger handle for the preferences sheet without taking over its controls. */
@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class PlannerGoMovementTest {
    @Test
    fun expandingPhonePreferencesPushesTheIslandOffscreen() = runBlocking(Dispatchers.Main) {
        val navigator = Navigator(NavBackStack<NavKey>(MainScreenKey))
        val store = TripsStore(nowEpochMillis = { 0L })
        val navigation = TripNavigation(navigator, store)
        var goActions = 0
        val scene = ImageComposeScene(412, 800) {
            RNDTransitTheme {
                CompositionLocalProvider(
                    LocalNavigator provides navigator,
                    LocalTripNavigation provides navigation,
                    LocalTripsStore provides store,
                ) {
                    MainLayout(contentHandlesBarPadding = true) {
                        MainPlannerContent(30, {}, emptyList(), listOf(TransportId("walk")), emptyMap(),
                            {}, { _, _ -> }, "Amble", 18, {}, emptyList(), {}, {}, "", "GO", true, true,
                            null, null, { goActions++ }, {}, modifier = Modifier.aboveNavigationBar())
                    }
                }
            }
        }
        var time = 0L
        suspend fun render(frames: Int = 38) {
            repeat(frames) { yield(); time += 16_000_000; scene.render(time).close() }
        }
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        fun control(label: String) = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.firstOrNull {
            it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true
        }
        fun moveSheet(action: String) {
            assertTrue(control("Trip preferences")!!.config[SemanticsActions.CustomActions].first { it.label == action }.action())
        }
        try {
            render()
            val initial = assertNotNull(control("Return to Main")).boundsInRoot
            val handle = control("Trip preferences")!!.boundsInRoot.center
            val goTop = control("GO")!!.boundsInRoot.top
            val halfway = handle + Offset(0f, 42f - goTop)
            scene.sendPointerEvent(PointerEventType.Press, handle, timeMillis = time / 1_000_000L)
            scene.sendPointerEvent(PointerEventType.Move, halfway, timeMillis = time / 1_000_000L + 12)
            render(2)
            assertTrue(assertNotNull(control("Return to Main")).boundsInRoot.bottom < initial.bottom)
            val upperStop = halfway + Offset(0f, -110f)
            scene.sendPointerEvent(PointerEventType.Move, upperStop, timeMillis = time / 1_000_000L + 12)
            render(10)
            scene.sendPointerEvent(PointerEventType.Release, upperStop, timeMillis = time / 1_000_000L + 1)
            render()
            assertNull(control("Return to Main"))
            val go = control("GO")!!.boundsInRoot
            assertTrue(go.top < initial.bottom)
            scene.sendPointerEvent(PointerEventType.Press, go.center, timeMillis = time / 1_000_000L)
            scene.sendPointerEvent(PointerEventType.Release, go.center, timeMillis = time / 1_000_000L + 1)
            render()
            assertEquals(1, goActions)

            moveSheet("Collapse preferences")
            render()
            assertEquals(initial, control("Return to Main")!!.boundsInRoot)
        } finally { scene.close() }
    }

    @Test
    fun pullingGoMovesThePreferencesSheetAndPreservesItsControlsAfterResize() = runBlocking(Dispatchers.Main) {
        var width by mutableStateOf(412)
        var height by mutableStateOf(800)
        var enabled by mutableStateOf(true)
        var minutes by mutableStateOf(30)
        var goActions = 0
        val scene = ImageComposeScene(1000, 900) {
            RNDTransitTheme {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
                    MainPlannerContent(minutes, { minutes = it }, emptyList(), listOf(TransportId("walk")),
                        emptyMap(), {}, { _, _ -> }, "Amble", 18, {}, emptyList(), {}, {}, "", "GO",
                        true, enabled, null, null, { goActions++ }, {},
                        modifier = Modifier.size(width.dp, height.dp))
                }
            }
        }
        var time = 0L
        suspend fun render(frames: Int = 38) {
            repeat(frames) { yield(); time += 16_000_000; scene.render(time).close() }
        }
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        fun nodes() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
        fun control(description: String) = nodes().first {
            it.config.getOrNull(SemanticsProperties.ContentDescription)?.any { text -> text.startsWith(description) } == true
        }
        fun text(label: String) = nodes().first {
            it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == label } == true
        }
        fun action(label: String): Boolean = control("Trip preferences").config[SemanticsActions.CustomActions]
            .first { it.label == label }.action()
        fun tap(point: Offset) {
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
        }
        suspend fun drag(from: Offset, amount: Offset) {
            scene.sendPointerEvent(PointerEventType.Press, from, timeMillis = time / 1_000_000)
            repeat(4) { index ->
                scene.sendPointerEvent(PointerEventType.Move, from + amount * ((index + 1) / 4f),
                    timeMillis = time / 1_000_000 + 10)
                render()
            }
            scene.sendPointerEvent(PointerEventType.Release, from + amount, timeMillis = time / 1_000_000 + 1)
            render()
        }
        suspend fun flick(from: Offset, dy: Float): Float {
            val start = time / 1_000_000
            scene.sendPointerEvent(PointerEventType.Press, from, timeMillis = start)
            repeat(4) { step ->
                val position = from + Offset(0f, dy * (step + 1) / 4f)
                scene.sendPointerEvent(PointerEventType.Move, position, timeMillis = start + (step + 1) * 12L)
            }
            time += 48_000_000L
            render(1)
            val beforeGlide = control("Trip preferences").boundsInRoot.top
            scene.sendPointerEvent(PointerEventType.Release, from + Offset(0f, dy), timeMillis = time / 1_000_000L + 1)
            render()
            return beforeGlide
        }
        try {
            render()
            val original = control("GO").boundsInRoot
            val originalSheetTop = control("Trip preferences").boundsInRoot.top
            drag(text("I have").boundsInRoot.center, Offset(-40f, -180f))
            val moved = control("GO").boundsInRoot
            val movedSheetTop = control("Trip preferences").boundsInRoot.top
            assertTrue(movedSheetTop < originalSheetTop - 60f, "Dragging GO must open the teal preferences sheet")
            assertTrue(moved.top < original.top - 60f, "GO must follow the same sheet")
            assertEquals(original.left, moved.left, 1f, "GO stays horizontally aligned with the panel")
            assertEquals(30, minutes)
            assertEquals(0, goActions)

            drag(control("Planned time:").boundsInRoot.center, Offset(0f, -75f))
            assertTrue(minutes > 30)
            assertEquals(moved, control("GO").boundsInRoot)
            assertEquals(movedSheetTop, control("Trip preferences").boundsInRoot.top, 1f)
            val previousMinutes = minutes
            tap(control("Increase planned time").boundsInRoot.center)
            render()
            assertTrue(minutes > previousMinutes)
            tap(control("GO").boundsInRoot.center)
            render()
            assertEquals(1, goActions)
            assertTrue(control("Trip preferences").config[SemanticsActions.RequestFocus].action!!.invoke())
            assertTrue(scene.sendKeyEvent(KeyEvent(Key.MoveHome, KeyEventType.KeyDown)))
            render()
            assertEquals("Collapsed", control("Trip preferences").config[SemanticsProperties.StateDescription])
            assertTrue(scene.sendKeyEvent(KeyEvent(Key.DirectionUp, KeyEventType.KeyDown)))
            render()
            assertEquals("Preferences", control("Trip preferences").config[SemanticsProperties.StateDescription])
            assertTrue(scene.sendKeyEvent(KeyEvent(Key.MoveEnd, KeyEventType.KeyDown)))
            render()
            assertEquals("Preferences", control("Trip preferences").config[SemanticsProperties.StateDescription])
            val expandedSheetTop = control("Trip preferences").boundsInRoot.top
            val beforeGlide = flick(text("Trip type").boundsInRoot.center, 95f)
            val partialTop = control("Trip preferences").boundsInRoot.top
            assertTrue(partialTop > beforeGlide + 20f, "A fast release should glide beyond the drag position")
            assertTrue(partialTop < expandedSheetTop + 260f, "Momentum should stay bounded")
            assertEquals("Partially open", control("Trip preferences").config[SemanticsProperties.StateDescription])
            drag(text("I have").boundsInRoot.center, Offset(0f, -35f))
            val slightlyHigher = control("Trip preferences").boundsInRoot.top
            assertTrue(slightlyHigher in (partialTop - 36f)..(partialTop - 5f))
            render()
            assertEquals(slightlyHigher, control("Trip preferences").boundsInRoot.top, 1f)
            flick(text("I have").boundsInRoot.center, -250f)
            assertEquals("Preferences", control("Trip preferences").config[SemanticsProperties.StateDescription])
            assertEquals(expandedSheetTop, control("Trip preferences").boundsInRoot.top, 1f)
            assertTrue(action("Collapse preferences"))
            render()

            for ((newWidth, newHeight) in listOf(720 to 300, 320 to 480, 320 to 160, 412 to 800)) {
                width = newWidth
                height = newHeight
                render()
                val bounds = control("GO").boundsInRoot
                assertTrue(bounds.left >= 0f && bounds.top >= 0f, "$newWidth x $newHeight: $bounds")
                assertTrue(bounds.right <= width + 1f && bounds.bottom <= height + 1f, "$newWidth x $newHeight: $bounds")
                tap(control("GO").boundsInRoot.center)
                render()
                if (newHeight == 160) scene.render(time + 1).use { image ->
                    val folder = File("build/planner-previews").apply { mkdirs() }
                    image.encodeToData()!!.use { File(folder, "GO-sheet-short-window.png").writeBytes(it.bytes) }
                }
            }
            assertEquals(5, goActions)
            val beforeDisabled = control("GO").boundsInRoot
            val beforeDisabledSheetTop = control("Trip preferences").boundsInRoot.top
            enabled = false
            render()
            assertFalse(action("Expand preferences"))
            assertFalse(action("Collapse preferences"))
            drag(text("I have").boundsInRoot.center, Offset(0f, -100f))
            assertEquals(beforeDisabled, control("GO").boundsInRoot)
            assertEquals(beforeDisabledSheetTop, control("Trip preferences").boundsInRoot.top, 1f)
            scene.render(time + 1).use { image ->
                val folder = File("build/planner-previews").apply { mkdirs() }
                image.encodeToData()!!.use { File(folder, "GO-sheet-handle.png").writeBytes(it.bytes) }
            }
        } finally { scene.close() }
    }

    @Test
    fun panningOrHoldingTheBrowsingMapDoesNotStageAPoint() = runBlocking(Dispatchers.Main) {
        var picked: TripPoint? = null
        val scene = ImageComposeScene(412, 716) {
            RNDTransitTheme {
                FigmaOriginMap(null, Modifier.fillMaxSize(), onTap = { picked = it })
            }
        }
        var time = 0L
        suspend fun render() {
            repeat(4) { yield(); time += 16_000_000; scene.render(time).close() }
        }
        try {
            render()
            scene.sendPointerEvent(PointerEventType.Press, Offset(100f, 150f), timeMillis = 100)
            scene.sendPointerEvent(PointerEventType.Move, Offset(150f, 180f), timeMillis = 150)
            scene.sendPointerEvent(PointerEventType.Move, Offset(220f, 190f), timeMillis = 200)
            scene.sendPointerEvent(PointerEventType.Release, Offset(220f, 190f), timeMillis = 201)
            render()
            assertNull(picked)
            scene.sendPointerEvent(PointerEventType.Press, Offset(100f, 150f), timeMillis = 300)
            scene.sendPointerEvent(PointerEventType.Release, Offset(100f, 150f), timeMillis = 1800)
            render()
            assertNull(picked)
            scene.sendPointerEvent(PointerEventType.Press, Offset(100f, 150f), timeMillis = 1900)
            scene.sendPointerEvent(PointerEventType.Release, Offset(100f, 150f), timeMillis = 1901)
            render()
            assertNotNull(picked)
            Unit
        } finally { scene.close() }
    }
}
