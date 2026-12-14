/*
 * Main author(s): Caio (57%), Jimmy (29%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3; Jimmy ML4B AI usage summary)
 * Not counted as human-written code: AI level-up (compass #118), ~7% of the lines
 */

package com.example.rnd_transit_mtl.View.settings.SettingsContent

import androidx.compose.runtime.Composable
import com.example.rnd_transit_mtl.View.compass.LocalCompassSoundPreference
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.settings_compass_sounds

/** Switch for the Compass sounds; shown only where the app provides the sound preference. */
@Composable
internal fun CompassSoundSetting() {
    val preference = LocalCompassSoundPreference.current ?: return
    SettingsSwitchRow(stringResource(Res.string.settings_compass_sounds), preference.enabled, preference::updateEnabled)
}
