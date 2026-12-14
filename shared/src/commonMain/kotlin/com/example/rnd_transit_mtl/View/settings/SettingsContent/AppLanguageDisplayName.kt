/*
 * Main author(s): Caio (69%), Artiom (31%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.settings.SettingsContent

import androidx.compose.runtime.Composable
import com.example.rnd_transit_mtl.layout.LocalBrowserPlatform
import com.example.rnd_transit_mtl.ui.language.AppLanguage
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.settings_language_system

/** "English" and "Français" stay untranslated; only the system option follows the app language. */
@Composable
internal fun AppLanguage.displayName(): String = when (this) {
    AppLanguage.System -> stringResource(Res.string.settings_language_system)
    AppLanguage.English -> if (LocalBrowserPlatform.current) "english" else "English"
    AppLanguage.French -> if (LocalBrowserPlatform.current) "français" else "Français"
}
