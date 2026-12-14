/*
 * Main author(s): Caio (81%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3)
 */

package com.example.rnd_transit_mtl.View.settings.SettingsContent

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.rnd_transit_mtl.data.preferences.LocalPaceSpeeds

/**
 * [WalkPaceSetting] for guests: each valid speed is saved on this device as it is typed,
 * since guests have no account and no Save button. Hidden outside the app (previews).
 */
@Composable
internal fun DeviceWalkPaceSetting() {
    val speeds = LocalPaceSpeeds.current ?: return
    // The boxes may briefly hold an invalid value; only valid ones reach the device.
    var walk by remember { mutableStateOf<Double?>(speeds.walkSpeedKmh) }
    var dash by remember { mutableStateOf<Double?>(speeds.dashSpeedKmh) }
    WalkPaceSetting(
        walkSpeedKmh = walk,
        onWalkSpeedChange = { walk = it; speeds.update(it, null) },
        dashSpeedKmh = dash,
        onDashSpeedChange = { dash = it; speeds.update(null, it) },
    )
}
