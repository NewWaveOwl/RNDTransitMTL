/*
 * Main author(s): Caio (67%), Artiom (30%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.example.rnd_transit_mtl.View.settings.SettingsContent.AppUnitSetting
import com.example.rnd_transit_mtl.View.settings.SettingsContent.WalkPaceSetting
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.example.rnd_transit_mtl.ui.units.DistanceUnit
import com.example.rnd_transit_mtl.ui.units.DistanceUnitPreference
import com.example.rnd_transit_mtl.ui.units.ProvideDistanceUnit
import com.russhwolf.settings.PropertiesSettings
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield

@OptIn(ExperimentalComposeUiApi::class)
class DistanceUnitSettingTest {
    @Test
    fun switchingToMilesShowsSpeedsInMphAndIsRemembered() = runBlocking(Dispatchers.Main) {
        val stored = Properties()
        val preference = DistanceUnitPreference(PropertiesSettings(stored))
        var walkKmh by mutableStateOf<Double?>(4.8)
        val scene = ImageComposeScene(412, 600) {
            ProvideDistanceUnit(preference) {
                RNDTransitTheme {
                    Column {
                        AppUnitSetting()
                        WalkPaceSetting(walkKmh, { walkKmh = it }, 6.8, {})
                    }
                }
            }
        }
        var frame = 0L
        try {
            suspend fun render() = repeat(10) { yield(); frame += 16_000_000L; scene.render(frame).close() }
            fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
            fun nodes() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
            fun texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
            fun fields() = nodes().mapNotNull { it.config.getOrNull(SemanticsProperties.EditableText)?.text }

            render()
            assertEquals(listOf("4.8", "6.8"), fields())
            assertContains(texts(), "km/h")

            val switch = nodes().single { it.config.getOrNull(SemanticsProperties.Role) == Role.Switch }
            scene.sendPointerEvent(PointerEventType.Press, switch.boundsInRoot.center, timeMillis = frame / 1_000_000L)
            scene.sendPointerEvent(PointerEventType.Release, switch.boundsInRoot.center, timeMillis = frame / 1_000_000L + 1)
            render()

            assertEquals(DistanceUnit.Miles, preference.unit)
            assertEquals(DistanceUnit.Miles, DistanceUnitPreference(PropertiesSettings(stored)).unit)
            assertEquals(listOf("3", "4.2"), fields())
            assertContains(texts(), "mph")
            // The stored speed is unchanged by showing it in another unit.
            assertEquals(4.8, walkKmh)
        } finally {
            scene.close()
        }
    }
}
