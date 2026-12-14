/*
 * Main author(s): Artiom (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.*
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.MapCredits
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class MapCreditsTest {
    @Test fun liveMapCreditsCanBeDismissedAndReopened() {
        val scene = ImageComposeScene(320, 200) { RNDTransitTheme { Box { MapCredits() } } }
        var time = 0L
        fun nodes(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::nodes)
        fun render(): List<SemanticsNode> {
            repeat(4) { time += 16_000_000L; scene.render(time).close() }
            return scene.semanticsOwners.flatMap { nodes(it.rootSemanticsNode) }
        }
        fun List<SemanticsNode>.hasCredits() = any { node ->
            node.config.getOrNull(SemanticsProperties.Text).orEmpty().any {
                "OpenFreeMap" in it.text && "OpenMapTiles" in it.text && "OpenStreetMap" in it.text
            }
        }
        fun List<SemanticsNode>.press(label: String) {
            val control = first { label in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
            assertTrue(control.config[SemanticsActions.OnClick].action!!.invoke())
        }
        try {
            val initial = render()
            assertTrue(initial.hasCredits())
            initial.press("Hide map sources")
            val compact = render()
            assertFalse(compact.hasCredits())
            compact.press("map sources")
            assertTrue(render().hasCredits())
        } finally {
            scene.close()
        }
    }
}
