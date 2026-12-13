package com.example.rnd_transit_mtl.View.settings.previews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.rnd_transit_mtl.View.settings.SettingsContent.GuestSettingsContent
import com.example.rnd_transit_mtl.View.settings.SettingsContent.SettingsContent
import com.example.rnd_transit_mtl.ViewModels.Settings.SettingsUIState
import com.example.rnd_transit_mtl.layout.previews.NavigationPreviewHost
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.SettingsScreenKey

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
fun SettingsScreenPreview() {
    NavigationPreviewHost(
        MainScreenKey,
        SettingsScreenKey
    ) {
        SettingsContent(
            state = SettingsUIState(username = "Explorer"),
            newPassword = "password",
            onUsernameChange = {},
            onNewPasswordChange = {},
            onWalkSpeedChange = {},
            onDashSpeedChange = {},
            onOpenTripPreferences = {},
            onSave = {},
            shakeToOpenCompass = true,
            onShakeToOpenCompassChange = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
fun GuestSettingsScreenPreview() {
    NavigationPreviewHost(
        MainScreenKey,
        SettingsScreenKey
    ) {
        GuestSettingsContent(
            onSignIn = {},
            shakeToOpenCompass = false,
            onShakeToOpenCompassChange = {},
        )
    }
}
