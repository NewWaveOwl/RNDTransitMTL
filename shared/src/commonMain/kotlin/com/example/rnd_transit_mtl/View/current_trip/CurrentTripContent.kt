/*
 * Main author(s): Artiom (78%), Caio (22%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (live group trips #122), ~16% of the lines
 */

package com.example.rnd_transit_mtl.View.current_trip

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.boundedTripProgress
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.formatDemoDistanceKm
import com.example.rnd_transit_mtl.ViewModels.together.SharingStatus
import com.example.rnd_transit_mtl.model.group.GroupMapMarker
import com.example.rnd_transit_mtl.model.group.GroupSectionState
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.GroupTripSection
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.TripInformationPanel
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat

// Layout settings — maximum fraction of the viewport used by scrollable trip information.
private const val TripInformationMaximumHeightFraction = 0.6f
/** Map and compact progress footer; trip information appears only in a popup.
 * @param instruction Optional routing or explicitly labelled sample instruction.
 * @param locationState Explicit sample, stale, or missing reading state.
 * @param staleMessage Optional explanation for a stale reading.
 * @param simulationEnabled Whether debug playback and its manual finish action are available.
 * @param userPosition GPS point or an explicitly labelled estimate along the saved route.
 * @param onRequestLocation Requests a reading or permission when the user presses recenter.
 * @param groupSection Who is in the trip's group; [GroupSectionState.Solo] shows no section.
 * @param onRetryGroup Looks for the group again after a failed read, or null.
 * @param groupMarkers Other group members on the map; empty for a solo trip.
 * @param groupSharing Whether the user's position goes to the group.
 * @param onStopSharing Stops sharing the user's position.
 * @param onResumeSharing Shares it again.
 */
@Composable
fun CurrentTripContent(
    trip: Trip,
    progress: Float,
    actionsEnabled: Boolean,
    message: String?,
    onLeave: () -> Unit,
    onCancel: (keepInHistory: Boolean) -> Unit,
    onRequestReview: () -> Unit,
    onFinishRequested: () -> Unit,
    onOpenImageReference: () -> Unit,
    modifier: Modifier = Modifier,
    showTripInformation: Boolean = false,
    onDismissInformation: () -> Unit = {},
    onShowInformation: () -> Unit = {},
    instruction: ActiveMapInstruction? = null,
    locationState: TripLocationState = TripLocationState.Sample,
    staleMessage: String? = null,
    simulationEnabled: Boolean = true,
    userPosition: GeoPoint? = null,
    onRequestLocation: () -> Unit = {},
    userUncertaintyMeters: Double? = null,
    groupSection: GroupSectionState = GroupSectionState.Solo,
    onRetryGroup: (() -> Unit)? = null,
    groupMarkers: List<GroupMapMarker> = emptyList(),
    groupSharing: SharingStatus = SharingStatus.Off,
    onStopSharing: () -> Unit = {},
    onResumeSharing: () -> Unit = {},
) {
    val boundedProgress = boundedTripProgress(progress)
    val completed = boundedProgress == 1f
    BoxWithConstraints(modifier.fillMaxSize()) {
        val availableHeight = maxHeight
        ActiveMapContent(
            trip = trip,
            progress = boundedProgress,
            actionsEnabled = actionsEnabled,
            operationMessage = message,
            instruction = instruction,
            locationState = locationState,
            staleMessage = staleMessage,
            simulationEnabled = simulationEnabled,
            userPosition = userPosition,
            userUncertaintyMeters = userUncertaintyMeters,
            onRequestLocation = onRequestLocation,
            onFinish = { if (completed) onRequestReview() else onFinishRequested() },
            onConfirmCancel = onCancel,
            onShowInformation = onShowInformation,
            groupMarkers = groupMarkers,
            groupSharing = groupSharing,
            onStopSharing = onStopSharing,
            onResumeSharing = onResumeSharing,
            modifier = Modifier.fillMaxSize()
        )
        if (showTripInformation) {
            AlertDialog(
                onDismissRequest = onDismissInformation,
                containerColor = TransitWhite,
                titleContentColor = TransitMain,
                textContentColor = TransitMain,
                title = {
                    Text(trip.title, style = MaterialTheme.typography.titleLarge)
                },
                text = {
                    Column(
                        modifier = Modifier.heightIn(max = availableHeight * TripInformationMaximumHeightFraction)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = LocalDistanceFormat.current.distance(trip.distanceKm, decimals = 2).let { distance ->
                                if (simulationEnabled) stringResource(Res.string.distance_demo, distance) else distance
                            },
                            color = TransitMain
                        )
                        TripInformationPanel(
                            trip = trip,
                            onOpenImageReference = onOpenImageReference
                        )
                        GroupTripSection(
                            state = groupSection,
                            title = stringResource(Res.string.group_title),
                            contentColor = TransitMain,
                            onRetry = onRetryGroup,
                        )
                    }
                },
                confirmButton = {
                    // Trip cancellation is confirmed in the active-map panel.
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onLeave, enabled = actionsEnabled) {
                                Text(stringResource(Res.string.trip_return_to_go), color = TransitMain)
                            }
                            TextButton(onClick = onDismissInformation) {
                                Text(stringResource(Res.string.action_close), color = TransitMain)
                            }
                        }
                    }
                }
            )
        }
    }
}
