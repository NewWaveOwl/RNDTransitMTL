package com.example.rnd_transit_mtl.View.profile
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ViewModels.Accounts.ProfileViewModel
import com.example.rnd_transit_mtl.ViewModels.Accounts.ProfileUiState
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.data.authentication.*
import com.example.rnd_transit_mtl.data.trips.*
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.layout.PageTitle
import com.example.rnd_transit_mtl.ui.theme.*
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.*

@Composable
internal fun WebProfileContent(model: ProfileViewModel?,state: ProfileUiState?) {
    val nav = LocalNavigator.current
    val session = LocalAccountSession.current as? AccountSession.SignedIn
    val store by LocalTripsStore.current.state
    val cloud = LocalCloudTrips.current
    var cloudTotals by remember(cloud) { mutableStateOf<ProfileTripTotals?>(null) }
    var totalsFailed by remember(cloud) { mutableStateOf(false) }
    var retryTotals by remember(cloud) { mutableStateOf(0) }
    LaunchedEffect(cloud, cloud?.revision, retryTotals) {
        if (cloud != null) {
            totalsFailed = false
            totalsFailed = !tryCloudAction { cloudTotals = cloud.repository.profileTripTotals() }
        }
    }
    val totals = if (session == null) {
        ProfileTripTotals(store.completedTrips.size.toLong(), store.completedTrips.sumOf { it.distanceKm })
    } else {
        cloudTotals
    }
    Column(Modifier.fillMaxSize().background(TransitWhite)) {
        PageTitle("Profile",1f,false)
        BoxWithConstraints(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            val wide = maxWidth >= 800.dp
            val account: @Composable () -> Unit = {
                Column(Modifier.fillMaxWidth().background(TransitComplementary).padding(24.dp),verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Surface(color = TransitSelected,shape = RoundedCornerShape(39.dp)) {
                        Icon(painterResource(Res.drawable.web_vector_profile),null,tint = TransitComplementary,modifier = Modifier.padding(14.dp).size(50.dp))
                    }
                    Text(if(model == null) "Guest" else state?.account?.username ?: if(state?.accountLoadFailed == true) "Couldn’t load profile" else "Loading…",fontSize = 32.sp,color = TransitWhite,fontWeight = FontWeight.Bold)
                    session?.email?.let { Text(it,color = TransitWhite) }
                    Button(onClick = { nav.navigate(if(model == null) AuthScreenKey() else SettingsScreenKey) }) { Text(if(model == null) "Sign in" else "Account settings") }
                    if(model == null) OutlinedButton(onClick = { nav.navigate(AuthScreenKey(register = true)) }) { Text("Create an account",color = TransitWhite) }
                    Button(onClick = { nav.navigate(HistoryScreenKey) }) { Text("Your trip history") }
                    if(model != null) Button(onClick = model::signOut,enabled = state?.signingOut != true) { Text(if(state?.signingOut == true) "Signing out…" else "Sign out") }
                    if(state?.signOutError == true) Text("Couldn’t sign out. Try again.",color = TransitWhite)
                }
            }
            val achievements: @Composable () -> Unit = {
                Column(Modifier.padding(24.dp),verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    ProfileAchievements(web = true)
                    if (totals != null) {
                        Text("${totals.completedTrips} completed trips · ${(totals.distanceKm * 10).toLong() / 10.0} km")
                    }
                    if (totalsFailed) {
                        TextButton(onClick = { retryTotals++ }) { Text("Couldn’t load trip totals. Retry") }
                    } else if (totals == null && cloud != null) {
                        Text("Loading trip totals…")
                    }
                    TextButton(onClick = { nav.navigate(AboutScreenKey) }) { Text("About RND Transit") }
                }
            }
            if(wide) Row { Box(Modifier.weight(0.3f)) { account() }; Box(Modifier.weight(0.7f)) { achievements() } }
            else Column { account(); achievements() }
        }
    }
}
