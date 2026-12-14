/*
 * Main author(s): Artiom (71%), Caio (29%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.ui.global_ui_ellements.location

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.data.location.LocationAccuracyState
import com.example.rnd_transit_mtl.data.location.LocationPermissionLevel
import com.example.rnd_transit_mtl.data.location.PlannerLocation
import com.example.rnd_transit_mtl.ui.global_ui_ellements.buttons.TransitOutlineButton
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import kotlin.math.roundToInt
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat

// Layout settings — dp dialog scroll height limit, section spacing, and button height.
private val LocationDialogMaxContentHeight = 420.dp
private val LocationDialogSectionSpacing = 12.dp
private val LocationDialogReadingSpacing = 4.dp
private val LocationDialogButtonHeight = 48.dp

/**
 * Modal diagnostics and troubleshooting dialog showing live permission, accuracy, and settings actions.
 *
 * @param location Shared planner location adapter supplying live accuracy readings, or null on non-Android hosts.
 * @param onDismiss Called when the user closes the dialog.
 */
@Composable
internal fun LocationAccuracyDialog(
    location: PlannerLocation?,
    onDismiss: () -> Unit,
) {
    val state = location?.accuracyMonitor?.state
    var headingHelp by rememberSaveable { mutableStateOf(false) }
    var settingsFailed by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TransitWhite,
        titleContentColor = TransitComplementary,
        textContentColor = TransitComplementary,
        title = { Text(stringResource(Res.string.loc_improve), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier
                    .heightIn(max = LocationDialogMaxContentHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LocationDialogSectionSpacing),
            ) {
                if (state == null) {
                    Text(stringResource(Res.string.loc_android_only))
                } else {
                    LocationDiagnosticsSummary(state)
                    if (state.permission != LocationPermissionLevel.Precise) {
                        Text(stringResource(Res.string.loc_app_settings_body))
                        TransitOutlineButton(
                            stringResource(Res.string.loc_open_app_settings),
                            onClick = { settingsFailed = !location.openAppLocationSettings() },
                            height = LocationDialogButtonHeight,
                            fontSize = 14.sp,
                        )
                    }
                    Text(stringResource(Res.string.loc_device_body))
                    TransitOutlineButton(
                        stringResource(Res.string.loc_open_location_settings),
                        onClick = { settingsFailed = !location.openDeviceLocationSettings() },
                        height = LocationDialogButtonHeight,
                        fontSize = 14.sp,
                    )
                    if (settingsFailed) {
                        Text(stringResource(Res.string.loc_settings_failed_long))
                    }
                    Text(stringResource(Res.string.loc_signal_body))
                    TextButton(onClick = { headingHelp = !headingHelp }) {
                        Text(stringResource(if (headingHelp) Res.string.loc_hide_direction_help else Res.string.loc_direction_wrong), color = TransitMain)
                    }
                    if (headingHelp) {
                        Text(stringResource(Res.string.loc_heading_body))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_done), color = TransitMain) } },
    )
}

/** Renders the permission, device-location status, estimated accuracy, and last-reading age block. */
@Composable
private fun LocationDiagnosticsSummary(state: LocationAccuracyState) {
    Column(verticalArrangement = Arrangement.spacedBy(LocationDialogReadingSpacing)) {
        Text(locationPermissionLabel(state), fontWeight = FontWeight.Bold)
        Text(
            stringResource(
                Res.string.loc_device_location,
                stringResource(
                    when (state.locationEnabled) {
                        true -> Res.string.loc_on
                        false -> Res.string.loc_off
                        null -> Res.string.loc_checking
                    }
                ),
            ),
        )
        Text(
            stringResource(
                Res.string.loc_estimated_accuracy,
                state.accuracyMeters?.let {
                    stringResource(Res.string.loc_about_distance, LocalDistanceFormat.current.shortDistance(it.coerceAtMost(Int.MAX_VALUE.toDouble())))
                } ?: stringResource(Res.string.loc_waiting_reading),
            ),
        )
        Text(
            stringResource(
                Res.string.loc_last_reading,
                when (val age = state.readingAgeSeconds) {
                    null -> stringResource(Res.string.loc_no_reading)
                    0L -> stringResource(Res.string.loc_just_now)
                    in 1L..59L -> pluralStringResource(Res.plurals.loc_seconds_ago, age.toInt(), age.toInt())
                    else -> (age / 60L).toInt().let { pluralStringResource(Res.plurals.loc_minutes_ago, it, it) }
                },
            ),
        )
    }
}

/**
 * Formats the user-facing permission-level status line for [state].
 *
 * @param state Current location-accuracy snapshot.
 * @return Human-readable permission description.
 */
@Composable
internal fun locationPermissionLabel(state: LocationAccuracyState): String = stringResource(
    Res.string.loc_permission,
    stringResource(
        when (state.permission) {
            LocationPermissionLevel.Precise -> Res.string.loc_precise
            LocationPermissionLevel.Approximate -> Res.string.loc_approximate
            LocationPermissionLevel.Denied -> Res.string.loc_not_allowed
            LocationPermissionLevel.Unknown -> Res.string.loc_checking
        }
    ),
)
