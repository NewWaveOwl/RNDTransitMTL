package com.example.rnd_transit_mtl.View.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rnd_transit_mtl.ViewModels.Accounts.ProfileViewModel
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.layout.PageTitle
import com.example.rnd_transit_mtl.state.user.LocalNicknameSession
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.ic_account_circle
import com.example.rnd_transit_mtl.ui.global_ui_ellements.buttons.TransitFilledButton
import com.example.rnd_transit_mtl.ui.global_ui_ellements.buttons.TransitOutlineButton
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.*

/** @param viewModel null for guests; otherwise the signed-in user's profile. */
@Composable
internal fun ProfileScreen(viewModel: ProfileViewModel?) {
    val navigator = LocalNavigator.current
    val state = viewModel?.state?.collectAsStateWithLifecycle()?.value



    if (com.example.rnd_transit_mtl.layout.LocalBrowserLayout.current) {
        WebAchievementOverlay { WebProfileContent(viewModel, state) }
        return
    }
    Column(Modifier.fillMaxSize()) {
        PageTitle(title = stringResource(ProfileScreenKey.screenTitle), layoutScale = 1f, highlighted = false, browserTitle = stringResource(ProfileScreenKey.browserTitle))
        Column(
            Modifier.fillMaxWidth().weight(1f).background(Color(0xFFF8F8F8))
                .verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(Res.string.profile_title), color = TransitComplementary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))

            Icon(painterResource(Res.drawable.ic_account_circle), contentDescription = null,
                tint = TransitMain, modifier = Modifier.size(56.dp))

            Text(if (viewModel == null) stringResource(Res.string.profile_guest) else when {
                    state?.account != null -> state.account.username
                    state?.accountLoadFailed == true -> stringResource(Res.string.profile_load_failed)
                    else -> stringResource(Res.string.profile_loading)
                },
                color = TransitComplementary, fontSize = 24.sp, fontWeight = FontWeight.Bold)

            ProfileAchievements(web = false)

            Spacer(Modifier.height(2.dp))

            if (viewModel != null) {

                TransitOutlineButton(
                    stringResource(Res.string.profile_edit),
                    onClick = {
                        navigator.navigate(SettingsScreenKey)
                    },
                    enabled = viewModel != null

                )

            }



            if (viewModel == null) {
                TransitOutlineButton(stringResource(Res.string.settings_sign_in), onClick = { navigator.navigate(AuthScreenKey()) })
                TransitOutlineButton(stringResource(Res.string.auth_create_an_account), onClick = { navigator.navigate(AuthScreenKey(register = true)) })
            }
            TransitFilledButton(stringResource(Res.string.profile_trip_history), onClick = { navigator.navigate(HistoryScreenKey) })
            TransitOutlineButton(stringResource(Res.string.profile_about), onClick = { navigator.navigate(AboutScreenKey) })
            if (viewModel != null && state != null) {
                if (state.signOutError) Text(stringResource(Res.string.profile_sign_out_failed),
                    color = MaterialTheme.colorScheme.error)
                TransitOutlineButton(stringResource(if (state.signingOut) Res.string.profile_signing_out else Res.string.profile_sign_out),
                    onClick = viewModel::signOut)
            }
        }
    }
}

