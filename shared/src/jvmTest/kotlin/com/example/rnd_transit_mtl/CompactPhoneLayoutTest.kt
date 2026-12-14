/*
 * Main author(s): Artiom (96%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import com.example.rnd_transit_mtl.View.history.HistoryContent
import com.example.rnd_transit_mtl.View.history.TripHistoryFilter
import com.example.rnd_transit_mtl.View.history.previews.reviewedHistoryPreviewTrip
import com.example.rnd_transit_mtl.View.settings.SettingsContent.GuestSettingsContent
import com.example.rnd_transit_mtl.View.settings.SettingsContent.SettingsContent
import com.example.rnd_transit_mtl.View.settings.SettingsContent.SettingsTextField
import com.example.rnd_transit_mtl.ViewModels.Settings.SettingsUIState
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CompactPhoneLayoutTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun desktopSettingsKeepTheirFieldAndGuestButtonDimensions() {
        val scene = ImageComposeScene(1000, 640) {
            CompositionLocalProvider(LocalBrowserLayout provides true) {
                RNDTransitTheme {
                    Column {
                        SettingsTextField("Display name", "Example", {})
                        GuestSettingsContent({}, false, {})
                    }
                }
            }
        }
        try {
            scene.render(16_000_000L).close()
            val nodes = scene.semanticsOwners.flatMap { descendants(it.unmergedRootSemanticsNode) }
            val field = nodes.first { it.config.getOrNull(SemanticsProperties.EditableText) != null }
            assertEquals(66f, field.boundsInRoot.height)
            val label = assertNotNull(nodes.findText("Display name"))
            assertEquals(16f, label.boundsInRoot.left)
            assertEquals(10f, label.boundsInRoot.top)
            val signIn = generateSequence(assertNotNull(nodes.findText("Sign in"))) { it.parent }
                .first { it.config.getOrNull(SemanticsActions.OnClick) != null }
            assertEquals(16f, signIn.boundsInRoot.left)
            assertEquals(52f, signIn.boundsInRoot.height)
        } finally {
            scene.close()
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun wideBrowserHistoryKeepsItsTableAndDesktopInset() {
        val scene = ImageComposeScene(1000, 640) {
            CompositionLocalProvider(LocalBrowserLayout provides true) {
                RNDTransitTheme {
                    HistoryContent(
                        trips = listOf(reviewedHistoryPreviewTrip),
                        filter = TripHistoryFilter.ALL,
                        totalCount = 1,
                        onFilterChange = {},
                        onOpenDetails = {},
                        onReview = {},
                        onRemove = {},
                    )
                }
            }
        }
        try {
            scene.render(16_000_000L).close()
            val nodes = scene.semanticsOwners.flatMap { descendants(it.rootSemanticsNode) }
            val header = assertNotNull(nodes.findText("Destination"))
            assertEquals(24f, header.boundsInRoot.left)
            assertNotNull(nodes.findText("Time budget"))
            val title = assertNotNull(nodes.findText(reviewedHistoryPreviewTrip.title))
            assertTrue(title.boundsInRoot.top > header.boundsInRoot.bottom)
        } finally {
            scene.close()
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun nativeHistorySwitchesBetweenPhoneAndWideCardDimensions() {
        val first = reviewedHistoryPreviewTrip.copy(title = "First trip")
        val second = first.copy(id = TripId("wide-history-second"), title = "Second trip")
        val scene = ImageComposeScene(412, 640, density = Density(1f)) {
            RNDTransitTheme {
                HistoryContent(
                    trips = listOf(first, second),
                    filter = TripHistoryFilter.ALL,
                    totalCount = 2,
                    onFilterChange = {},
                    onOpenDetails = {},
                    onReview = {},
                    onRemove = {},
                )
            }
        }
        var time = 0L

        fun verify(width: Int, inset: Float, spacing: Float, coverShare: Float, coverMinHeight: Float) {
            scene.constraints = Constraints.fixed(width, 640)
            repeat(35) { time += 16_000_000L; scene.render(time).close() }
            val nodes = scene.semanticsOwners.flatMap { descendants(it.unmergedRootSemanticsNode) }
            val count = assertNotNull(nodes.findText("2 saved trips"))
            assertEquals(inset, count.boundsInRoot.left)
            val heading = assertNotNull(nodes.findText("history"))
            assertEquals(inset, heading.boundsInRoot.left)
            assertEquals(spacing, heading.boundsInRoot.top)
            assertEquals(spacing, count.boundsInRoot.top - heading.boundsInRoot.bottom)

            fun card(title: SemanticsNode) = generateSequence(title) { it.parent }.first {
                it.config.getOrNull(SemanticsActions.OnClick)?.label == "Show trip actions"
            }

            val title = assertNotNull(nodes.findText(first.title))
            val firstCard = card(title)
            val firstBounds = firstCard.boundsInRoot
            val secondBounds = card(assertNotNull(nodes.findText(second.title))).boundsInRoot
            assertEquals(spacing, secondBounds.top - firstBounds.bottom, 1f)
            assertEquals(firstBounds.left + firstBounds.width * coverShare + 4f, title.boundsInRoot.left, 1f)

            val more = assertNotNull(descendants(firstCard).findText("More"))
            val footer = generateSequence(more) { it.parent }.first {
                it.config.getOrNull(SemanticsActions.OnClick) != null
            }
            assertTrue(footer.boundsInRoot.top - firstBounds.top - spacing >= coverMinHeight)
        }

        try {
            verify(width = 412, inset = 12f, spacing = 8f, coverShare = 0.34f, coverMinHeight = 108f)
            verify(width = 960, inset = 16f, spacing = 12f, coverShare = 0.42f, coverMinHeight = 140f)
            verify(width = 412, inset = 12f, spacing = 8f, coverShare = 0.34f, coverMinHeight = 108f)
        } finally {
            scene.close()
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun languageChoicesRemainReadableAndSeparateWithLargeText() {
        val scene = ImageComposeScene(320, 640, density = Density(1f, 1.6f)) {
            RNDTransitTheme {
                SettingsContent(
                    state = SettingsUIState(username = "A long display name for a narrow phone"),
                    newPassword = "",
                    onUsernameChange = {},
                    onNewPasswordChange = {},
                    onWalkSpeedChange = {},
                    onDashSpeedChange = {},
                    onOpenTripPreferences = {},
                    onSave = {},
                    shakeToOpenCompass = false,
                    onShakeToOpenCompassChange = {},
                )
            }
        }
        try {
            scene.render(16_000_000L).close()
            // Scroll the language row into view before measuring its clipped touch targets.
            val initial = scene.semanticsOwners.flatMap { descendants(it.rootSemanticsNode) }
            assertNotNull(initial.findText("settings"))
            val save = assertNotNull(initial.findText("Save changes")).boundsInRoot
            assertTrue(save.height > 0f && save.bottom <= 640f)
            val firstChoice = initial.first { it.config.getOrNull(SemanticsProperties.Role) == Role.RadioButton }
            val scroll = initial.firstNotNullOf { it.config.getOrNull(SemanticsActions.ScrollBy)?.action }
            assertTrue(scroll(0f, (firstChoice.positionInRoot.y - 100f).coerceAtLeast(0f)))
            for (frame in 2L..60L) scene.render(frame * 16_000_000L).close()
            val all = scene.semanticsOwners.flatMap { descendants(it.rootSemanticsNode) }
            assertEquals(save, assertNotNull(all.findText("Save changes")).boundsInRoot)
            val options = all.filter { it.config.getOrNull(SemanticsProperties.Role) == Role.RadioButton }
            assertEquals(3, options.size)
            for (option in options) {
                val bounds = option.boundsInRoot
                assertTrue(bounds.left >= 0f && bounds.right <= 320f && bounds.height >= 48f)
                assertTrue(options.filterNot { it == option }.none { bounds.overlaps(it.boundsInRoot) })
            }
            val labels = all.filter { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text in setOf("System default", "English", "Français") } == true
            }
            assertEquals(3, labels.size)
            for (label in labels) {
                val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                val reportLayout = label.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action
                assertTrue(reportLayout?.invoke(layouts) == true)
                val layout = layouts.single()
                // A reused paragraph may have a wider layout area. Check the actual text lines.
                assertTrue(!layout.multiParagraph.didExceedMaxLines)
                for (line in 0 until layout.lineCount) {
                    val left = layout.getLineLeft(line)
                    val right = layout.getLineRight(line)
                    val bottom = layout.getLineBottom(line)
                    assertTrue(
                        left >= -1f && right <= layout.size.width + 1f && bottom <= layout.size.height + 1f,
                        "${layout.layoutInput.text} has line bounds ($left, $right, $bottom) for ${layout.size}",
                    )
                }
            }
        } finally {
            scene.close()
        }
    }

    private fun descendants(node: SemanticsNode): List<SemanticsNode> =
        listOf(node) + node.children.flatMap(::descendants)

    private fun List<SemanticsNode>.findText(text: String): SemanticsNode? =
        firstOrNull { node -> node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true }
}
