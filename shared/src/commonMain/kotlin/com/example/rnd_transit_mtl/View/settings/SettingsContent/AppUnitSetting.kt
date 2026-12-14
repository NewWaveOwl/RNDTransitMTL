/*
 * Main author(s): Caio (51%), Artiom (30%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (compass #118), ~20% of the lines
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.units.DistanceUnit
import com.example.rnd_transit_mtl.ui.units.LocalDistanceUnit
import com.example.rnd_transit_mtl.ui.units.LocalDistanceUnitChange
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.settings_distance_unit
import rnd_transit_mtl.shared.generated.resources.unit_kilometres
import rnd_transit_mtl.shared.generated.resources.unit_miles

/**
 * Switch between kilometres (off) and miles (on). It applies at once across the
 * app and is saved on this device; Save also stores it on the signed-in account.
 */
@Composable
internal fun AppUnitSetting() {
    val unit = LocalDistanceUnit.current
    val onUnitChange = LocalDistanceUnitChange.current
    val miles = unit == DistanceUnit.Miles
    val kilometresLabel = stringResource(Res.string.unit_kilometres)
    val milesLabel = stringResource(Res.string.unit_miles)
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = miles, role = Role.Switch) { useMiles ->
                onUnitChange(if (useMiles) DistanceUnit.Miles else DistanceUnit.Kilometres)
            }
            .semantics { stateDescription = if (miles) milesLabel else kilometresLabel }
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.settings_distance_unit),
            modifier = Modifier.weight(1f),
            color = TransitComplementary,
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            kilometresLabel,
            color = TransitComplementary,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (miles) FontWeight.Normal else FontWeight.Bold,
        )
        Switch(checked = miles, onCheckedChange = null)
        Text(
            milesLabel,
            color = TransitComplementary,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (miles) FontWeight.Bold else FontWeight.Normal,
        )
    }
}
