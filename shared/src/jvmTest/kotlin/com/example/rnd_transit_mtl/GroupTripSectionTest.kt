/*
 * Main author(s): Caio (95%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.example.rnd_transit_mtl.View.history.TripHistoryFilter
import com.example.rnd_transit_mtl.View.history.WebHistoryContent
import com.example.rnd_transit_mtl.View.history.components.TripHistoryCard
import com.example.rnd_transit_mtl.View.history.previews.reviewedHistoryPreviewTrip
import com.example.rnd_transit_mtl.model.group.GroupParticipant
import com.example.rnd_transit_mtl.model.group.GroupSectionState
import com.example.rnd_transit_mtl.model.group.GroupUnavailableReason
import com.example.rnd_transit_mtl.model.group.groupSectionOf
import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.GroupTripSection
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.TripDetailsV3
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The group section in the trip tab, the history card and saved details (#89). */
@OptIn(ExperimentalComposeUiApi::class)
class GroupTripSectionTest {
    private val shared = GroupTripId("shared-route")
    private val ready = groupSectionOf(
        shared,
        listOf(
            GroupParticipant(UserId("ana"), "Ana", isCurrentUser = false, isHost = true),
            GroupParticipant(UserId("me"), "Ben", isCurrentUser = true),
            GroupParticipant(UserId("cleo"), "Cleopatra Philomena Wigglesworth-Featherstonehaugh", isCurrentUser = false),
        ),
    )
    private val groupTrip = reviewedHistoryPreviewTrip.copy(groupTripId = shared)

    /** Small harness over ImageComposeScene, as in TogetherContentTest. */
    private class Screen(width: Int = 412, height: Int = 900, content: @Composable () -> Unit) : AutoCloseable {
        private val scene = ImageComposeScene(width, height) {
            CompositionLocalProvider(LocalInspectionMode provides true) { RNDTransitTheme { content() } }
        }
        private var time = 0L

        private fun nodes(): List<SemanticsNode> {
            fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
            return scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
        }

        fun render(screenshot: String? = null) {
            repeat(4) { time += 16_000_000; scene.render(time).close() }
            if (screenshot != null) {
                scene.render(time).use { image ->
                    val folder = File("build/group-previews").apply { mkdirs() }
                    image.encodeToData()!!.use { File(folder, screenshot).writeBytes(it.bytes) }
                }
            }
        }

        fun texts(): List<String> =
            nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }

