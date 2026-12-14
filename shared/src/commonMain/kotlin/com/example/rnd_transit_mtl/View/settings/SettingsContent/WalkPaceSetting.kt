/*
 * Main author(s): Caio (62%), Artiom (35%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.settings.SettingsContent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.rnd_transit_mtl.data.preferences.SPEED_RANGE_KMH
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.pace_walk
import rnd_transit_mtl.shared.generated.resources.settings_dash_speed
import rnd_transit_mtl.shared.generated.resources.settings_speed_range
import rnd_transit_mtl.shared.generated.resources.settings_walking_speed

/**
 * Walking and dash/running speeds, used when Walk or Dash is picked in the planner.
 * Shown in km/h or mph to match the distance unit; always kept in km/h.
 *
 * Explains the allowed range while a speed is missing or outside it.
 *
 * @param walkSpeedKmh Walking speed in km/h, or null while not a number.
 * @param onWalkSpeedChange Requests a walking-speed edit, in km/h.
 * @param dashSpeedKmh Dash/running speed in km/h, or null while not a number.
 * @param onDashSpeedChange Requests a dash-speed edit, in km/h.
 */
@Composable
internal fun WalkPaceSetting(
    walkSpeedKmh: Double?,
    onWalkSpeedChange: (Double?) -> Unit,
    dashSpeedKmh: Double?,
    onDashSpeedChange: (Double?) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(Res.string.settings_walking_speed),
            color = TransitComplementary,
            style = MaterialTheme.typography.bodyLarge,
        )
        SpeedRow(stringResource(Res.string.pace_walk), walkSpeedKmh, onWalkSpeedChange)
        SpeedRow(stringResource(Res.string.settings_dash_speed), dashSpeedKmh, onDashSpeedChange)
        if (listOf(walkSpeedKmh, dashSpeedKmh).any { it == null || it !in SPEED_RANGE_KMH }) {
            val units = LocalDistanceFormat.current
            Text(
                stringResource(
                    Res.string.settings_speed_range,
                    "${speedBoundText(SPEED_RANGE_KMH.start, units.unit, lower = true)} ${units.speedSymbol}",
                    "${speedBoundText(SPEED_RANGE_KMH.endInclusive, units.unit, lower = false)} ${units.speedSymbol}",
                ),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}
