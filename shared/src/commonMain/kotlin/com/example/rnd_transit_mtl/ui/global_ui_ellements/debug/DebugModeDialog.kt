/*
 * Main author(s): Artiom (87%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.ui.global_ui_ellements.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.state.debug.DebugModeState
import com.example.rnd_transit_mtl.ui.global_ui_ellements.buttons.TransitFilledButton
import com.example.rnd_transit_mtl.ui.global_ui_ellements.buttons.TransitOutlineButton
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

// Layout settings — dp values and readable action labels shared by both choices.
private val DebugDialogCornerRadius = 24.dp
private val DebugDialogActionHeight = 52.dp
private val DebugDialogActionSpacing = 12.dp
private val DebugDialogActionFontSize = 16.sp

/**
 * Offers opt-in trip simulation playback while keeping normal app use the default.
 *
 * @param state App-scoped selection shared by the logo and active-trip coordinator.
 */
@Composable
internal fun DebugModeDialog(state: DebugModeState) {
    if (!state.isModeChooserVisible) return

    AlertDialog(
        onDismissRequest = state::dismissModeChooser,
        containerColor = TransitWhite,
        titleContentColor = TransitMain,
        textContentColor = TransitComplementary,
        shape = RoundedCornerShape(DebugDialogCornerRadius),
        title = { Text(stringResource(Res.string.debug_title), fontWeight = FontWeight.Bold) },
        text = {
            Text(
                stringResource(
                    Res.string.debug_body,
                    stringResource(if (state.simulationEnabled) Res.string.debug_simulation else Res.string.debug_normal),
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(DebugDialogActionSpacing)) {
                TransitFilledButton(
                    stringResource(Res.string.debug_simulation),
                    onClick = { state.selectSimulation(true) },
                    height = DebugDialogActionHeight,
                    fontSize = DebugDialogActionFontSize,
                )
                TransitOutlineButton(
                    stringResource(Res.string.debug_normal),
                    onClick = { state.selectSimulation(false) },
                    height = DebugDialogActionHeight,
                    fontSize = DebugDialogActionFontSize,
                )
            }
        },
    )
}
