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
import androidx.compose.ui.unit.Density
import com.example.rnd_transit_mtl.View.history.HistoryContent
import com.example.rnd_transit_mtl.View.history.TripHistoryFilter
import com.example.rnd_transit_mtl.View.history.previews.reviewedHistoryPreviewTrip
import com.example.rnd_transit_mtl.View.settings.GuestSettingsContent
import com.example.rnd_transit_mtl.View.settings.SettingsContent
import com.example.rnd_transit_mtl.View.settings.SettingsTextField
import com.example.rnd_transit_mtl.ViewModels.Settings.SettingsUIState
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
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
    fun defaultTransportChoicesRemainReadableAndSeparateWithLargeText() {
        val scene = ImageComposeScene(320, 640, density = Density(1f, 1.6f)) {
            RNDTransitTheme {
                SettingsContent(
                    state = SettingsUIState(username = "A long display name for a narrow phone"),
                    newPassword = "",
                    onModeSelected = {},
                    onUsernameChange = {},
                    onNewPasswordChange = {},
                    onOpenTripPreferences = {},
                    onSave = {},
                    shakeToOpenCompass = false,
                    onShakeToOpenCompassChange = {},
                )
            }
        }
        try {
            scene.render(16_000_000L).close()
            val all = scene.semanticsOwners.flatMap { descendants(it.rootSemanticsNode) }
            val options = all.filter { it.config.getOrNull(SemanticsProperties.Role) == Role.RadioButton }
            assertEquals(3, options.size)
            for (option in options) {
                val bounds = option.boundsInRoot
                assertTrue(bounds.left >= 0f && bounds.right <= 320f && bounds.height >= 48f)
                assertTrue(options.filterNot { it == option }.none { bounds.overlaps(it.boundsInRoot) })
            }
            val labels = all.filter { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text in setOf("Walk", "Bus", "Bike") } == true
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
