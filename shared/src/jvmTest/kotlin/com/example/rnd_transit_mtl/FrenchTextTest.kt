/*
 * Main author(s): Caio (80%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import com.example.rnd_transit_mtl.View.current_trip.rememberGuidanceText
import com.example.rnd_transit_mtl.data.group.GroupFailure
import com.example.rnd_transit_mtl.model.trip.GuidanceText
import com.example.rnd_transit_mtl.ui.language.AppLanguage
import com.example.rnd_transit_mtl.ui.language.LanguagePreference
import com.example.rnd_transit_mtl.ui.language.ProvideAppLanguage
import com.example.rnd_transit_mtl.ui.language.translatedMessage
import com.russhwolf.settings.PropertiesSettings
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.*

/** Checks text built outside plain stringResource calls: templates, plurals and translated messages. */
class FrenchTextTest {
    private fun <T> renderIn(language: AppLanguage, read: @Composable () -> T): T = runBlocking(Dispatchers.Main) {
        val preference = LanguagePreference(PropertiesSettings(Properties()))
        preference.update(language)
        var result: T? = null
        val scene = ImageComposeScene(100, 100) {
            ProvideAppLanguage(preference) { result = read() }
        }
        try {
            var frame = 0L
            repeat(10) {
                yield()
                frame += 16_000_000L
                scene.render(frame).close()
            }
            @Suppress("UNCHECKED_CAST")
            result as T
        } finally {
            preference.update(AppLanguage.System)
            scene.close()
        }
    }

    @Test
    fun directionsAreBuiltFromFrenchPhrases() {
        val text: GuidanceText = renderIn(AppLanguage.French) { rememberGuidanceText() }
        assertEquals("Section 2 sur 3 : Autobus 24", text.section(2, 3, "Autobus 24"))
        assertEquals("Tournez à gauche sur Rue Sherbrooke", text.onto(text.turns.getValue("LEFT"), "Rue Sherbrooke"))
        assertEquals("Dans 40 m, tournez à droite", text.inMeters(40, "tournez à droite"))
        assertEquals("Prenez la sortie 2 du rond-point", text.roundaboutExit("2"))
    }

    @Test
    fun englishPhrasesMatchTheModelDefaults() {
        val text: GuidanceText = renderIn(AppLanguage.English) { rememberGuidanceText() }
        val defaults = GuidanceText()
        assertEquals(defaults.section(2, 3, "Bus 24"), text.section(2, 3, "Bus 24"))
        assertEquals(defaults.onto("Turn left", "Rue X"), text.onto(text.turns.getValue("LEFT"), "Rue X"))
        assertEquals(defaults.getOff(" at Park", "Walk"), text.getOff(" at Park", "Walk"))
        assertEquals(defaults.turns, text.turns)
    }

    @Test
    fun pluralsApostrophesAndKnownMessagesAreTranslated() {
        val french = renderIn(AppLanguage.French) {
            listOf(
                pluralStringResource(Res.plurals.history_saved_trips, 1, 1),
                pluralStringResource(Res.plurals.history_saved_trips, 3, 3),
                translatedMessage(GroupFailure.Network().message!!),
                translatedMessage("Some message nobody translated"),
                stringResource(Res.string.badge_earned_share, "33.3"),
            )
        }
        assertEquals(
            listOf(
                "1 trajet enregistré",
                "3 trajets enregistrés",
                "Impossible de joindre le serveur. Vérifiez votre connexion et réessayez.",
                "Some message nobody translated",
                "33.3 % des utilisateurs de RND Tranzit MTL ont obtenu ce succès",
            ),
            french,
        )
        val english = renderIn(AppLanguage.English) {
            listOf(stringResource(Res.string.back_title), stringResource(Res.string.badge_earned_share, "33.3"))
        }
        assertEquals(listOf("You're back at the start!", "33.3% of RND Tranzit MTL users have earned this achievement"), english)
    }
}
