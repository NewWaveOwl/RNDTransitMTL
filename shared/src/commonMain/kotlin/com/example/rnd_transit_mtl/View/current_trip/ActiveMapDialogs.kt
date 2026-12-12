package com.example.rnd_transit_mtl.View.current_trip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.*

// Layout settings — dp width limit, padding, and spacing for active-trip confirmation dialogs.
private val ActiveMapDialogMaximumWidth = 620.dp
private val ActiveMapDialogPadding = 24.dp
private val ActiveMapDialogSpacing = 16.dp

/**
 * Confirmation dialog shown before ending an active trip, with optional save-to-history choice.
 *
 * @param reference Short trip identifier suffix displayed in the dialog body.
 * @param alwaysSaveCancellation Whether cloud-backed sessions always persist cancelled trips.
 * @param actionsEnabled Whether confirmation actions accept clicks.
 * @param onConfirmCancel Called with whether to save the cancelled trip to History.
 * @param onDismiss Called when the user cancels the dialog or keeps travelling.
 */
@Composable
internal fun CancelTripConfirmationDialog(
    reference: String,
    alwaysSaveCancellation: Boolean,
    actionsEnabled: Boolean,
    onConfirmCancel: (keepInHistory: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = ActiveMapDialogMaximumWidth)
                .fillMaxWidth()
                .background(TransitWhite)
                .verticalScroll(rememberScrollState())
                .padding(ActiveMapDialogPadding),
            verticalArrangement = Arrangement.spacedBy(ActiveMapDialogSpacing),
        ) {
            Text(
                stringResource(Res.string.cancel_title),
                color = TransitComplementary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
            )

            Text(
                stringResource(if (alwaysSaveCancellation) Res.string.cancel_saves else Res.string.cancel_ask_save, reference),
                color = TransitComplementary,
                fontSize = 16.sp,
            )

            TripActionButton(
                label = stringResource(Res.string.cancel_and_save),
                enabled = actionsEnabled,
                onClick = { onConfirmCancel(true) },
            )

            if (!alwaysSaveCancellation) {
                TripActionButton(
                    label = stringResource(Res.string.cancel_without_saving),
                    enabled = actionsEnabled,
                    secondary = true,
                    onClick = { onConfirmCancel(false) },
                )
            }

            TripActionButton(
                label = stringResource(Res.string.keep_travelling),
                secondary = true,
                onClick = onDismiss,
            )
        }
    }
}

/**
 * Confirmation dialog shown before manually completing a return trip or simulated sample trip.
 *
 * @param isReturnTrip Whether the active trip is a return leg back to the original start.
 * @param actionsEnabled Whether confirmation actions accept clicks.
 * @param onConfirmFinish Called when the user confirms trip completion.
 * @param onDismiss Called when the user cancels the dialog or keeps travelling.
 */
@Composable
internal fun FinishTripConfirmationDialog(
    isReturnTrip: Boolean,
    actionsEnabled: Boolean,
    onConfirmFinish: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier
                .widthIn(max = ActiveMapDialogMaximumWidth)
                .fillMaxWidth()
                .background(TransitWhite)
                .verticalScroll(rememberScrollState())
                .padding(ActiveMapDialogPadding),
            verticalArrangement = Arrangement.spacedBy(ActiveMapDialogSpacing),
        ) {
            Text(
                if (isReturnTrip) stringResource(Res.string.finish_return_title) else stringResource(Res.string.finish_title),
                color = TransitComplementary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (isReturnTrip) {
                    stringResource(Res.string.finish_return_body)
                } else {
                    stringResource(Res.string.finish_body)
                },
                color = TransitComplementary,
            )
            TripActionButton(
                label = if (isReturnTrip) stringResource(Res.string.finish_return_yes) else stringResource(Res.string.finish_yes),
                onClick = onConfirmFinish,
                enabled = actionsEnabled,
            )
            TripActionButton(
                label = stringResource(Res.string.keep_travelling),
                onClick = onDismiss,
                secondary = true,
            )
        }
    }
}
