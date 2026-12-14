/*
 * Main author(s): Artiom (92%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.model.ids.ZoneId
import com.example.rnd_transit_mtl.model.ids.TransportId
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.runtime.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Constraints
import com.example.rnd_transit_mtl.View.main.components.PlannerPreferenceBands
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerViewModel
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import java.io.File
import kotlin.test.*

/** Verifies As3-style click behavior and continuous expansion/collapse using rendered frames. */
class TransportDropdownInteractionTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun returningToGoWithBusAndBikeOpenKeepsBikeAtItsRestoredPosition() {
        var mounted by mutableStateOf(true)
        val vm = MainPlannerViewModel()
        val walk = TransportId("walk")
        val bike = TransportId("bike")
        val bus = TransportId("bus")
        val scene = ImageComposeScene(412, 1200) {
            RNDTransitTheme {
                if (mounted) LazyColumn(Modifier.fillMaxSize()) {
                    PlannerPreferenceBands(
                        scale = 1f,
                        transportTypes = listOf(TransportType(walk, "Walk", false),
                            TransportType(bike, "Bike", false), TransportType(bus, "Bus", true)),
                        selectedTransportIds = listOf(walk, bike, bus),
                        selectedZonesByTransport = mapOf(bus to listOf(ZoneId("A"))),
                        onToggleTransport = {}, onToggleZone = { _, _ -> },
                        walkingPreference = "Walk", selectedAttractionIds = emptyList(),
                        onWalkingPreferenceChange = {}, onToggleAttraction = {},
                        enabled = true, onOpenDetailedSettings = {},
                        expandedTransportId = bus, onExpandedTransportChange = {},
                        bikeSpeedKmh = vm.uiState.value.bikeSpeedKmh, onBikeSpeedChange = {}
                    )
                }
            }
        }
        var time = 0L
        fun frames(count: Int) {
            repeat(count) { time += 16_000_000L; scene.render(time).close() }
        }
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        fun bikeY(): Float = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.first {
            it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text.replace("\u2060", "") == "Biking speed - km/h" } == true
        }.boundsInRoot.top
        try {
            frames(40)
            val originalY = bikeY()
            mounted = false
            frames(2)
            mounted = true
            frames(2)
            assertEquals(originalY, bikeY(), "Restored Bus zones must reserve their full height immediately")
            frames(40)
            assertEquals(originalY, bikeY(), "Bike must stay still after returning to GO")
        } finally { scene.close() }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun clicksCloseSwitchAndKeepSelectionsWhileHeightAnimatesThroughIntermediateFrames() {
        var expanded by mutableStateOf<TransportId?>(null)
        val vm = MainPlannerViewModel()
        val scene = ImageComposeScene(412, 1000) {
            val draft by vm.uiState.collectAsState()
            RNDTransitTheme {
                LazyColumn(Modifier.fillMaxSize()) {
                    PlannerPreferenceBands(
                        scale = 1f,
                        transportTypes = listOf(TransportType(TransportId("walk"), "Walk", false), TransportType(TransportId("bike"), "Bike", false),
                            TransportType(TransportId("bus"), "Bus", true), TransportType(TransportId("metro"), "Metro", true),
                            TransportType(TransportId("train"), "Train", true), TransportType(TransportId("rem"), "REM", true)),
                        selectedTransportIds = draft.selectedTransportIds,
                        selectedZonesByTransport = MainPlannerViewModel.transitIds.associateWith { draft.zonesForTransport(it) },
                        onToggleTransport = { vm.toggleTransport(it, setOf(TransportId("walk"), TransportId("bike"))) },
                        onToggleZone = vm::toggleZone, walkingPreference = draft.walkingPreference,
                        bikeSpeedKmh = draft.bikeSpeedKmh, onBikeSpeedChange = vm::setBikeSpeedKmh,
                        selectedAttractionIds = draft.selectedAttractionIds, onWalkingPreferenceChange = vm::setWalkingPreference,
                        onToggleAttraction = vm::toggleAttraction, enabled = true, onOpenDetailedSettings = {},
                        expandedTransportId = expanded,
                        onExpandedTransportChange = { expanded = if (expanded == it) null else it })
                }
            }
        }
        var time = 0L
        fun frames(count: Int) { repeat(count) { time += 16_000_000L; scene.render(time).close(); Thread.sleep(3) } }
        fun click(x: Float, y: Float) {
            scene.sendPointerEvent(PointerEventType.Press, Offset(x, y), timeMillis = time / 1_000_000L)
            scene.sendPointerEvent(PointerEventType.Release, Offset(x, y), timeMillis = time / 1_000_000L + 1)
        }
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap { all(it) }
        fun textNode(label: String): SemanticsNode? = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.firstOrNull {
            // Word joiners keep units such as "km/h" on one line; they are invisible.
            it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text.replace("\u2060", "") == label } == true
        }
        fun clickLabel(vararg labels: String) {
            val point = assertNotNull(labels.firstNotNullOfOrNull(::textNode), labels.joinToString()).boundsInRoot.center
            click(point.x, point.y)
        }
        fun headingY(): Float = assertNotNull(textNode("Choose your pace")).boundsInRoot.top
        fun save(name: String) {
            val out = File("build/planner-previews").apply { mkdirs() }
            scene.render(time).use { image -> image.encodeToData()!!.use { File(out, name).writeBytes(it.bytes) } }
        }
        try {
            frames(20)
            listOf("Amble", "Walk", "Dash").forEach { pace ->
                val bounds = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.first {
                    it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == pace } == true &&
                        it.boundsInRoot.top > headingY()
                }.boundsInRoot
                click(bounds.center.x, bounds.center.y)
                frames(2)
                assertEquals(pace, vm.uiState.value.walkingPreference)
            }
            val closed = headingY()
            clickLabel("Bus")
            frames(5)
            val opening = headingY()
            save("Dropdown-opening.png")
            frames(10)
            val openingAfter240ms = headingY()
            frames(30)
            val open = headingY()
            assertTrue(openingAfter240ms > opening && openingAfter240ms < open,
                "The slower opening must still be progressing after 240 ms")
            assertEquals(TransportId("bus"), expanded)
            assertEquals(listOf(TransportId("walk")), vm.uiState.value.selectedTransportIds)
            assertTrue(opening > closed && opening < open, "Opening must pass smoothly through an intermediate height")
            clickLabel("ZONE B")
            frames(5)
            save("Zone-selection-filling-inward.png")
            frames(25)
            save("Zone-selection-filled.png")
            assertEquals(listOf(ZoneId("B")), vm.uiState.value.zonesForTransport(TransportId("bus")))
            clickLabel("Bus B", "Bus")
            frames(5)
            val closing = headingY()
            save("Dropdown-closing.png")
            frames(40)
            assertNull(expanded)
            assertTrue(closing > headingY() && closing < open, "Closing must pass smoothly through an intermediate height")
            assertEquals(listOf(TransportId("walk"), TransportId("bus")), vm.uiState.value.selectedTransportIds)
            assertEquals(listOf(ZoneId("B")), vm.uiState.value.zonesForTransport(TransportId("bus")))
            clickLabel("Bus B", "Bus")
            frames(40)
            clickLabel("Metro")
            frames(16)
            assertNotNull(textNode("Bus zones"), "Keep the old menu while it collapses")
            assertNull(textNode("Metro zones"), "Do not open the next menu before collapse finishes")
            val switchingDown = headingY()
            assertTrue(switchingDown > closed && switchingDown < open)
            frames(20)
            assertNull(textNode("Bus zones"))
            assertNotNull(textNode("Metro zones"))
            assertTrue(headingY() < switchingDown, "The new menu must start opening from the collapsed position")
            frames(40)
            assertEquals(TransportId("metro"), expanded)
            clickLabel("ZONE C")
            frames(5)
            assertEquals(listOf(ZoneId("C")), vm.uiState.value.zonesForTransport(TransportId("metro")))
            assertEquals(listOf(ZoneId("B")), vm.uiState.value.zonesForTransport(TransportId("bus")))
            save("Dropdown-switched-to-metro.png")
            clickLabel("Metro C", "Metro")
            frames(40)
            assertNull(expanded)

            // Unsupported modes use the disabled Figma chip and never open zone menus.
            clickLabel("Train")
            frames(40)
            assertNull(expanded)
            assertNull(textNode("Train zones"))
            clickLabel("REM")
            frames(40)
            assertNull(expanded)
            assertNull(textNode("REM zones"))
            assertFalse(TransportId("train") in vm.uiState.value.selectedTransportIds)
            assertFalse(TransportId("rem") in vm.uiState.value.selectedTransportIds)
            save("Disabled-transport-chips.png")
            clickLabel("Bus B", "Bus")
            frames(40)
            assertEquals(TransportId("bus"), expanded)
            assertNotNull(textNode("Bus zones"))
            assertEquals(listOf(ZoneId("B")), vm.uiState.value.zonesForTransport(TransportId("bus")))

            // Walking uses the exact same 500 ms motion in both directions.
            vm.setWalkingPreference("Dash")
            frames(2)
            fun attractionsY(): Float = assertNotNull(textNode("Make it your kind of random")).boundsInRoot.top
            val withWalking = attractionsY()
            clickLabel("Walk")
            frames(5)
            val walkingClosing = attractionsY()
            frames(10)
            val walkingClosingAfter240ms = attractionsY()
            frames(30)
            val withoutWalking = attractionsY()
            assertTrue(walkingClosing < withWalking && walkingClosing > withoutWalking)
            assertTrue(walkingClosingAfter240ms < walkingClosing && walkingClosingAfter240ms > withoutWalking)
            assertNull(textNode("Choose your pace"))
            assertNotNull(textNode("Bus zones"))
            clickLabel("Walk")
            frames(5)
            val walkingOpening = attractionsY()
            frames(10)
            val walkingOpeningAfter240ms = attractionsY()
            frames(30)
            assertTrue(walkingOpening > withoutWalking && walkingOpening < attractionsY())
            assertTrue(walkingOpeningAfter240ms > walkingOpening && walkingOpeningAfter240ms < attractionsY())
            assertEquals(withWalking, attractionsY())
            assertEquals("Dash", vm.uiState.value.walkingPreference)
            assertEquals(listOf(ZoneId("B")), vm.uiState.value.zonesForTransport(TransportId("bus")))

            // Bike uses the same opening motion, accepts taps and continuous drags, and keeps its value when hidden.
            expanded = null
            frames(40)
            val withoutBike = headingY()
            clickLabel("Bike")
            frames(5)
            val bikeOpening = headingY()
            frames(10)
            val bikeOpeningAfter240ms = headingY()
            frames(30)
            assertTrue(bikeOpening > withoutBike && bikeOpening < headingY())
            assertTrue(bikeOpeningAfter240ms > bikeOpening && bikeOpeningAfter240ms < headingY())
            fun bikeSlider() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.first {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Biking speed in kilometres per hour") == true
            }
            val track = bikeSlider().boundsInRoot
            click(track.left + 1, track.center.y)
            frames(2)
            assertEquals(8, vm.uiState.value.bikeSpeedKmh)
            scene.sendPointerEvent(PointerEventType.Press, Offset(track.left + 1, track.center.y), timeMillis = time / 1_000_000L)
            frames(2)
            scene.sendPointerEvent(PointerEventType.Move, Offset(track.center.x, track.center.y), timeMillis = time / 1_000_000L)
            frames(2)
            assertEquals(20, vm.uiState.value.bikeSpeedKmh)
            scene.sendPointerEvent(PointerEventType.Move, Offset(track.right - 1, track.center.y), timeMillis = time / 1_000_000L)
            frames(2)
            scene.sendPointerEvent(PointerEventType.Release, Offset(track.right - 1, track.center.y), timeMillis = time / 1_000_000L)
            frames(2)
            assertEquals(32, vm.uiState.value.bikeSpeedKmh)
            save("Bike-speed-32.png")
            vm.setBikeSpeedKmh(26)
            frames(2)
            assertNotNull(textNode("26 - speedy"))
            save("Bike-speed-26-design.png")
            vm.setBikeSpeedKmh(32)
            frames(2)
            val withBike = headingY()
            clickLabel("Bike")
            frames(5)
            val bikeClosing = headingY()
            frames(40)
            assertTrue(bikeClosing < withBike && bikeClosing > headingY())
            assertNull(textNode("Biking speed - km/h"))
            assertEquals(32, vm.uiState.value.bikeSpeedKmh)
            // Constrain the row so long summaries actually exceed the available button width.
            scene.constraints = Constraints.fixed(300, 1000)
            frames(10)
            fun chipBounds(label: String) = generateSequence(assertNotNull(textNode(label))) { it.parent }
                .first { it.config.getOrNull(SemanticsActions.OnClick) != null }.boundsInRoot
            val before = listOf("Walk", "Bike", "Bus B").map(::chipBounds)
            val walkingBefore = headingY()

            MainPlannerViewModel.transitIds.filter { it.value !in setOf("train", "rem") }.forEach { mode ->
                MainPlannerViewModel.zoneIds.forEach { zone ->
                    if (zone !in vm.uiState.value.zonesForTransport(mode)) vm.toggleZone(mode, zone)
                }
            }
            frames(10)
            MainPlannerViewModel.transitIds.filter { it.value !in setOf("train", "rem") }.forEach { mode ->
                val title = when (mode.value) { "bus" -> "Bus"; "metro" -> "Metro"; "train" -> "Train"; else -> "REM" }
                val label = "$title A, B, C, D"
                val node = assertNotNull(textNode(label), "Retain the full zone summary for accessibility")
                val layouts = mutableListOf<TextLayoutResult>()
                assertTrue(node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts) == true)
                assertFalse(layouts.single().didOverflowHeight, "Transport summaries must fit inside their buttons")
                if (mode == TransportId("metro")) {
                    assertTrue(layouts.single().lineCount > 1, "A long transport summary should wrap on a narrow phone")
                }
            }
            val after = listOf("Walk", "Bike", "Bus A, B, C, D").map(::chipBounds)
            assertEquals(before, after, "Selecting more zones must not resize the transport row")
            assertEquals(1, after.map { it.top to it.bottom }.distinct().size, "Transport chips must share a height")
            assertEquals(walkingBefore, headingY(), "Changing zones must not move the section below");

            save("Dropdown-all-zones-wrapped.png")
        } finally { scene.close() }
    }
}
