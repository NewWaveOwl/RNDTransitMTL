package com.example.rnd_transit_mtl.View.settings.SettingsContent

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.settings_shake_to_open_compass

/** Switch for opening the Compass by shaking the phone. */
@Composable
internal fun CompassShakeSetting(enabled: Boolean, onEnabledChange: (Boolean) -> Unit) {
    SettingsSwitchRow(stringResource(Res.string.settings_shake_to_open_compass), enabled, onEnabledChange)
}
