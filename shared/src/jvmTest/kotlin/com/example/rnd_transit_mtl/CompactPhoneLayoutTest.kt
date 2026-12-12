package com.example.rnd_transit_mtl

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import com.example.rnd_transit_mtl.View.settings.SettingsContent
import com.example.rnd_transit_mtl.ViewModels.Settings.SettingsUIState
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CompactPhoneLayoutTest {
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
        fun nodes(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::nodes)
        try {
            scene.render(16_000_000L).close()
            val all = scene.semanticsOwners.flatMap { nodes(it.rootSemanticsNode) }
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
                // Glyph measurements can be fractional even though the scene reports integer bounds.
                assertTrue(!layout.multiParagraph.didExceedMaxLines)
                assertTrue(
                    layout.multiParagraph.width <= layout.size.width + 1f &&
                        layout.multiParagraph.height <= layout.size.height + 1f,
                    "${layout.layoutInput.text} does not fit ${layout.size}",
                )
            }
        } finally {
            scene.close()
        }
    }
}
