/*
 * Main author(s): Artiom (57%), Caio (34%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (compass #118), ~8% of the lines
 */

package com.example.rnd_transit_mtl.View.settings.SettingsContent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.layout.PageTitle
import com.example.rnd_transit_mtl.navigation.SettingsScreenKey
import com.example.rnd_transit_mtl.ui.global_ui_ellements.buttons.TransitOutlineButton
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.settings_guest_sign_in_hint
import rnd_transit_mtl.shared.generated.resources.settings_sign_in
import rnd_transit_mtl.shared.generated.resources.settings_title
import androidx.compose.ui.graphics.Color
import com.example.rnd_transit_mtl.layout.PhonePageHeading
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.layout.scrollablePhoneTopPadding
import com.example.rnd_transit_mtl.ui.theme.PhonePageInset
import com.example.rnd_transit_mtl.ui.theme.PhoneSectionSpacing
import com.example.rnd_transit_mtl.ui.theme.PhoneTouchTarget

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
    val desktop = LocalBrowserLayout.current
    Column(Modifier.fillMaxSize().background(if (desktop) TransitWhite else Color.White)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .scrollablePhoneTopPadding()
                .padding(
                    horizontal = if (desktop) SettingsHorizontalPadding else PhonePageInset,
                    vertical = PhoneSectionSpacing,
                ),
            verticalArrangement = Arrangement.spacedBy(if (desktop) SettingsSectionSpacing else PhoneSectionSpacing),
        ) {
            if (desktop) {
                PageTitle(title = stringResource(SettingsScreenKey.screenTitle), layoutScale = 1f, highlighted = false)
            } else {
                PhonePageHeading(stringResource(SettingsScreenKey.screenTitle))
            }
            CompassShakeSetting(shakeToOpenCompass, onShakeToOpenCompassChange)

            CompassSoundSetting()

            AppUnitSetting()

            DeviceWalkPaceSetting()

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
                height = if (desktop) SettingsButtonHeight else PhoneTouchTarget,
                fontSize = 15.sp,
            )
        }
    }
}