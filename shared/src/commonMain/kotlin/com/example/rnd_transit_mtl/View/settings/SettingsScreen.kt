/*
 * Main author(s): Artiom (49%), Caio (36%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (compass #118), ~13% of the lines
 */

package com.example.rnd_transit_mtl.View.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rnd_transit_mtl.View.settings.SettingsContent.GuestSettingsContent
import com.example.rnd_transit_mtl.View.settings.SettingsContent.SettingsContent
import com.example.rnd_transit_mtl.ViewModels.Settings.SettingsViewModel
import com.example.rnd_transit_mtl.navigation.AuthScreenKey
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.SettingsScreenKey
import com.example.rnd_transit_mtl.ui.units.LocalDistanceUnit
import com.example.rnd_transit_mtl.ui.language.LocalAppLanguage

// Layout settings — delegated to SettingsContent.kt.

/**
 * Connects the Settings design to [SettingsViewModel], or renders a sign-in prompt for guests.
 *
 * The new password is held only in this composable (never saved state) and is cleared after Save.
 * "Open trip preferences" returns to the last planner entry already in the back stack.
 *
 * @param viewModel Destination-scoped ViewModel owning editable settings state, or null for guests.
 */
@Composable
internal fun SettingsScreen(
    viewModel: SettingsViewModel?,
    shakeToOpenCompass: Boolean,
    onShakeToOpenCompassChange: (Boolean) -> Unit,
) {
    val navigator = LocalNavigator.current
    if (viewModel == null) {
        GuestSettingsContent(
            shakeToOpenCompass = shakeToOpenCompass,
            onShakeToOpenCompassChange = onShakeToOpenCompassChange,
            onSignIn = {
                if (navigator.current == SettingsScreenKey) {
                    navigator.navigate(AuthScreenKey())
                }
            },
        )
        return
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var newPassword by remember { mutableStateOf("") }
    val distanceUnit = LocalDistanceUnit.current
    val language = LocalAppLanguage.current

    SettingsContent(
        onLeaderboardChange = viewModel::updateLeaderboard,
        shakeToOpenCompass = shakeToOpenCompass,
        onShakeToOpenCompassChange = onShakeToOpenCompassChange,
        state = state,
        newPassword = newPassword,
        onUsernameChange = viewModel::onUsernameChange,
        onNewPasswordChange = { newPassword = it },
        onWalkSpeedChange = viewModel::onWalkSpeedChange,
        onDashSpeedChange = viewModel::onDashSpeedChange,
        onOpenTripPreferences = { navigator.popUntil(MainScreenKey) },
        onSave = {
            viewModel.save(newPassword, distanceUnit, language)
            newPassword = ""

        },
    )
}
