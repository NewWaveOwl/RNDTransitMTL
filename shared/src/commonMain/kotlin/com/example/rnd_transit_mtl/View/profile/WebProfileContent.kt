/*
 * Main author(s): Artiom (57%), Jimmy (24%)
 * AI-generated: [to confirm]
 */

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
import com.example.rnd_transit_mtl.ui.language.stringResource
import org.jetbrains.compose.resources.pluralStringResource
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat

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
        PageTitle(stringResource(Res.string.profile_page_title),1f,false)
        BoxWithConstraints(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            val wide = maxWidth >= 800.dp
            val account: @Composable () -> Unit = {
                Column(Modifier.fillMaxWidth().background(TransitComplementary).padding(24.dp),verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Surface(color = TransitSelected,shape = RoundedCornerShape(39.dp)) {
                        Icon(painterResource(Res.drawable.web_vector_profile),null,tint = TransitComplementary,modifier = Modifier.padding(14.dp).size(50.dp))
                    }
                    Text(if(model == null) stringResource(Res.string.profile_guest) else state?.account?.username ?: stringResource(if(state?.accountLoadFailed == true) Res.string.profile_load_failed else Res.string.profile_loading),fontSize = 32.sp,color = TransitWhite,fontWeight = FontWeight.Bold)
                    session?.email?.let { Text(it,color = TransitWhite) }
                    Button(onClick = { nav.navigate(if(model == null) AuthScreenKey() else SettingsScreenKey) }) { Text(stringResource(if(model == null) Res.string.settings_sign_in else Res.string.profile_account_settings)) }
                    if(model == null) OutlinedButton(onClick = { nav.navigate(AuthScreenKey(register = true)) }) { Text(stringResource(Res.string.auth_create_an_account),color = TransitWhite) }
                    Button(onClick = { nav.navigate(HistoryScreenKey) }) { Text(stringResource(Res.string.profile_trip_history)) }
                    if(model != null) Button(onClick = model::signOut,enabled = state?.signingOut != true) { Text(stringResource(if(state?.signingOut == true) Res.string.profile_signing_out else Res.string.profile_sign_out)) }
                    if(state?.signOutError == true) Text(stringResource(Res.string.profile_sign_out_retry),color = TransitWhite)
                }
            }
            val achievements: @Composable () -> Unit = {
                Column(Modifier.padding(24.dp),verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    ProfileAchievements(web = true)
                    if (totals != null) {
                        Text(pluralStringResource(Res.plurals.profile_totals, totals.completedTrips.toInt(), totals.completedTrips, LocalDistanceFormat.current.distance(totals.distanceKm, roundDown = true)))
                    }
                    if (totalsFailed) {
                        TextButton(onClick = { retryTotals++ }) { Text(stringResource(Res.string.profile_totals_failed)) }
                    } else if (totals == null && cloud != null) {
                        Text(stringResource(Res.string.profile_totals_loading))
                    }
                    TextButton(onClick = { nav.navigate(AboutScreenKey) }) { Text(stringResource(Res.string.profile_about)) }
                }
            }
            if(wide) Row { Box(Modifier.weight(0.3f)) { account() }; Box(Modifier.weight(0.7f)) { achievements() } }
            else Column { account(); achievements() }
        }
    }
}
