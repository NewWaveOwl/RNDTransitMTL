/*
 * Main author(s): Artiom (93%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.current_trip

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripJourneyKind
import com.example.rnd_transit_mtl.ui.global_ui_ellements.transitions.tripPanelEntrance
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.TripSheetHandle
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.TripSheetTopPadding
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import kotlin.math.roundToInt
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

// Layout settings — dp padding, spacing, and drag-handle sizing for the active trip sheet.
private val ActiveSheetHorizontalPadding = 16.dp
private val ActiveSheetBottomPadding = 12.dp
private val ActiveSheetHeaderSpacing = 4.dp
private val ActiveSheetActionSpacing = 12.dp

/**
 * Continuously draggable bottom sheet displaying active trip progress, status notes, and controls.
 *
 * @param trip Stored active trip record.
 * @param fraction Bounded completion progress from 0 to 1.
 * @param completed Whether progress has reached 100%.
 * @param mainOverview Whether rendered in Main's resume-overview mode.
 * @param simulationEnabled Whether debug simulation mode is active.
 * @param locationState Current location tracking status.
 * @param operationMessage Optional status feedback from trip actions.
 * @param actionsEnabled Whether action buttons accept clicks.
 * @param mapInteractive Whether dragging and scrolling are currently enabled.
 * @param liveMap Whether the platform live map is active (governs panel entrance animation).
 * @param panelVisibleHeight Current height of the sheet clip window in dp.
 * @param panelMaxHeight Maximum expanded height of the sheet in dp.
 * @param panelExpansion Fractional sheet expansion in `0..1` for accessibility descriptions.
 * @param panelScroll Scroll state shared with nested-scroll drag coordination.
 * @param panelNestedScroll Nested scroll connection converting edge scrolls into sheet dragging.
 * @param onResizePanel Drag delta handler returning consumed vertical pixels.
 * @param onPanelDragStart Stops ongoing movement when the sheet is grabbed.
 * @param onPanelDragStop Receives the release velocity in pixels per second.
 * @param onPanelHeightChanged Called with the measured pixel height of the visible sheet.
 * @param onResume Called when the user resumes the active trip from Main overview.
 * @param onPrimaryFinishAction Called when the user taps Review trip, I'm back, or Finish trip.
 * @param onRequestCancel Called when the user taps Cancel to open confirmation.
 * @param onShowInformation Called when the user opens the trip information dialog.
 * @param modifier Configuration applied to the sheet root box.
 */
@Composable
internal fun ActiveMapBottomSheet(
    trip: Trip,
    fraction: Float,
    completed: Boolean,
    mainOverview: Boolean,
    simulationEnabled: Boolean,
    locationState: TripLocationState,
    operationMessage: String?,
    actionsEnabled: Boolean,
    mapInteractive: Boolean,
    liveMap: Boolean,
    panelVisibleHeight: Dp,
    panelMaxHeight: Dp,
    panelExpansion: Float,
    panelScroll: ScrollState,
    panelNestedScroll: NestedScrollConnection,
    onResizePanel: (Float) -> Float,
    onPanelDragStart: () -> Unit,
    onPanelDragStop: (Float) -> Unit,
    onPanelHeightChanged: (Int) -> Unit,
    onResume: () -> Unit,
    onPrimaryFinishAction: () -> Unit,
    onRequestCancel: () -> Unit,
    onShowInformation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textPanel = stringResource(Res.string.trip_progress_panel)
    val textPanelOpen = stringResource(Res.string.percent_open, (panelExpansion * 100).roundToInt())
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(panelVisibleHeight)
            .clipToBounds()
            .onSizeChanged { onPanelHeightChanged(it.height) }
            .tripPanelEntrance(liveMap)
            .background(TransitComplementary)
            .nestedScroll(panelNestedScroll)
            .draggable(
                state = rememberDraggableState { onResizePanel(it) },
                orientation = Orientation.Vertical,
                enabled = mapInteractive,
                onDragStarted = { onPanelDragStart() },
                onDragStopped = { onPanelDragStop(it) },
            )
            .semantics {
                contentDescription = textPanel
                stateDescription = textPanelOpen
            },
    ) {
        // Keep the full sheet below the viewport as it is pulled down, leaving only its handle.
        Column(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight(Alignment.Top, unbounded = true)
                .height(panelMaxHeight)
                .padding(
                    start = ActiveSheetHorizontalPadding,
                    end = ActiveSheetHorizontalPadding,
                    top = TripSheetTopPadding,
                    bottom = ActiveSheetBottomPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(ActiveSheetHeaderSpacing),
        ) {
            TripSheetHandle()

            Column(
                Modifier.weight(1f).verticalScroll(panelScroll, enabled = mapInteractive),
                verticalArrangement = Arrangement.spacedBy(ActiveSheetActionSpacing),
            ) {
                if (mainOverview) {
                    Text(
                        stringResource(Res.string.trip_still_running),
                        color = TransitWhite,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                val isReturn = trip.journey?.kind == TripJourneyKind.Return
                if (isReturn) {
                    Text(
                        stringResource(Res.string.trip_returning),
                        color = TransitWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    stringResource(if (isReturn) Res.string.trip_return_reference else Res.string.trip_current_reference, trip.title),
                    color = TransitWhite,
                    fontSize = 14.sp,
                )
                if (locationState == TripLocationState.NotTracking) {
                    Text(stringResource(Res.string.trip_progress_paused), color = TransitWhite, fontSize = 14.sp)
                }
                if (locationState == TripLocationState.Waiting) {
                    Text(stringResource(Res.string.trip_finding_location), color = TransitWhite, fontSize = 14.sp)
                }
                EstimatedTripProgress(trip, fraction)

                if (operationMessage != null) {
                    Text(
                        operationMessage,
                        color = TransitWhite,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }

                if (mainOverview) {
                    TripActionButton(
                        label = stringResource(Res.string.trip_resume_current),
                        enabled = actionsEnabled,
                        onClick = onResume,
                    )
                    Text(
                        stringResource(Res.string.trip_finish_before_new),
                        color = TransitWhite,
                        fontSize = 12.sp,
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(ActiveSheetActionSpacing)) {
                        if (completed || simulationEnabled || isReturn) {
                            TripActionButton(
                                label = when {
                                    completed -> stringResource(Res.string.web_review_trip)
                                    isReturn -> stringResource(Res.string.trip_back_at_start)
                                    else -> stringResource(Res.string.trip_finish)
                                },
                                enabled = actionsEnabled,
                                onClick = onPrimaryFinishAction,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        TripActionButton(
                            label = stringResource(Res.string.action_cancel),
                            secondary = true,
                            enabled = actionsEnabled && !completed,
                            onClick = onRequestCancel,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    TextButton(onClick = onShowInformation, enabled = actionsEnabled) {
                        Text(stringResource(Res.string.trip_information), color = TransitWhite)
                    }
                }
            }
        }
    }
}
