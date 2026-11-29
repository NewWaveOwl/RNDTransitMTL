package com.example.rnd_transit_mtl.View.profile
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ViewModels.Accounts.ProfileViewModel
import com.example.rnd_transit_mtl.ViewModels.Accounts.ProfileUiState
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.data.authentication.*
import com.example.rnd_transit_mtl.data.trips.*
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.model.trip.Trip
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
    var history by remember(cloud) { mutableStateOf<List<Trip>?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(cloud) { if (cloud != null) failed = !tryCloudAction { history = cloud.history() } }
    val trips = (store.completedTrips + history.orEmpty()).distinctBy { it.id }
    val distance = trips.sumOf { it.distanceKm }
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
                    Text("Achievements",fontSize = 28.sp,fontWeight = FontWeight.Bold)
                    Text("${listOf(trips.isNotEmpty(),distance >= 1,distance >= 100,trips.size >= 10,false,false).count { it }} of 6 earned",color = TransitMain)
                    if (cloud != null && history == null) Text(if(failed) "Couldn’t load cloud achievements." else "Loading achievements…")
                    FlowRow(maxItemsInEachRow = 3,horizontalArrangement = Arrangement.spacedBy(12.dp),verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val badges = listOf(
                            Triple("First trip",trips.isNotEmpty(),Res.drawable.web_badge_first_trip_active to Res.drawable.web_badge_first_trip_inactive),
                            Triple("First kilometre",distance >= 1,Res.drawable.web_badge_first_km_active to Res.drawable.web_badge_first_km_inactive),
                            Triple("100 kilometres",distance >= 100,Res.drawable.web_badge_hundred_km_active to Res.drawable.web_badge_hundred_km_inactive),
                            Triple("First group trip",false,Res.drawable.web_badge_group_active to Res.drawable.web_badge_group_inactive),
                            Triple("10 trips",trips.size >= 10,Res.drawable.web_badge_ten_trips_active to Res.drawable.web_badge_ten_trips_inactive),
                            Triple("Night trip",false,Res.drawable.web_badge_night_active to Res.drawable.web_badge_night_inactive))
                        badges.forEach { (label,earned,art) ->
                            Card(Modifier.width(190.dp).height(149.dp),colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFFF1F5F3))) {
                                Column(Modifier.fillMaxWidth().padding(8.dp),horizontalAlignment = Alignment.CenterHorizontally) {
                                    Image(painterResource(if(earned) art.first else art.second),if(earned) "Earned" else "Locked",Modifier.size(87.dp))
                                    Text(label,fontSize = 14.sp,fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Text("${trips.size} completed trips · ${(distance*10).toInt()/10.0} km")
                    TextButton(onClick = { nav.navigate(AboutScreenKey) }) { Text("About RND Transit") }
                }
            }
            if(wide) Row { Box(Modifier.weight(0.3f)) { account() }; Box(Modifier.weight(0.7f)) { achievements() } }
            else Column { account(); achievements() }
        }
    }
}
