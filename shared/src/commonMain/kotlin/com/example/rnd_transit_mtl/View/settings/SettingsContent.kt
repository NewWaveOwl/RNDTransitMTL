package com.example.rnd_transit_mtl.View.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.example.rnd_transit_mtl.ui.language.AppLanguage
import com.example.rnd_transit_mtl.ui.language.LocalAppLanguage
import com.example.rnd_transit_mtl.ui.language.LocalAppLanguageChange
import com.example.rnd_transit_mtl.ui.theme.TransitSelected
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.*

// Layout settings — dimensions in dp from SettingsUIDesign.png (412 px reference width).
private val SettingsHorizontalPadding = 16.dp
private val SettingsVerticalPadding = 16.dp
private val SettingsSectionSpacing = 16.dp
private val SettingsFieldMinimumHeight = 66.dp
private val SettingsFieldCornerRadius = 16.dp
private val SettingsButtonHeight = 52.dp
private val LanguageChipMinimumHeight = 44.dp
private val LanguageChipCornerRadius = 14.dp

/**
 * Stateless Settings layout, previewable without a ViewModel.
 *
 * @param state Current editable settings.
 * @param newPassword Password typed so far; empty means "don't change it".
 * @param onUsernameChange Requests a display-name edit.
 * @param onNewPasswordChange Requests a password-field edit.
 * @param onOpenTripPreferences Opens the planner's trip preferences.
 * @param onSave Saves the display name and, if typed, the new password.
 */
@Composable
internal fun SettingsContent(
    state: SettingsUIState,
    newPassword: String,
    onUsernameChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onOpenTripPreferences: () -> Unit,
    onSave: () -> Unit,
    shakeToOpenCompass: Boolean,
    onShakeToOpenCompassChange: (Boolean) -> Unit,
) {
    if (com.example.rnd_transit_mtl.layout.LocalBrowserLayout.current) {
        WebSettingsContent(state,newPassword,onUsernameChange,onNewPasswordChange,onOpenTripPreferences,onSave)
        return
    }
    Column(Modifier.fillMaxSize().background(TransitWhite)) {
        PageTitle(title = stringResource(SettingsScreenKey.screenTitle), layoutScale = 1f, highlighted = false)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(TransitWhite)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SettingsHorizontalPadding, vertical = SettingsVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(SettingsSectionSpacing),
        ) {
            Text(
                stringResource(Res.string.settings_title),
                color = TransitComplementary,
                fontSize = 28.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
            )

            CompassShakeSetting(shakeToOpenCompass, onShakeToOpenCompassChange)

            LanguageSetting()

            TransitOutlineButton(
                stringResource(Res.string.settings_open_trip_preferences),
                onClick = onOpenTripPreferences,
                height = SettingsButtonHeight,
                fontSize = 15.sp,
            )

            LocationAccuracySettingsEntry()

            SettingsTextField(stringResource(Res.string.settings_display_name), state.username, onUsernameChange)

            SettingsTextField(stringResource(Res.string.settings_new_password), newPassword, onNewPasswordChange, isPassword = true)

            val saving = state.saveStatus == SaveStatus.Saving
            TransitFilledButton(
                stringResource(if (saving) Res.string.settings_saving else Res.string.settings_save_changes),
                onClick = onSave,
                height = SettingsButtonHeight,
                fontSize = 15.sp,
                enabled = state.username.isNotBlank() && !saving,
            )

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
}

/**
 * Guest fallback for Settings when no signed-in account repository is available.
 *
 * @param onSignIn Opens the sign-in screen so the guest can authenticate and manage settings.
 */
@Composable
internal fun GuestSettingsContent(
    onSignIn: () -> Unit,
    shakeToOpenCompass: Boolean,
    onShakeToOpenCompassChange: (Boolean) -> Unit,
) {
    Column(Modifier.fillMaxSize().background(TransitWhite)) {
        PageTitle(title = stringResource(SettingsScreenKey.screenTitle), layoutScale = 1f, highlighted = false)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(TransitWhite)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SettingsHorizontalPadding, vertical = SettingsVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(SettingsSectionSpacing),
        ) {
            Text(
                stringResource(Res.string.settings_title),
                color = TransitComplementary,
                fontSize = 28.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
            )
            CompassShakeSetting(shakeToOpenCompass, onShakeToOpenCompassChange)

            LanguageSetting()
            Text(
                stringResource(Res.string.settings_guest_sign_in_hint),
                color = TransitComplementary,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            )
            TransitOutlineButton(
                stringResource(Res.string.settings_sign_in),
                onClick = onSignIn,
                height = SettingsButtonHeight,
                fontSize = 15.sp,
            )
        }
    }
}

@Composable
private fun CompassShakeSetting(enabled: Boolean, onEnabledChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = enabled, role = Role.Switch, onValueChange = onEnabledChange)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.settings_shake_to_open_compass),
            modifier = Modifier.weight(1f),
            color = TransitComplementary,
            style = MaterialTheme.typography.bodyLarge,
        )
        Switch(checked = enabled, onCheckedChange = null)
    }
}

/**
 * Language picker: one radio chip per [AppLanguage]. Language names are written in
 * their own language so a user can find theirs whatever the app is showing.
 */
@Composable
internal fun LanguageSetting() {
    val selected = LocalAppLanguage.current
    val onSelect = LocalAppLanguageChange.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(Res.string.settings_language),
            color = TransitComplementary,
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppLanguage.entries.forEach { language ->
                val isSelected = language == selected
                val shape = RoundedCornerShape(LanguageChipCornerRadius)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = LanguageChipMinimumHeight)
                        .clip(shape)
                        .background(if (isSelected) TransitSelected else TransitWhite, shape)
                        .border(1.dp, TransitMain, shape)
                        .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(language) }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        language.displayName(),
                        color = if (isSelected) TransitComplementary else TransitMain,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** "English" and "Français" stay untranslated; only the system option follows the app language. */
@Composable
private fun AppLanguage.displayName(): String = when (this) {
    AppLanguage.System -> stringResource(Res.string.settings_language_system)
    AppLanguage.English -> "English"
    AppLanguage.French -> "Français"
}

/**
 * Outlined label-above-value field matching the design's Display name and New password boxes.
 *
 * @param label Caption above the value.
 * @param value Current text.
 * @param onValueChange Requests a text edit.
 * @param isPassword Masks the text and shows the password keyboard.
 */
@Composable
internal fun SettingsTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isPassword: Boolean = false,
) {
    val shape = RoundedCornerShape(SettingsFieldCornerRadius)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = TransitComplementary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
        ),
        cursorBrush = SolidColor(TransitMain),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = if (isPassword) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { innerTextField ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SettingsFieldMinimumHeight)
                    .background(TransitWhite, shape)
                    .border(1.dp, TransitMain, shape)
                    .padding(horizontal = SettingsHorizontalPadding, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(label, color = TransitComplementary, fontSize = 12.sp, lineHeight = 17.sp)
                innerTextField()
            }
        },
    )
}
