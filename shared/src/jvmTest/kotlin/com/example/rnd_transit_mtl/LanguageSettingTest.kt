/*
 * Main author(s): Artiom (52%), Caio (47%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.example.rnd_transit_mtl.View.settings.SettingsScreen
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.Navigator
import com.example.rnd_transit_mtl.navigation.SettingsScreenKey
import com.example.rnd_transit_mtl.ui.language.AppLanguage
import com.example.rnd_transit_mtl.ui.language.LanguagePreference
import com.example.rnd_transit_mtl.ui.language.ProvideAppLanguage
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.russhwolf.settings.PropertiesSettings
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield

@OptIn(ExperimentalComposeUiApi::class)
class LanguageSettingTest {
    @Test
    fun choosingFrenchTranslatesTheOpenScreenKeepsStateAndIsRemembered() = runBlocking(Dispatchers.Main) {
        val stored = Properties()
        val preference = LanguagePreference(PropertiesSettings(stored))
        val navigator = Navigator(NavBackStack<NavKey>(MainScreenKey, SettingsScreenKey))
        var frame = 0L
        var rememberedCreations = 0

        val scene = ImageComposeScene(412, 1200) {
            ProvideAppLanguage(preference) {
                CompositionLocalProvider(LocalNavigator provides navigator) {
                    RNDTransitTheme {
                        // Remembered state below the provider must survive a language change.
                        remember { rememberedCreations++ }
                        SettingsScreen(viewModel = null, shakeToOpenCompass = true, onShakeToOpenCompassChange = {})
                    }
                }
            }
        }
        try {
            suspend fun render() {
                repeat(15) {
                    yield()
                    frame += 16_000_000L
                    scene.render(frame).close()
                }
            }
            fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
            fun nodes() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
            fun texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
            suspend fun click(text: String) {
                val node = nodes().first {
                    it.config.getOrNull(SemanticsProperties.Text)?.any { item -> item.text == text } == true
                }
                val center = node.boundsInRoot.center
                scene.sendPointerEvent(PointerEventType.Press, center, timeMillis = frame / 1_000_000L)
                scene.sendPointerEvent(PointerEventType.Release, center, timeMillis = frame / 1_000_000L + 1)
                render()
            }

            render()
            assertContains(texts(), "Shake to open Compass")

            click("Français")
            assertContains(texts(), "Secouer pour ouvrir la boussole")
            assertContains(texts(), "Langue")
            assertFalse("Shake to open Compass" in texts())
            assertEquals(1, rememberedCreations)
            assertEquals(AppLanguage.French, LanguagePreference(PropertiesSettings(stored)).language)

            click("English")
            assertContains(texts(), "Shake to open Compass")
            assertEquals(AppLanguage.English, LanguagePreference(PropertiesSettings(stored)).language)
        } finally {
            preference.update(AppLanguage.System)
            scene.close()
        }
    }
}
