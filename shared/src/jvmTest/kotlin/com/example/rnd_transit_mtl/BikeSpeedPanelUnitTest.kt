/*
 * Main author(s): Caio (86%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.example.rnd_transit_mtl.View.main.components.BikeSpeedPanel
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.example.rnd_transit_mtl.ui.units.DistanceUnit
import com.example.rnd_transit_mtl.ui.units.DistanceUnitPreference
import com.example.rnd_transit_mtl.ui.units.ProvideDistanceUnit
import com.russhwolf.settings.PropertiesSettings
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield

/** #129: the speed sits in the pace badge, the unit in the heading, both following the km/mi setting. */
@OptIn(ExperimentalComposeUiApi::class)
class BikeSpeedPanelUnitTest {
    @Test
    fun speedAndUnitFollowTheDistanceUnitSetting() = runBlocking(Dispatchers.Main) {
        val preference = DistanceUnitPreference(PropertiesSettings(Properties()))
        val scene = ImageComposeScene(412, 400) {
            ProvideDistanceUnit(preference) {
                RNDTransitTheme { BikeSpeedPanel(speedKmh = 26, onSpeedChange = {}, scale = 1f, enabled = true) }
            }
        }
        var frame = 0L
        try {
            suspend fun render() = repeat(5) { yield(); frame += 16_000_000L; scene.render(frame).close() }
            fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
            fun texts() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
                .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text.readable() }

            preference.update(DistanceUnit.Kilometres)
            render()
            assertContains(texts(), "Biking speed - km/h")
            assertContains(texts(), "26 - speedy")
            // The slider no longer repeats the number inside its box.
            assertFalse("26" in texts())

            preference.update(DistanceUnit.Miles)
            render()
            assertContains(texts(), "Biking speed - mph")
            assertContains(texts(), "16 - speedy")
            assertContains(texts(), "Slow · 5 mph")
            assertContains(texts(), "Fast · 20 mph")
        } finally {
            scene.close()
        }
    }

    @Test
    fun theWholeBadgeTextFitsOnANarrowScreenWithLargeText() = runBlocking(Dispatchers.Main) {
        for (fontScale in listOf(1f, 1.6f, 2f)) for (speed in listOf(8, 32)) {
            val scene = ImageComposeScene(320, 400, density = Density(1f, fontScale)) {
                RNDTransitTheme { BikeSpeedPanel(speedKmh = speed, onSpeedChange = {}, scale = 1f, enabled = true) }
            }
            try {
                repeat(5) { yield(); scene.render(it * 16_000_000L).use { image ->
                    if (it == 4 && speed == 32 && fontScale == 2f) {
                        File("build/planner-previews").mkdirs()
                        File("build/planner-previews/Bike-badge-320-200pct.png").writeBytes(image.encodeToData()!!.bytes)
                    }
                } }
                fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
                val nodes = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
                val expected = if (speed == 8) "8 - slow" else "32 - speedy"
                val badge = nodes.single { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == expected } == true }
                val layouts = mutableListOf<TextLayoutResult>()
                assertTrue(badge.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts))
                val layout = layouts.single()
                assertFalse(layout.hasVisualOverflow, "\"$expected\" is cut off at ${fontScale * 100}% text")
                assertEquals(expected.length, layout.getLineEnd(0, visibleEnd = true), "\"$expected\" is shortened at ${fontScale * 100}% text")
                // The text sits in the part of the badge the slider doesn't cover.
                val slider = nodes.single { it.config.getOrNull(SemanticsProperties.ContentDescription)?.any { d -> d.startsWith("Biking speed in") } == true }
                assertTrue(badge.boundsInRoot.top >= slider.boundsInRoot.bottom - 1f, "Badge text hides under the slider at ${fontScale * 100}%")
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun theHeadingAndRangeLabelsStayReadableWithLargeText() = runBlocking(Dispatchers.Main) {
        for (fontScale in listOf(1f, 2f)) {
            val scene = ImageComposeScene(320, 500, density = Density(1f, fontScale)) {
                RNDTransitTheme { BikeSpeedPanel(speedKmh = 32, onSpeedChange = {}, scale = 1f, enabled = true) }
            }
            try {
                repeat(5) { yield(); scene.render(it * 16_000_000L).use { image ->
                    if (it == 4 && fontScale == 2f) {
                        File("build/planner-previews").mkdirs()
                        File("build/planner-previews/Bike-panel-320-200pct.png").writeBytes(image.encodeToData()!!.bytes)
                    }
                } }
                fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
                val nodes = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
                fun node(text: String) = nodes.single { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { it.text.readable() == text } == true }
                fun layout(node: SemanticsNode) = mutableListOf<TextLayoutResult>().also {
                    assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(it))
                }.single()

                // "km/h" is never split across lines.
                for (text in listOf("Biking speed - km/h", "Slow · 8 km/h", "Fast · 32 km/h")) {
                    val shown = layout(node(text))
                    val raw = shown.layoutInput.text.text
                    val unit = raw.indexOf("km")
                    assertEquals(shown.getLineForOffset(unit), shown.getLineForOffset(raw.lastIndexOf('h')),
                        "\"$text\" splits its unit at ${fontScale * 100}% text")
                }
                // The two range labels never overlap and stay on screen.
                val slow = node("Slow · 8 km/h").boundsInRoot
                val fast = node("Fast · 32 km/h").boundsInRoot
                assertFalse(slow.overlaps(fast), "Range labels overlap at ${fontScale * 100}% text")
                assertTrue(fast.right <= 320f + 0.5f && slow.left >= -0.5f)
            } finally {
                scene.close()
            }
        }
    }
}

/** Screen text without the invisible characters that keep units on one line. */
private fun String.readable() = replace("\u2060", "").replace('\u00A0', ' ')
