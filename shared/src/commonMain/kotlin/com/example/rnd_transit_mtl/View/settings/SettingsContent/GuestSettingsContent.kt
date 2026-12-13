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
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.settings_guest_sign_in_hint
import rnd_transit_mtl.shared.generated.resources.settings_sign_in
import rnd_transit_mtl.shared.generated.resources.settings_title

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

            AppUnitSetting()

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