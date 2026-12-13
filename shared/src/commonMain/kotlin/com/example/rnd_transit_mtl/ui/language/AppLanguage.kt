package com.example.rnd_transit_mtl.ui.language

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.russhwolf.settings.Settings
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val APP_LANGUAGE_KEY = "appLanguage"

/**
 * Languages the app can be shown in.
 *
 * @property tag BCP 47 language tag, or null for [System], which follows the device.
 */
@Serializable
enum class AppLanguage(val tag: String?) {
    @SerialName("system") System(null),
    @SerialName("en") English("en"),
    @SerialName("fr") French("fr"),
}

/**
 * The language chosen in Settings, stored on this device.
 *
 * Creating it applies the saved language, so build it before any text is shown.
 */
internal class LanguagePreference(private val settings: Settings = Settings()) {
    var language by mutableStateOf(
        AppLanguage.entries.firstOrNull { it.name == settings.getStringOrNull(APP_LANGUAGE_KEY) }
            ?: AppLanguage.System
    )
        private set

    init {
        applyPlatformLanguage(language.tag)
    }

    fun update(value: AppLanguage) {
        settings.putString(APP_LANGUAGE_KEY, value.name)
        applyPlatformLanguage(value.tag)
        language = value
    }
}

/**
 * Makes the platform report [tag] as its locale, or the device locale again when null.
 *
 * String resources pick their language from the platform locale, so this is what
 * switches `stringResource` and `getString` between English and French.
 */
internal expect fun applyPlatformLanguage(tag: String?)

/**
 * The language in use. Static on purpose: changing it recomposes everything below
 * the provider without losing remembered state, so every `stringResource` call
 * re-reads the new locale.
 */
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.System }

/** Changes and saves the app language; a no-op outside the app (previews, tests). */
val LocalAppLanguageChange = staticCompositionLocalOf<(AppLanguage) -> Unit> { {} }

/** Provides [LocalAppLanguage] and [LocalAppLanguageChange] from [preference] to [content]. */
@Composable
internal fun ProvideAppLanguage(preference: LanguagePreference, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalAppLanguage provides preference.language,
        LocalAppLanguageChange provides preference::update,
        content = content,
    )
}
