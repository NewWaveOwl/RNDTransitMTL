/*
 * Main author(s): Artiom (37%), Jimmy (35%), Caio (28%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (compass #118), ~33% of the lines
 */

package com.example.rnd_transit_mtl.View.settings.SettingsContent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary

/**
 * A settings row with a label on the left and a switch on the right; the whole row toggles.
 *
 * @param label What the switch controls.
 * @param enabled Whether it is on.
 * @param onEnabledChange Requests the opposite state.
 */
@Composable
internal fun SettingsSwitchRow(label: String, enabled: Boolean, onEnabledChange: (Boolean) -> Unit, interactive: Boolean = true) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = enabled, enabled = interactive, role = Role.Switch, onValueChange = onEnabledChange)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            color = TransitComplementary,
            style = MaterialTheme.typography.bodyLarge,
        )
        Switch(checked = enabled, onCheckedChange = null, enabled = interactive)
    }
}
