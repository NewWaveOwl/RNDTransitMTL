/*
 * Main author(s): Artiom (99%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.model.ids.TripId
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.example.rnd_transit_mtl.View.history.previews.reviewedHistoryPreviewTrip
import com.example.rnd_transit_mtl.View.trip_details.TripDetailsScreen
import com.example.rnd_transit_mtl.model.review.TripReview
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.TripDetailsV3
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.state.trip.*
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.*

/** Guards the live V3 details path, which previously dropped the review navigation callback. */
@OptIn(ExperimentalComposeUiApi::class)
class TripDetailsReviewActionTest {
    @Test
    fun detailsRetainAllSavedFeedbackAndThePhotoLink() {
        val photo = "https://example.com/saved-review.jpg"
        val review = TripReview(overall = 5, quality = 4, interesting = 3, `fun` = 2,
            comment = "A memorable trip", imageUrl = photo)
        var trip by mutableStateOf(reviewedHistoryPreviewTrip.copy(review = review))
        var enabled by mutableStateOf(true)
        val opened = mutableListOf<String>()
        val scene = ImageComposeScene(412, 720) {
            CompositionLocalProvider(LocalInspectionMode provides true,
                LocalUriHandler provides object : UriHandler {
                    override fun openUri(uri: String) { opened += uri }
                }) {
                RNDTransitTheme { TripDetailsV3(trip, "2026-10-29", {}, {}, enabled = enabled) }
            }
        }
        var time = 0L
        fun render() { repeat(5) { time += 16_000_000; scene.render(time).close() } }
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        fun nodes() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
        fun hasDescription(text: String) = nodes().any {
            it.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(text) == true
        }
        fun textNode(text: String) = nodes().firstOrNull {
            it.config.getOrNull(SemanticsProperties.Text)?.any { value -> value.text == text } == true
        }
        fun link() = nodes().first {
            it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == "Open review image" } == true &&
                it.config.contains(SemanticsActions.OnClick)
        }
        try {
            render()
            listOf("Overall experience: 5 out of 5", "Quality: 4 out of 5",
                "How interesting: 3 out of 5", "Fun: 2 out of 5").forEach { assertTrue(hasDescription(it), it) }
            assertNotNull(textNode("Review photo"))
            assertNotNull(textNode("Saved review photo preview"))
            assertNotNull(textNode(photo))
            assertTrue(nodes().any {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> "A memorable trip" in text.text } == true
            })
            link().config[SemanticsActions.OnClick].action!!.invoke()
            assertEquals(listOf(photo), opened)
            enabled = false
            render()
            assertTrue(link().config.contains(SemanticsProperties.Disabled))

            trip = trip.copy(review = TripReview(overall = 3))
            render()
            listOf("Quality: not rated", "How interesting: not rated", "Fun: not rated")
                .forEach { assertTrue(hasDescription(it), it) }
            assertNotNull(textNode("No written comment."))
            assertNull(textNode("Review photo"))
            assertNull(textNode("Open review image"))

