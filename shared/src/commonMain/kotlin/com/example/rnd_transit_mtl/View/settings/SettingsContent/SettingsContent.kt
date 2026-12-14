/*
 * Main author(s): Artiom (55%), Caio (42%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.settings.SettingsContent

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ViewModels.Settings.SaveStatus
import com.example.rnd_transit_mtl.ViewModels.Settings.SettingsUIState
import com.example.rnd_transit_mtl.layout.PageTitle
import com.example.rnd_transit_mtl.navigation.SettingsScreenKey
import com.example.rnd_transit_mtl.ui.global_ui_ellements.buttons.TransitFilledButton
import com.example.rnd_transit_mtl.ui.global_ui_ellements.buttons.TransitOutlineButton
import com.example.rnd_transit_mtl.ui.global_ui_ellements.location.LocationAccuracySettingsEntry
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import com.example.rnd_transit_mtl.View.settings.WebSettingsContent
import com.example.rnd_transit_mtl.layout.PhonePageHeading
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.ui.language.AppLanguage
import com.example.rnd_transit_mtl.ui.language.LocalAppLanguage
import com.example.rnd_transit_mtl.ui.language.LocalAppLanguageChange
import com.example.rnd_transit_mtl.ui.theme.TransitSelected
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import androidx.compose.ui.graphics.Color
import com.example.rnd_transit_mtl.layout.scrollablePhoneTopPadding
import com.example.rnd_transit_mtl.ui.theme.PhonePageInset
import com.example.rnd_transit_mtl.ui.theme.PhoneSectionSpacing
import com.example.rnd_transit_mtl.ui.theme.PhoneTouchTarget

// Layout settings — dimensions in dp from SettingsUIDesign.png (412 px reference width).
val SettingsHorizontalPadding = 16.dp
val SettingsVerticalPadding = 16.dp
val SettingsSectionSpacing = 16.dp
val SettingsFieldMinimumHeight = 66.dp
val SettingsFieldCornerRadius = 16.dp
val SettingsButtonHeight = 52.dp
val LanguageChipMinimumHeight = 60.dp
val LanguageChipCornerRadius = 14.dp

/**
 * Stateless Settings layout, previewable without a ViewModel.
 *
 * @param state Current editable settings.
 * @param newPassword Password typed so far; empty means "don't change it".
 * @param onUsernameChange Requests a display-name edit.
 * @param onNewPasswordChange Requests a password-field edit.
 * @param onWalkSpeedChange Requests a walking-speed edit, in km/h.
 * @param onDashSpeedChange Requests a dash/running-speed edit, in km/h.
 * @param onOpenTripPreferences Opens the planner's trip preferences.
 * @param onSave Saves the display name and preferences and, if typed, the new password.
 */
@Composable
internal fun SettingsContent(
    state: SettingsUIState,
    newPassword: String,
    onUsernameChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onWalkSpeedChange: (Double?) -> Unit,
    onDashSpeedChange: (Double?) -> Unit,
    onOpenTripPreferences: () -> Unit,
    onSave: () -> Unit,
    shakeToOpenCompass: Boolean,
    onShakeToOpenCompassChange: (Boolean) -> Unit,
    onLeaderboardChange: (Boolean?) -> Unit = {},
) {
    if (LocalBrowserLayout.current) {
        WebSettingsContent(
            state,
            newPassword,
            onUsernameChange,
            onNewPasswordChange,
            onOpenTripPreferences,
            onSave,
            onWalkSpeedChange,
            onDashSpeedChange,
            onLeaderboardChange,
        )
        return
    }
    Column(Modifier.fillMaxSize().background(Color.White).imePadding()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .scrollablePhoneTopPadding()
                .padding(horizontal = PhonePageInset, vertical = PhoneSectionSpacing),
            verticalArrangement = Arrangement.spacedBy(PhoneSectionSpacing),
        ) {
            PhonePageHeading(stringResource(SettingsScreenKey.screenTitle))

            LeaderboardSetting(state, onLeaderboardChange)

            AppUnitSetting()

            WalkPaceSetting(state.walkSpeedKmh, onWalkSpeedChange, state.dashSpeedKmh, onDashSpeedChange)

            CompassShakeSetting(shakeToOpenCompass, onShakeToOpenCompassChange)

            CompassSoundSetting()

            LanguageSetting()

            TransitOutlineButton(
                stringResource(Res.string.settings_open_trip_preferences),
                onClick = onOpenTripPreferences,
                height = PhoneTouchTarget,
                fontSize = 15.sp,
            )

            LocationAccuracySettingsEntry()

            SettingsTextField(stringResource(Res.string.settings_display_name), state.username, onUsernameChange)

            SettingsTextField(stringResource(Res.string.settings_new_password), newPassword, onNewPasswordChange, isPassword = true)
        }
        SettingsSaveAction(state, onSave)
    }
}

@Composable
internal fun SettingsSaveAction(state: SettingsUIState, onSave: () -> Unit) {
    Column(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
            .padding(horizontal = if (LocalBrowserLayout.current) 24.dp else PhonePageInset, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val saving = state.saveStatus == SaveStatus.Saving
        val enabled = state.username.isNotBlank() && state.speedsValid && !saving
        Box(Modifier.shadow(if (enabled) 5.dp else 0.dp, RoundedCornerShape(50))) {
            TransitFilledButton(
                stringResource(if (saving) Res.string.settings_saving else Res.string.settings_save_changes),
                onClick = onSave,
                height = PhoneTouchTarget,
                fontSize = 15.sp,
                enabled = enabled,
            )
        }

        when (state.saveStatus) {
            SaveStatus.Saved -> Text(
                stringResource(Res.string.settings_changes_saved),
                color = TransitComplementary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )

            SaveStatus.Failed -> Text(
                stringResource(Res.string.settings_save_failed),
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
            )

            else -> {}
        }
    }
}
