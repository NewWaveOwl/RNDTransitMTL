package com.example.rnd_transit_mtl

import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.example.rnd_transit_mtl.View.current_trip.*
import com.example.rnd_transit_mtl.View.history.previews.reviewedHistoryPreviewTrip
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import java.io.ByteArrayInputStream
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.*

/** Exercises active/overview controls and explicit provider-error fixtures without inventing provider state. */
/** Samples intermediate frames so an instant jump cannot pass as animation. */
class ActiveMapMotionTest {
    /** Map-only pixels exclude the hint, attribution, recenter button and teal overlay. */
    @OptIn(ExperimentalComposeUiApi::class)
    private fun mapPixels(scene: ImageComposeScene, frameNanos: Long): IntArray =
        scene.render(frameNanos).use { image ->
            image.encodeToData()!!.use { data ->
                ByteArrayInputStream(data.bytes).use { input ->
                    ImageIO.read(input).getRGB(10, 180, 260, 45, null, 0, 260)
                }
            }
        }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun panelTracksTheFingerAndKeepsPartialHeightsWithoutTapOrReleaseSnapping() {
        val scene = ImageComposeScene(412, 720) {
            RNDTransitTheme {
                ActiveMapContent(reviewedHistoryPreviewTrip, 0.4f, true, {}, {})
            }
        }
        var time = 0L
        fun render(frames: Int = 40) { repeat(frames) { time += 16_000_000; scene.render(time).close() } }
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        fun nodes() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
        fun panel() = nodes().first {
            it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Trip progress panel") == true
        }
        fun handle() = nodes().first {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Trip panel handle") == true
        }
        fun drag(distance: Float, fromBody: Boolean = false, fastRelease: Boolean = false): Float {
            val start = if (fromBody) nodes().first {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text.startsWith("Current trip") } == true
            }.boundsInRoot.center else handle().boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, start, timeMillis = time / 1_000_000)
            for (step in 1..6) {
                time += if (fastRelease) 12_000_000L else 20_000_000L
                scene.sendPointerEvent(PointerEventType.Move,
                    start.copy(y = start.y + distance * step / 6),
                    timeMillis = time / 1_000_000)
                render(1)
            }
            val heightBeforeRelease = panel().boundsInRoot.height
            if (!fastRelease) time += 100_000_000L
            scene.sendPointerEvent(PointerEventType.Release,
                start.copy(y = start.y + distance), timeMillis = time / 1_000_000 + 1)
            render()
            if (!fastRelease) {
                assertEquals(heightBeforeRelease, panel().boundsInRoot.height, 1f, "A slow release must preserve the dragged height")
            }
            return heightBeforeRelease
        }
        try {
            render()
            val recenter = nodes().first {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Recenter on current position") == true
            }.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, recenter, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, recenter, timeMillis = time / 1_000_000 + 1)
            render(50)
            val cameraBeforePanelDrag = mapPixels(scene, time)
            val expandedBounds = panel().boundsInRoot
            val titleTop = nodes().first {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text.startsWith("Current trip") } == true
            }.boundsInRoot.top
            assertTrue(titleTop - expandedBounds.top < 40f, "The panel handle/header must stay compact")
            val point = handle().boundsInRoot.center
            assertNull(handle().config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick))
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
            render()
            assertEquals(expandedBounds.height, panel().boundsInRoot.height, "Tapping must not toggle the panel")
            val firstPartialHeight = drag(60f)
            assertTrue(firstPartialHeight < expandedBounds.height && firstPartialHeight > expandedBounds.height / 2)
            val secondPartialHeight = drag(40f, fromBody = true)
            assertTrue(secondPartialHeight < firstPartialHeight, "Dragging the panel body must also resize it")
            assertTrue(cameraBeforePanelDrag.contentEquals(mapPixels(scene, time)),
                "Resizing the panel must not pan, zoom, or recenter the map while follow is enabled")
            scene.render(time).use { image ->
                val folder = File("build/planner-previews").apply { mkdirs() }
                image.encodeToData()!!.use { File(folder, "Active-trip-partly-open.png").writeBytes(it.bytes) }
            }
            val raisedPartialHeight = drag(-35f)
            assertTrue(raisedPartialHeight > secondPartialHeight && raisedPartialHeight < expandedBounds.height)
            val collapsedHeight = drag(500f)
            assertTrue(collapsedHeight in 20f..28f, "Only the thin drag handle should remain above the bottom edge")
            assertEquals(720f, panel().boundsInRoot.bottom, 1f)
            assertTrue(handle().boundsInRoot.height >= 20f, "The handle must remain usable when fully collapsed")
            assertTrue(cameraBeforePanelDrag.contentEquals(mapPixels(scene, time)),
                "Collapsing the panel must leave the map camera in place")
            scene.render(time).use { image ->
                val folder = File("build/planner-previews").apply { mkdirs() }
                image.encodeToData()!!.use { File(folder, "Active-trip-collapsed-handle.png").writeBytes(it.bytes) }
            }
            assertTrue(drag(-65f) > collapsedHeight, "The same handle must pull the panel back up")
            drag(-400f)
            assertEquals(expandedBounds.height, panel().boundsInRoot.height, 1f)

            val beforeGlide = drag(70f, fastRelease = true)
            assertTrue(panel().boundsInRoot.height < beforeGlide - 20f, "The panel should keep moving after a flick")
            assertTrue(beforeGlide - panel().boundsInRoot.height <= 147f, "The glide should stay bounded")
            drag(-400f)
            assertTrue(nodes().any {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == "Finish trip" } == true
            })
        } finally { scene.close() }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun recenterMovesThroughIntermediateCameraFramesInsteadOfJumping() {
        val scene = ImageComposeScene(412, 720) {
            RNDTransitTheme { ActiveMapContent(reviewedHistoryPreviewTrip, 0.4f, true, {}, {}) }
        }
        var time = 0L
        fun render(frames: Int) { repeat(frames) { time += 16_000_000; scene.render(time).close() } }
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        try {
            render(30)
            val before = mapPixels(scene, time)
            val recenter = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.first {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Recenter on current position") == true
            }.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, recenter, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, recenter, timeMillis = time / 1_000_000 + 1)
            render(8)
            val during = mapPixels(scene, time)
            render(40)
            val after = mapPixels(scene, time)
            assertFalse(before.contentEquals(after), "The fixture must require a camera move")
            assertFalse(before.contentEquals(during), "Recentering must begin moving before its final frame")
            assertFalse(during.contentEquals(after), "Recentering must pass through intermediate positions")
        } finally { scene.close() }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun directionsDropDownThroughIntermediateHeightsAndRetractToTheSameCompactHint() {
        val scene = ImageComposeScene(360, 720) {
            RNDTransitTheme { ActiveMapContent(guidanceTestTrip(), 0f, true, {}, {}) }
        }
        var time = 0L
        fun render(frames: Int) { repeat(frames) { time += 16_000_000; scene.render(time).close() } }
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        fun hint() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.first {
            it.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick)?.label in
                setOf("Expand directions", "Collapse directions")
        }
        fun tapHint() {
            val point = hint().boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
        }
        try {
            render(24)
            val compact = hint().boundsInRoot
            tapHint()
            render(6)
            val dropping = hint().boundsInRoot
            render(24)
            val expanded = hint().boundsInRoot
            assertEquals(compact.top, expanded.top, "Expansion must stay attached to the top")
            assertTrue(dropping.height > compact.height && dropping.height < expanded.height,
                "The hint must visibly grow downward instead of jumping to full height")
            scene.render(time).use { image ->
                val folder = File("build/planner-previews").apply { mkdirs() }
                image.encodeToData()!!.use { File(folder, "Directions-drop-down-expanded.png").writeBytes(it.bytes) }
            }
            tapHint()
            render(6)
            val retracting = hint().boundsInRoot
            assertTrue(retracting.height > compact.height && retracting.height < expanded.height)
            render(24)
            assertEquals(compact.height, hint().boundsInRoot.height, 1f)
        } finally { scene.close() }
    }
}
