package com.example.rnd_transit_mtl.View.settings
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
import com.example.rnd_transit_mtl.ViewModels.Settings.*
import com.example.rnd_transit_mtl.model.Accounts.TransportModes
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.data.authentication.*
import com.example.rnd_transit_mtl.layout.PageTitle
import com.example.rnd_transit_mtl.ui.theme.*

@Composable
internal fun WebSettingsContent(state: SettingsUIState,password: String,onMode: (TransportModes) -> Unit,
    onName: (String) -> Unit,onPassword: (String) -> Unit,onPlanner: () -> Unit,onSave: () -> Unit,onMinutes: (Int) -> Unit,
    onLeaderboardChange: (Boolean?) -> Unit) {
    val nav = LocalNavigator.current
    val session = LocalAccountSession.current as? AccountSession.SignedIn
    Column(Modifier.fillMaxSize().background(TransitWhite)) {
        PageTitle("Settings",1f,false)
        BoxWithConstraints(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            val wide = maxWidth >= 800.dp
            val defaults: @Composable () -> Unit = {
                Column(Modifier.fillMaxWidth().padding(24.dp),verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Text("Trip defaults",fontSize = 26.sp,fontWeight = FontWeight.Bold)
                    Text("Default available time",fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15,30,45,60).forEach { minutes -> FilterChip(state.availableTime.duration.inWholeMinutes == minutes.toLong(),{ onMinutes(minutes) },label = { Text("$minutes min") }) }
                    }
                    HorizontalDivider()
                    Text("Default transport",fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { TransportModes.entries.forEach { mode -> FilterChip(mode == state.mode,{ onMode(mode) },label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TransitSelected)) } }
                    CompassSoundSetting()
                    OutlinedButton(onClick = onPlanner) { Text("Open trip preferences") }
                    Button(onClick = onSave,enabled = state.username.isNotBlank() && state.saveStatus != SaveStatus.Saving) { Text(if(state.saveStatus == SaveStatus.Saving) "Saving…" else "Save changes") }
                    if(state.saveStatus == SaveStatus.Saved) Text("Changes saved")
                    if(state.saveStatus == SaveStatus.Failed) Text("Couldn’t save. Check your connection and retry.",color = MaterialTheme.colorScheme.error)
                }
            }
            val account: @Composable () -> Unit = {
                Column(Modifier.fillMaxWidth().padding(24.dp),verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Text("Account",fontSize = 26.sp,fontWeight = FontWeight.Bold)
                    LeaderboardSetting(state, onLeaderboardChange)
                    SettingsTextField("Display name",state.username,onName)
                    session?.email?.let { Text("Email"); Text(it) }
                    HorizontalDivider()
                    SettingsTextField("New password",password,onPassword,isPassword = true)
                    OutlinedButton(onClick = { nav.navigate(ProfileScreenKey) }) { Text("View profile") }
                    Text("Saved defaults apply to your next trip request.")
                }
            }
            if(wide) Row { Box(Modifier.weight(0.6f)) { defaults() }; Box(Modifier.weight(0.4f)) { account() } }
            else Column { defaults(); account() }
        }
    }
}