            trip = trip.copy(review = null)
            render()
            assertNotNull(textNode("Not reviewed"))
        } finally { scene.close() }
    }

    @Test
    fun guestCanRenameSavedTripAndCollapseItsInformationWithoutChangingRoute() = runBlocking(Dispatchers.Main) {
        val trip = reviewedHistoryPreviewTrip
        val store = TripsStore().apply { restoreGuestHistory(listOf(trip)) }
        val navigation = TripNavigation(Navigator(NavBackStack<NavKey>(TripDetailsScreenKey(trip.id))), store)
        val scene = ImageComposeScene(412, 720) {
            CompositionLocalProvider(LocalTripsStore provides store, LocalTripNavigation provides navigation) {
                RNDTransitTheme { TripDetailsScreen(trip.id, {}) }
            }
        }
        var time = 0L
        suspend fun render(frames: Int = 8) = repeat(frames) {
            yield()
            time += 16_000_000
            scene.render(time).close()
        }
        fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        fun nodes() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
        fun hasText(node: SemanticsNode, label: String) =
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true
        fun click(label: String) {
            val node = nodes().first {
                val action = it.config.getOrNull(SemanticsActions.OnClick)
                action != null && (action.label == label || hasText(it, label))
            }
            assertTrue(node.config[SemanticsActions.OnClick].action!!.invoke())
        }
        try {
            render()
            click("Trip settings")
            render()
            val editor = nodes().first {
                it.config.getOrNull(SemanticsProperties.EditableText)?.text == trip.title
            }
            editor.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString("  Waterfront walk  "))
            render()
            click("Save")
            render()
            assertEquals(trip.copy(title = "Waterfront walk"), store.findInHistory(trip.id))

            fun summaryTop() = nodes().first {
                it.config.getOrNull(SemanticsActions.OnClick)?.label?.endsWith("trip information") == true
            }.boundsInRoot.top

            val expandedTop = summaryTop()
            click("Collapse trip information")
            render(6)
            val movingTop = summaryTop()
            render(20)
            val collapsedTop = summaryTop()
            assertTrue(expandedTop < movingTop && movingTop < collapsedTop)
            assertTrue(nodes().any { hasText(it, "Waterfront walk") })
            assertFalse(nodes().any { hasText(it, "Trip settings") })
            click("Expand trip information")
            render(6)
            assertTrue(summaryTop() > expandedTop && summaryTop() < collapsedTop)
            render(20)
            assertEquals(expandedTop, summaryTop())
            assertTrue(nodes().any { hasText(it, "Trip settings") })

            val restored = assertNotNull(TripsStore.fromSavedStateJson(store.toSavedStateJson()))
            assertEquals(trip.copy(title = "Waterfront walk"), restored.findInHistory(trip.id))
        } finally { scene.close() }
    }

    @Test
    fun savedDetailsExposeReviewOrEditReviewAndRespectDestinationActivity() {
        for (reviewed in listOf(false, true)) {
            val trip = reviewedHistoryPreviewTrip.let { if (reviewed) it else it.copy(review = null) }
            val store = assertNotNull(TripsStore.fromSavedStateJson(
                Json.encodeToString(TripsState(completedTrips = listOf(trip))), { 1_800_000_000_000L }))
            val navigation = TripNavigation(Navigator(NavBackStack<NavKey>(TripDetailsScreenKey(trip.id))), store)
            val requestedIds = mutableListOf<TripId>()
            var active by mutableStateOf(true)
            var reviewAvailable by mutableStateOf(true)
            val scene = ImageComposeScene(412, 720) {
                CompositionLocalProvider(LocalTripsStore provides store, LocalTripNavigation provides navigation) {
                    RNDTransitTheme {
                        TripDetailsScreen(trip.id, {},
                            onReview = if (reviewAvailable) { id -> requestedIds += id } else null,
                            isDestinationActive = active)
                    }
                }
            }
            var time = 0L
            fun render() { repeat(5) { time += 16_000_000; scene.render(time).close() } }
            fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
            fun action(label: String) = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.firstOrNull {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == label } == true &&
                    it.config.contains(SemanticsActions.OnClick)
            }
            val label = if (reviewed) "Edit review" else "Review trip"
            try {
                render()
                val button = assertNotNull(action(label))
                button.config[SemanticsActions.OnClick].action!!.invoke()
                assertEquals(listOf(trip.id), requestedIds)

                active = false
                render()
                assertTrue(assertNotNull(action(label)).config.contains(SemanticsProperties.Disabled))
                // An outgoing view may retain its old callback; the coordinator still guards it.
                button.config[SemanticsActions.OnClick].action!!.invoke()
                assertEquals(listOf(trip.id), requestedIds)

                active = true
                reviewAvailable = false
                render()
                assertNull(action(label))
                assertEquals(trip, store.findCompleted(trip.id))
                assertNull(store.activeTrip)
            } finally { scene.close() }
        }
    }
}
