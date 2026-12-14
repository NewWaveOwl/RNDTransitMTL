/*
 * Main author(s): Artiom (69%), Jimmy (31%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import com.example.rnd_transit_mtl.View.current_trip.TripCompletionContent
import com.example.rnd_transit_mtl.View.history.HistoryContent
import com.example.rnd_transit_mtl.View.history.TripHistoryFilter
import com.example.rnd_transit_mtl.View.history.formatTripTimestampUtc
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.View.history.previews.reviewedHistoryPreviewTrip
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.*
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlin.test.*

/** Checks post-trip completion, required review rating, leg feedback, and history/details actions. */
class PostTripReviewAndHistoryInteractionTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun populatedWebHistoryFitsTheTimestampAndActionsAt390Pixels() = runBlocking(Dispatchers.Main) {
        val trip = reviewedHistoryPreviewTrip.copy(review = null)
        val scene = ImageComposeScene(390, 844) {
            RNDTransitTheme {
                CompositionLocalProvider(LocalBrowserLayout provides true) {
                    HistoryContent(listOf(trip), TripHistoryFilter.ALL, 1, {}, {}, {}, {})
                }
            }
        }
        try {
            repeat(6) { yield(); scene.render(it * 16_000_000L).close() }
            fun nodes(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::nodes)
            val visible = scene.semanticsOwners.flatMap { nodes(it.rootSemanticsNode) }
            for (label in listOf(formatTripTimestampUtc(requireNotNull(trip.completedAt)), "Review", "Remove")) {
                val node = visible.first {
                    it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == label } == true
                }
                val layouts = mutableListOf<TextLayoutResult>()
                assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                assertEquals(1, layouts.single().lineCount, label)
                val textWidth = layouts.single().getLineRight(0) - layouts.single().getLineLeft(0)
                assertTrue(textWidth <= node.boundsInRoot.width + 1f, "$label spans $textWidth px in ${node.boundsInRoot}")
                assertTrue(node.boundsInRoot.left >= 0 && node.boundsInRoot.right <= 390, label)
            }
        } finally { scene.close() }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun filteredHistoryKeepsPaginationAvailable() = assertFilteredHistoryPagination(browser = false)

    @Test
    fun filteredWebHistoryKeepsPaginationAvailable() = assertFilteredHistoryPagination(browser = true)

    @OptIn(ExperimentalComposeUiApi::class)
    private fun assertFilteredHistoryPagination(browser: Boolean) = runBlocking(Dispatchers.Main) {
        var loading by mutableStateOf(false)
        var failed by mutableStateOf(false)
        val scene = ImageComposeScene(412, 720) {
            RNDTransitTheme {
                CompositionLocalProvider(LocalBrowserLayout provides browser) {
                    HistoryContent(
                        trips = emptyList(),
                        filter = TripHistoryFilter.CANCELLED,
                        totalCount = 20,
                        onFilterChange = {},
                        onOpenDetails = null,
                        onReview = null,
                        onRemove = {},
                        isLoadingMore = loading,
                        loadMoreFailed = failed,
                        onLoadMore = { loading = true },
                    )
                }
            }
        }
        var time = 0L
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        suspend fun nodes(): List<SemanticsNode> {
            repeat(8) {
                yield()
                time += 16_000_000
                scene.render(time).close()
            }
            return scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
        }
        fun SemanticsNode.hasLabel(label: String) =
            config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true

        try {
            val initial = nodes()
            assertTrue(initial.any { it.hasLabel("No matching trips loaded") })
            assertTrue(initial.any { it.hasLabel("20 trips loaded") })
            val button = initial.first { it.hasLabel("Load more trips") }
            val point = button.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
            assertTrue(nodes().any { it.hasLabel("Loading more trips…") })
            loading = false
            failed = true
            assertTrue(nodes().any { it.hasLabel("Retry loading more trips") })
        } finally {
            scene.close()
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun screensRenderAndReviewRequiresStars() = runBlocking(Dispatchers.Main) {
        val trip = reviewedHistoryPreviewTrip
        var mode by mutableStateOf(0)
        var rating by mutableStateOf<Int?>(null)
        var choice by mutableStateOf(FeedbackChoice.NONE)
        val events = mutableListOf<String>()
        val scene = ImageComposeScene(412, 720) {
            RNDTransitTheme {
                when (mode) {
                    0 -> TripCompletionContent(trip, { events += "review" }, { events += "skip" }, {}, syncPending = true)
                    1 -> ReviewV3(trip.title, rating, "", { rating = it }, {},
                        { events += "save" }, {}, {}, feedbackEnabled = false)
                    2 -> FeedbackV3(trip.title, "Sample leg", "Preview fixture only", choice,
                        "", { choice = it }, {}, { events += "feedback" })
                    3 -> HistoryV3(listOf(HistoryRowV3(trip.id, trip.title, "30 min · Walk", "Completed", true)),
                        { events += "details" }, {})
                    else -> TripDetailsV3(trip, "2026-10-28", { events += "repeat" }, { events += "copy" })
                }
            }
        }
        var time = 0L
        suspend fun render(name: String) {
            repeat(45) { yield(); time += 16_000_000; scene.render(time).close() }
            scene.render(time).use { image ->
                val dir = File("build/planner-previews").apply { mkdirs() }
                image.encodeToData()!!.use { File(dir, name).writeBytes(it.bytes) }
            }
        }
        fun all(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::all)
        fun click(label: String) {
            val node = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.first {
                it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == label } == true ||
                    it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true
            }
            val point = node.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
        }
        try {
            render("Complete-v3.png"); click("Trip Review"); click("Skip review — view history")
            mode = 1; render("Review-v3-unrated.png"); click("Save review")
            assertFalse("save" in events)
            click("Rate Overall experience 4 out of 5"); render("Review-v3.png")
            click("Save review"); assertEquals(4, rating)
            mode = 2; render("Feedback-v3-fixture.png"); click("Like"); render("Feedback-v3-liked.png")
            assertEquals(FeedbackChoice.LIKED, choice)
            click("Clear"); assertEquals(FeedbackChoice.NONE, choice)
            mode = 3; render("History-v3.png"); click("Details")
            mode = 4; render("Details-v3.png")
            scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.first {
                it.config.getOrNull(SemanticsActions.ScrollBy) != null
            }.config[SemanticsActions.ScrollBy].action?.invoke(0f, 10_000f)
            render("Details-v3-scrolled.png")
            click("Repeat as a new trip")
            click("Edit a copy of these settings")
            assertEquals(listOf("review", "skip", "save", "details", "repeat", "copy"), events)
        } finally { scene.close() }
    }
}
