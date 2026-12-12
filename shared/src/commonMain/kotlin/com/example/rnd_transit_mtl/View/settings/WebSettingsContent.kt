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
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.data.authentication.*
import com.example.rnd_transit_mtl.layout.PageTitle
import com.example.rnd_transit_mtl.ui.theme.*

@Composable
internal fun WebSettingsContent(state: SettingsUIState,password: String,
    onName: (String) -> Unit,onPassword: (String) -> Unit,onPlanner: () -> Unit,onSave: () -> Unit) {
    val nav = LocalNavigator.current
    val session = LocalAccountSession.current as? AccountSession.SignedIn
    Column(Modifier.fillMaxSize().background(TransitWhite)) {
        PageTitle("Settings",1f,false)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(24.dp),verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Text("Account",fontSize = 26.sp,fontWeight = FontWeight.Bold)
                SettingsTextField("Display name",state.username,onName)
                session?.email?.let { Text("Email"); Text(it) }
                HorizontalDivider()
                SettingsTextField("New password",password,onPassword,isPassword = true)
                Button(onClick = onSave,enabled = state.username.isNotBlank() && state.saveStatus != SaveStatus.Saving) { Text(if(state.saveStatus == SaveStatus.Saving) "Saving…" else "Save changes") }
                if(state.saveStatus == SaveStatus.Saved) Text("Changes saved")
                if(state.saveStatus == SaveStatus.Failed) Text("Couldn’t save. Check your connection and retry.",color = MaterialTheme.colorScheme.error)
                HorizontalDivider()
                OutlinedButton(onClick = onPlanner) { Text("Open trip preferences") }
                OutlinedButton(onClick = { nav.navigate(ProfileScreenKey) }) { Text("View profile") }
            }
        }
    }
}
