package com.example.rnd_transit_mtl.View.settings.SettingsContent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ViewModels.Settings.SaveStatus
import com.example.rnd_transit_mtl.ViewModels.Settings.SettingsUIState
import com.example.rnd_transit_mtl.ui.global_ui_ellements.buttons.TransitOutlineButton
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary

@Composable
internal fun LeaderboardSetting(state: SettingsUIState, onChange: (Boolean?) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val enabled = state.participates
        val title = "Participate in leaderboards"
        if (enabled == null) {
            Text(title, color = TransitComplementary, style = MaterialTheme.typography.bodyLarge)
            if (state.leaderboardStatus == SaveStatus.Failed) {
                Text("Couldn’t confirm your leaderboard setting.", color = TransitComplementary)
                TransitOutlineButton("Retry", onClick = { onChange(null) })
            } else {
                Text("Loading…", color = TransitComplementary)
            }
        } else {
            SettingsSwitchRow(title, enabled, onChange, interactive = state.leaderboardStatus != SaveStatus.Saving)
        }
        Text(
            when {
                state.leaderboardStatus == SaveStatus.Saving && enabled != null -> "Saving…"
                enabled == false -> "You’re hidden from new rankings. You can still view them."
                else -> "When on, other registered riders can see your full display name, trip totals and badge count. Changes save immediately."
            },
            color = TransitComplementary, fontSize = 14.sp,
        )
    }
}
