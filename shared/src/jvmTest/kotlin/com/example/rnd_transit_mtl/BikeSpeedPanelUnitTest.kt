package com.example.rnd_transit_mtl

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
                .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }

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
}
