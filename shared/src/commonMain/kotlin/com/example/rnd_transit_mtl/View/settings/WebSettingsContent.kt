package com.example.rnd_transit_mtl.View.settings
import com.example.rnd_transit_mtl.View.settings.SettingsContent.LeaderboardSetting
import com.example.rnd_transit_mtl.View.settings.SettingsContent.WalkPaceSetting
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.View.settings.SettingsContent.LanguageSetting
import com.example.rnd_transit_mtl.View.settings.SettingsContent.SettingsTextField
import com.example.rnd_transit_mtl.ViewModels.Settings.*
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.data.authentication.*
import com.example.rnd_transit_mtl.layout.PageTitle
import com.example.rnd_transit_mtl.ui.theme.*
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.View.settings.SettingsContent.AppUnitSetting
import com.example.rnd_transit_mtl.View.settings.SettingsContent.CompassSoundSetting

@Composable
internal fun WebSettingsContent(state: SettingsUIState,password: String,
    onName: (String) -> Unit,onPassword: (String) -> Unit,onPlanner: () -> Unit,onSave: () -> Unit,
    onWalkSpeed: (Double?) -> Unit = {},onDashSpeed: (Double?) -> Unit = {},
    onLeaderboardChange: (Boolean?) -> Unit = {}) {
    val nav = LocalNavigator.current
    val session = LocalAccountSession.current as? AccountSession.SignedIn
    Column(Modifier.fillMaxSize().background(TransitWhite)) {
        PageTitle(stringResource(SettingsScreenKey.screenTitle),1f,false)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(24.dp),verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Text(stringResource(Res.string.settings_account),fontSize = 26.sp,fontWeight = FontWeight.Bold)
                LeaderboardSetting(state, onLeaderboardChange)
                SettingsTextField(
                    stringResource(Res.string.settings_display_name),
                    state.username,
                    onName
                )
                session?.email?.let { Text(stringResource(Res.string.settings_email)); Text(it) }
                HorizontalDivider()
                SettingsTextField(
                    stringResource(Res.string.settings_new_password),
                    password,
                    onPassword,
                    isPassword = true
                )
                HorizontalDivider()
                WalkPaceSetting(state.walkSpeedKmh,onWalkSpeed,state.dashSpeedKmh,onDashSpeed)
                Button(onClick = onSave,enabled = state.username.isNotBlank() && state.speedsValid && state.saveStatus != SaveStatus.Saving) { Text(stringResource(if(state.saveStatus == SaveStatus.Saving) Res.string.settings_saving else Res.string.settings_save_changes)) }
                if(state.saveStatus == SaveStatus.Saved) Text(stringResource(Res.string.settings_changes_saved))
                if(state.saveStatus == SaveStatus.Failed) Text(stringResource(Res.string.settings_save_failed),color = MaterialTheme.colorScheme.error)
                HorizontalDivider()
                LanguageSetting()
                AppUnitSetting()
                CompassSoundSetting()
                OutlinedButton(onClick = onPlanner) { Text(stringResource(Res.string.settings_open_trip_preferences)) }
                OutlinedButton(onClick = { nav.navigate(ProfileScreenKey) }) { Text(stringResource(Res.string.settings_view_profile)) }
            }
        }
    }
}
