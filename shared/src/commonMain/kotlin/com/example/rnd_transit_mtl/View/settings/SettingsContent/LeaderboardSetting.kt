/*
 * Main author(s): Artiom (96%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.settings.SettingsContent

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ViewModels.Settings.SaveStatus
import com.example.rnd_transit_mtl.ViewModels.Settings.SettingsUIState
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite

@Composable
internal fun LeaderboardSetting(state: SettingsUIState, onChange: (Boolean?) -> Unit) {
    val title = stringResource(Res.string.leaderboard_participate)
    var showDetails by remember { mutableStateOf(false) }
    val enabled = state.participates
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClickLabel = stringResource(Res.string.leaderboard_show_details)) { showDetails = true },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(title, Modifier.weight(1f, fill = false), color = TransitComplementary,
                    style = MaterialTheme.typography.bodyLarge)
                Box(Modifier.size(20.dp).border(1.5.dp, TransitMain, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Text("i", color = TransitMain, fontSize = 14.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (enabled != null) {
                Switch(checked = enabled, onCheckedChange = onChange,
                    modifier = Modifier.semantics { contentDescription = title },
                    enabled = state.leaderboardStatus != SaveStatus.Saving)
            } else if (state.leaderboardStatus == SaveStatus.Failed) {
                TextButton(onClick = { onChange(null) }) { Text(stringResource(Res.string.action_retry), color = TransitMain) }
            } else {
                Text(stringResource(Res.string.profile_loading), color = TransitComplementary)
            }
        }
        if (state.leaderboardStatus == SaveStatus.Failed) {
            Text(stringResource(Res.string.leaderboard_failed), color = TransitComplementary)
        }
    }
    if (showDetails) {
        AlertDialog(
            onDismissRequest = { showDetails = false },
            containerColor = TransitMain,
            shape = RoundedCornerShape(24.dp),
            title = { Text(title, color = TransitWhite, fontWeight = FontWeight.Bold) },
            text = { Text(
                stringResource(Res.string.leaderboard_details),
                color = TransitWhite,
            ) },
            confirmButton = {
                TextButton(onClick = { showDetails = false }) {
                    Text(stringResource(Res.string.leaderboard_got_it), color = TransitWhite, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}
