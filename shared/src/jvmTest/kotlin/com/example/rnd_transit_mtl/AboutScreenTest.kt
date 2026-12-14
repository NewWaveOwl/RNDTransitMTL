/*
 * Main author(s): Artiom (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.*
import com.example.rnd_transit_mtl.View.about.AboutScreen
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.layout.LocalBrowserPlatform
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class AboutScreenTest {
    @Test fun aboutKeepsTheBrandAndAdaptsTeamCards() {
        for ((width, web) in listOf(320 to false, 393 to true, 1024 to false, 1280 to true)) {
            val scene = ImageComposeScene(width, 900) {
                CompositionLocalProvider(LocalBrowserPlatform provides web, LocalBrowserLayout provides (web && width >= 600)) {
                    RNDTransitTheme { AboutScreen() }
                }
            }
            try {
                repeat(5) { scene.render((it + 1) * 16_000_000L).close() }
                fun nodes(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::nodes)
                val labels = scene.semanticsOwners.flatMap { nodes(it.rootSemanticsNode) }
                    .flatMap { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text to node.boundsInRoot } }
                    .toMap()
                assertTrue("RND Tranzit MTL" in labels)
                assertTrue(labels.keys.any { " GO " in it })
                val cards = listOf("Caio", "Artiom", "Jimmy").map(labels::getValue)
                assertTrue(cards.all { it.width > 0 && it.height > 0 })
                assertTrue(cards.zipWithNext().all { (a, b) ->
                    if (width >= 640) a.right < b.left else a.bottom < b.top
                })
            } finally {
                scene.close()
            }
        }
    }
}
