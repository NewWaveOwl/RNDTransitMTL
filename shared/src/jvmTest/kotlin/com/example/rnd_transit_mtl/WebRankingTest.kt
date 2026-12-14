/*
 * Main author(s): Artiom (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import com.example.rnd_transit_mtl.layout.LocalBrowserPlatform
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.*
import com.example.achievementtracker.readStatistics
import com.example.rnd_transit_mtl.View.profile.RankingTable
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class WebRankingTest {
    @Test fun switchingCategoriesShowsFullNamesAndHandlesEmptyBoards() {
        val data = requireNotNull(readStatistics("""
            {"trips":0,"metres":0,"badges":[],
             "leaders":[{"place":1,"position":1,"score":5,"mine":true,"nickname":"LongNickname123"}],
             "boards":{"walk":[{"place":1,"position":1,"score":1230,"mine":false,"nickname":"RiderName"}]}}
        """.trimIndent()))
        val scene = ImageComposeScene(820, 640) {
            CompositionLocalProvider(LocalBrowserPlatform provides true) {
                RNDTransitTheme { Column { RankingTable(data.boards) } }
            }
        }
        var time = 0L
        fun render() { repeat(5) { time += 16_000_000; scene.render(time).close() } }
        fun nodes(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::nodes)
        fun find(label: String) = scene.semanticsOwners.flatMap { nodes(it.rootSemanticsNode) }
            .firstOrNull { it.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true }
        fun select(label: String) {
            val chip = assertNotNull(find(label))
            assertTrue(chip.config[SemanticsActions.OnClick].action!!.invoke())
            render()
        }
        try {
            render()
            assertNotNull(find("RiderName"))
            select("Achievements")
            assertNotNull(find("LongNickname123 (you)"))
            assertNull(find("RiderName"))
            select("Metro")
            assertNotNull(find("No scores in this category yet."))
        } finally {
            scene.close()
        }
    }
}