        fun click(label: String) {
            val node = nodes().last {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == label } == true
            }
            val point = node.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
            render()
        }

        /** Width of the node showing [text], in pixels. */
        fun widthOf(text: String): Float = nodes().first {
            it.config.getOrNull(SemanticsProperties.Text)?.any { value -> value.text == text } == true
        }.boundsInRoot.width

        override fun close() = scene.close()
    }

    @Test
    fun aReadyGroupShowsPartySizeYouFirstTheHostAndTheGameState() {
        Screen(width = 300) { GroupTripSection(ready, "Group", TransitMain, onRetry = null) }.use { screen ->
            screen.render("group-section-ready.png")
            val texts = screen.texts()

            assertEquals(listOf("Group", "Party of 3", "You", "Ana (host)"), texts.take(4))
            assertTrue("No active game" in texts)
            // A long name stays on one line inside the section instead of widening it.
            assertTrue(screen.widthOf("Cleopatra Philomena Wigglesworth-Featherstonehaugh") <= 300f)
        }
    }

    @Test
    fun unavailableDetailsExplainWhyAndOfferRetryOnlyWhenItCanHelp() {
        var retries = 0
        val offline = GroupSectionState.Unavailable(GroupUnavailableReason.Offline)
        Screen { GroupTripSection(offline, "Travelled with", TransitMain, onRetry = { retries++ }) }.use { screen ->
            screen.render()
            assertTrue("Group details unavailable. Check your connection." in screen.texts())
            screen.click("Retry")
            assertEquals(1, retries)
        }

        val ended = GroupSectionState.Unavailable(GroupUnavailableReason.Ended)
        Screen { GroupTripSection(ended, "Group", TransitMain, onRetry = { retries++ }) }.use { screen ->
            screen.render()
            assertTrue("Group ended. Your trip continues." in screen.texts())
            assertFalse("Retry" in screen.texts())
        }

        Screen { GroupTripSection(GroupSectionState.Loading, "Group", TransitMain, onRetry = null) }.use { screen ->
            screen.render()
            assertTrue("Loading the group…" in screen.texts())
        }
    }

    @Test
    fun aSoloTripRendersNoSection() {
        Screen { GroupTripSection(GroupSectionState.Solo, "Group", TransitMain, onRetry = null) }.use { screen ->
            screen.render()
            assertTrue(screen.texts().isEmpty())
        }
    }

    @Test
    fun aGroupHistoryCardShowsThePartySizeAndASoloCardIsUnchanged() {
        @Composable
        fun card(state: GroupSectionState) = TripHistoryCard(
            trip = groupTrip, expanded = false, actionsVisible = false, onToggleExpanded = {},
            onShowActions = {}, onHideActions = {}, onOpenDetails = {}, onReview = {}, onRemove = {},
            groupSection = state,
        )

        Screen { card(ready) }.use { screen ->
            screen.render("history-card-group.png")
            assertTrue("Party of 3" in screen.texts())
            assertFalse("Ana (host)" in screen.texts(), "Names belong in the details, not the card")
        }
        val soloTexts = Screen { card(GroupSectionState.Solo) }.use { screen -> screen.render(); screen.texts() }
        val groupTexts = Screen { card(ready) }.use { screen -> screen.render(); screen.texts() }
        assertEquals(groupTexts - "Party of 3", soloTexts)
    }

    @Test
    fun webHistoryShowsThePartySizeInBothLayouts() {
        val solo = reviewedHistoryPreviewTrip.copy(id = com.example.rnd_transit_mtl.model.ids.TripId("solo-trip"))
        @Composable
        fun webHistory() = WebHistoryContent(
            trips = listOf(groupTrip, solo), filter = TripHistoryFilter.ALL, totalCount = 2, onFilter = {},
            onDetails = {}, onReview = {}, onRemove = {}, enabled = true, error = null, loading = false,
            groupSectionFor = { trip -> if (trip.groupTripId != null) ready else GroupSectionState.Solo },
        )
        // Under 800 dp the browser shows the compact list, above it the table.
        for (width in listOf(412, 1100)) {
            Screen(width = width) { webHistory() }.use { screen ->
                screen.render("web-history-group-$width.png")
                assertEquals(1, screen.texts().count { it == "Party of 3" }, "Only the group trip has a badge at $width px")
            }
        }
    }

    @Test
    fun savedDetailsListWhoTravelledAndStayUsableWhenTheGroupIsUnavailable() {
        Screen(height = 1400) {
            TripDetailsV3(groupTrip, "2026-11-29", {}, {}, groupSection = ready, onRetryGroup = {})
        }.use { screen ->
            screen.render("details-group.png")
            val texts = screen.texts()
            listOf("Travelled with", "Party of 3", "You", "Ana (host)", "No active game")
                .forEach { assertTrue(it in texts, it) }
        }

        var retries = 0
        val offline = GroupSectionState.Unavailable(GroupUnavailableReason.Offline)
        Screen(height = 1400) {
            TripDetailsV3(groupTrip, "2026-11-29", {}, {}, groupSection = offline, onRetryGroup = { retries++ })
        }.use { screen ->
            screen.render()
            val texts = screen.texts()
            assertTrue("Group details unavailable. Check your connection." in texts)
            assertTrue("Repeat as a new trip" in texts && "Edit a copy of these settings" in texts)
            screen.click("Retry")
            assertEquals(1, retries)
        }

        Screen(height = 1400) { TripDetailsV3(reviewedHistoryPreviewTrip, "2026-11-29", {}, {}) }.use { screen ->
            screen.render()
            assertFalse("Travelled with" in screen.texts())
        }
    }
}
