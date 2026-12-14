/*
 * Main author(s): Artiom (94%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.example.rnd_transit_mtl.View.main.components.RouteShapePanel
import com.example.rnd_transit_mtl.ViewModels.main.DEFAULT_ROUTE_SHAPE
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerViewModel
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

class RouteShapePanelTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun sliderChangesAndPersistsThePreferenceSeparatelyFromTheLegacyDraft() {
        val persisted = mutableListOf<Int>()
        val planner = MainPlannerViewModel(onRouteShapeChanged = { persisted.add(it) })
        val scene = ImageComposeScene(412, 221) {
            val preferences by planner.uiState.collectAsState()
            RNDTransitTheme { RouteShapePanel(preferences.routeShape, planner::setRouteShape, enabled = true, scale = 1f) }
        }
        var time = 0L
        fun render(frames: Int = 4) {
            repeat(frames) {
                time += 16_000_000L
                scene.render(time).close()
            }
        }
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        fun track() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.first {
            it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Route shape") == true
        }
        fun tap(x: Float) {
            val point = Offset(x, track().boundsInRoot.center.y)
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
            render()
        }
        fun verifyBadgesAndSave(name: String) {
            val folder = File("build/planner-previews").apply { mkdirs() }
            scene.render(time).use { image ->
                image.encodeToData()!!.use { data ->
                    val screenshot = ImageIO.read(data.bytes.inputStream())
                    val bounds = track().boundsInRoot
                    val badgeColor = 0xff98ca45.toInt()
                    val sampleTop = bounds.center.y.toInt() - 10
                    val straight = screenshot.getRGB(bounds.left.toInt() + 22, sampleTop, 20, 20, null, 0, 20)
                    val puzzled = screenshot.getRGB(bounds.right.toInt() - 42, sampleTop, 20, 20, null, 0, 20)
                    assertTrue(badgeColor in straight, "Straight badge should stay on the left of the slider")
                    assertTrue(badgeColor in puzzled, "Puzzled badge should stay on the right of the slider")
                    File(folder, name).writeBytes(data.bytes)
                }
            }
        }
        try {
            render()
            assertEquals(DEFAULT_ROUTE_SHAPE, planner.uiState.value.routeShape)
            assertEquals("Default", track().config[SemanticsProperties.StateDescription])
            verifyBadgesAndSave("Route-shape-default.png")

            val bounds = track().boundsInRoot
            tap(bounds.left + 1)
            assertEquals(0, planner.uiState.value.routeShape)
            verifyBadgesAndSave("Route-shape-straight.png")
            tap(bounds.right - 1)
            assertEquals(100, planner.uiState.value.routeShape)
            assertEquals(listOf(0, 100), persisted)
            verifyBadgesAndSave("Route-shape-puzzled.png")
            assertFalse("routeShape" in Json.encodeToJsonElement(planner.uiState.value).jsonObject)
        } finally {
            scene.close()
        }
    }
}
