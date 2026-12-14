/*
 * Main author(s): Caio (83%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3)
 */

package com.example.rnd_transit_mtl.View.settings.SettingsContent

import androidx.compose.runtime.Composable
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.settings_shake_to_open_compass

/** Switch for opening the Compass by shaking the phone. */
@Composable
internal fun CompassShakeSetting(enabled: Boolean, onEnabledChange: (Boolean) -> Unit) {
    SettingsSwitchRow(stringResource(Res.string.settings_shake_to_open_compass), enabled, onEnabledChange)
}
