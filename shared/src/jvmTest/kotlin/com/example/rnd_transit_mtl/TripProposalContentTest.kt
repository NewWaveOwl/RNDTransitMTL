/*
 * Main author(s): Artiom (98%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import com.example.rnd_transit_mtl.View.history.previews.reviewedHistoryPreviewTrip
import com.example.rnd_transit_mtl.View.main.TripLoadingContent
import com.example.rnd_transit_mtl.View.main.TripProposalContent
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.TripSheetMinimumHeight
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import kotlin.test.assertEquals
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.ids.RouteId
import com.example.rnd_transit_mtl.model.ids.ZoneId
import com.example.rnd_transit_mtl.model.trip.TransitTiming
import com.example.rnd_transit_mtl.model.trip.LegNavigation
import com.example.rnd_transit_mtl.model.trip.RouteLeg
import com.example.rnd_transit_mtl.model.trip.TripTransportSnapshot
import com.example.rnd_transit_mtl.model.trip.TripRouteSnapshot
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/** Verifies the supplied loading/preview controls render and dispatch their separate actions. */
class TripProposalContentTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun loadingMapAcceptsGesturesWithoutChangingTheStartingPoint() {
        var mapData: TransitMapData? = null
        val scene = ImageComposeScene(412, 720) {
            CompositionLocalProvider(LocalTransitMap provides { data, _ ->
                SideEffect { mapData = data }
            }) {
                RNDTransitTheme { TripLoadingContent(30, "Walk", {}) }
            }
        }
        try {
            scene.render(16_000_000).close()
            val map = assertNotNull(mapData)
            assertTrue(map.interactive)
            assertTrue(map.browsing)
            assertEquals(null, map.onPick)
        } finally { scene.close() }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun previewAndSearchDragDownToTheHandleAndIgnoreTapsOnIt() {
        for (loading in listOf(true, false)) {
            val action = if (loading) "Cancel search" else "Start Trip"
            val scene = ImageComposeScene(412, 720) {
                CompositionLocalProvider(LocalTransitMap provides { _, modifier ->
                    Box(modifier.semantics { contentDescription = "Test map" })
                }) {
                    RNDTransitTheme {
                        if (loading) TripLoadingContent(30, "Walk", {})
                        else TripProposalContent(reviewedHistoryPreviewTrip, {}, {}, {})
                    }
                }
            }
            var time = 0L
            fun render(frames: Int = 1) {
                repeat(frames) { time += 16_000_000L; scene.render(time).close() }
            }
            fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
            fun nodes() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
            fun described(label: String) = nodes().first {
                it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true
            }
            fun primaryAction() = nodes().firstOrNull {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == action } == true
            }
            fun mapBottom() = described("Test map").boundsInRoot.bottom
            fun handle() = described("Trip panel handle")
            fun tapHandle() {
                val point = handle().boundsInRoot.center
                scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
                scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
                render(20)
            }
            fun drag(distance: Float, fastRelease: Boolean = false): Float {
                val start = handle().boundsInRoot.center
                scene.sendPointerEvent(PointerEventType.Press, start, timeMillis = time / 1_000_000)
                repeat(6) { step ->
                    time += if (fastRelease) 12_000_000L else 20_000_000L
                    scene.sendPointerEvent(PointerEventType.Move, start.copy(y = start.y + distance * (step + 1) / 6),
                        timeMillis = time / 1_000_000)
                    render()
                }
                val inDrag = mapBottom()
                if (!fastRelease) time += 100_000_000L
                scene.sendPointerEvent(PointerEventType.Release, start.copy(y = start.y + distance),
                    timeMillis = time / 1_000_000 + 1)
                render(20)
                if (!fastRelease) assertEquals(inDrag, mapBottom(), 1f)
                return inDrag
            }
            try {
                render(20)
                val expandedBottom = mapBottom()
                assertNotNull(primaryAction())
                assertEquals(null, handle().config.getOrNull(SemanticsActions.OnClick))
                tapHandle()
                assertEquals(expandedBottom, mapBottom(), 1f)

                val partialBottom = drag(42f)
                val collapsedBottom = drag(350f)
                assertTrue(partialBottom > expandedBottom && partialBottom < collapsedBottom)
                assertEquals(720f - TripSheetMinimumHeight.value, collapsedBottom, 1f)
                assertEquals(720f, handle().boundsInRoot.bottom, 1f)
                assertEquals(null, primaryAction())
                tapHandle()
                assertEquals(collapsedBottom, mapBottom(), 1f)

                assertTrue(drag(-350f) < collapsedBottom)
                assertEquals(expandedBottom, mapBottom(), 1f)
                assertNotNull(primaryAction())

                val beforeGlide = drag(60f, fastRelease = true)
                assertTrue(mapBottom() > beforeGlide + 8f, "The sheet should keep moving after a flick")
                assertTrue(mapBottom() - beforeGlide <= 147f, "The glide should stay bounded")
            } finally { scene.close() }
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun walkingOnlyPreviewSummarizesEveryWalkInOneRow() {
        val walk = TransportId("walk")
        val base = reviewedHistoryPreviewTrip
        val start = base.origin.point
        val end = base.destination.point
        val middle = GeoPoint((start.latitude + end.latitude) / 2, (start.longitude + end.longitude) / 2)
        val trip = base.copy(
            legs = listOf(
                RouteLeg.straightLine(walk, start, middle, durationSeconds = 55),
                RouteLeg.straightLine(walk, middle, end, durationSeconds = 135),
            ),
            selectedTransports = listOf(TripTransportSnapshot(walk, "Walking", false)),
            selectedRoutes = emptyList(),
        )
        val scene = ImageComposeScene(412, 720) {
            RNDTransitTheme { TripProposalContent(trip, {}, {}, {}) }
        }
        try {
            repeat(8) { scene.render((it + 1) * 16_000_000L).close() }
            fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
            val texts = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
                .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
            assertEquals(1, texts.count { it == "Walking" })
            assertTrue("4 min" in texts)
            assertFalse("1 min" in texts || "3 min" in texts)
        } finally { scene.close() }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun mobilePreviewHidesOnlyShortWalkingRows() {
        val base = reviewedHistoryPreviewTrip
        val start = base.origin.point
        val end = base.destination.point
        val firstStop = GeoPoint((2 * start.latitude + end.latitude) / 3, (2 * start.longitude + end.longitude) / 3)
        val secondStop = GeoPoint((start.latitude + 2 * end.latitude) / 3, (start.longitude + 2 * end.longitude) / 3)
        val walk = TransportId("walk")
        val bike = TransportId("bike")
        val trip = base.copy(
            legs = listOf(
                RouteLeg.straightLine(walk, start, firstStop, durationSeconds = 60),
                RouteLeg.straightLine(walk, firstStop, secondStop, durationSeconds = 120),
                RouteLeg.straightLine(bike, secondStop, end, durationSeconds = 60),
            ),
            selectedTransports = listOf(TripTransportSnapshot(walk, "Walking", false), TripTransportSnapshot(bike, "Bike", false)),
            selectedRoutes = emptyList(),
        )
        var started = false
        var elapsed = 0L
        val scene = ImageComposeScene(412, 720) {
            RNDTransitTheme { TripProposalContent(trip, { started = true }, {}, {}) }
        }
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        fun nodes() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
        fun texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
        fun render(frames: Int = 3) {
            repeat(frames) {
                elapsed += 16_000_000L
                scene.render(elapsed).close()
            }
        }
        try {
            render()
            // Rows show the walk mode's name from its id ("Walk"), not the stored "Walking" label.
            assertEquals(1, texts().count { it == "Walk" })
            assertEquals(1, texts().count { it == "1 min" })
            assertTrue("Bike" in texts())
            assertTrue(trip.title in texts())
            assertTrue(texts().any { it.contains(" min (") })
            assertTrue("Edit settings" in texts())
            val start = nodes().first {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == "Start Trip" } == true &&
                    it.config.getOrNull(SemanticsActions.OnClick) != null
            }
            start.config[SemanticsActions.OnClick].action?.invoke()
            assertTrue(started)
        } finally { scene.close() }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test fun transitPreviewShowsOneCompactDepartureRowWithoutDiagnostics() {
        val bus = TransportId("bus")
        val route = RouteId("bus:411")
        val now = Clock.System.now()
        val departure = now + 20.minutes
        val timing = TransitTiming(
            departure.toString(), (departure + 15.minutes).toString(),
            receivedAt = now.toEpochMilliseconds(), alerts = listOf("Test service alert"),
            departureDelay = "PT1M", arrivalDelay = "PT2M")
        val trip = reviewedHistoryPreviewTrip.copy(
            legs = reviewedHistoryPreviewTrip.legs.map { it.copy(transportId = bus, routeId = route,
                transitTiming = timing, navigation = LegNavigation("411")) },
            selectedTransports = listOf(TripTransportSnapshot(bus, "Bus", true)),
            selectedRoutes = listOf(TripRouteSnapshot(route, bus, "411")),
            selectedZoneIds = listOf(ZoneId("A")),
            selectedZonesByTransport = emptyMap())
        val scene = ImageComposeScene(412, 720) {
            RNDTransitTheme { TripProposalContent(trip, {}, {}, {}) }
        }
        try {
            repeat(8) { scene.render((it + 1) * 16_000_000L).close() }
            fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
            val texts = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
                .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
            assertEquals(1, texts.count { it.matches(Regex("Bus 411 in [0-9]+ min \\([0-9]{2}:[0-9]{2}\\)")) })
            assertEquals(1, texts.count { it == "Start Trip" })
            assertFalse(texts.any { it.contains("delay", true) || it.contains("alert", true) || it.startsWith("Scheduled:") })
            scene.render(160_000_000L).use { image ->
                val folder = File("build/planner-previews").apply { mkdirs() }
                image.encodeToData()!!.use { File(folder, "Trip-proposal-compact-transit.png").writeBytes(it.bytes) }
            }
        } finally { scene.close() }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun loadingAndProposalActionsRemainSeparate() {
        var loading by mutableStateOf(true)
        var proposal by mutableStateOf(reviewedHistoryPreviewTrip)
        val events = mutableListOf<String>()
        val scene = ImageComposeScene(412, 720) {
            RNDTransitTheme {
                if (loading) TripLoadingContent(30, "Walk", { events += "cancel" })
                else TripProposalContent(proposal,
                    { events += "start:${proposal.title}" }, { events += "another" }, { events += "edit" },
                    onRename = { proposal = proposal.copy(title = it) })
            }
        }
        var time = 0L
        fun render(name: String) {
            repeat(3) { time += 16_000_000; scene.render(time).close() }
            time += 16_000_000
            scene.render(time).use { image ->
                val folder = File("build/planner-previews").apply { mkdirs() }
                image.encodeToData()!!.use { File(folder, name).writeBytes(it.bytes) }
            }
        }
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        fun click(label: String) {
            val node = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.first {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == label } == true
            }
            val point = node.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
        }
        try {
            render("Trip-loading.png")
            val progress = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.firstOrNull {
                it.config.getOrNull(SemanticsProperties.ProgressBarRangeInfo) == ProgressBarRangeInfo.Indeterminate
            }
            assertNotNull(progress)
            val firstFrame = File("build/planner-previews/Trip-loading.png").readBytes()
            time += 600_000_000
            render("Trip-loading-moving.png")
            assertFalse(firstFrame.contentEquals(File("build/planner-previews/Trip-loading-moving.png").readBytes()))
            click("Cancel search")
            loading = false
            render("Trip-proposal.png")
            val texts = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
                .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }
                .map { it.text }
            assertFalse(reviewedHistoryPreviewTrip.description in texts)
            assertFalse("Trip destination" in texts)
            assertFalse("Starting point" in texts)
            assertFalse(texts.any { it.contains("#${proposal.id.value.takeLast(3)}") })
            assertEquals(1, texts.count { it == "Walking" })
            assertEquals(1, texts.count { it == "30 min" })
            assertFalse("Bus" in texts)
            val editor = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.first {
                it.config.getOrNull(SemanticsActions.SetText) != null
            }
            assertEquals(proposal.title, editor.config[SemanticsProperties.EditableText].text)
            editor.config[SemanticsActions.SetText].action?.invoke(AnnotatedString("  Evening walk  "))
            render("Trip-proposal-name-draft.png")
            assertEquals("Evening walk", proposal.title)
            click("Generate another")
            click("Edit settings")
            click("Start Trip")
            assertEquals(listOf("cancel", "another", "edit", "start:Evening walk"), events)
        } finally { scene.close() }
    }
}
