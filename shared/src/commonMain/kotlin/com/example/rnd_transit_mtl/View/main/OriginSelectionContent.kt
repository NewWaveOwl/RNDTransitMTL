/*
 * Main author(s): Artiom (96%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.rnd_transit_mtl.data.location.browserLocationPermissionHint
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.rnd_transit_mtl.data.location.LocalBrowserLocationPermissionHint
import com.example.rnd_transit_mtl.model.trip.TripPoint
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.DockedTripSheet
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitOrange
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.rnd_warning
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

private val OriginSheetPadding = 16.dp
private val OriginSheetSpacing = 10.dp
private const val OriginMapMinimumFraction = 0.3f
private val OriginWarningIconSize = 26.dp

/**
 * Docked location choices and map pin confirmation for the planner.
 *
 * @param origin Saved origin in options mode, or temporary point in picking mode.
 * @param minutes Current planned minutes, kept while choosing an origin.
 * @param locationAccessOff Explicit permission-off state; no live GPS is inferred.
 * @param picking Whether map taps choose a temporary point.
 * @param enabled Whether actions and back navigation accept input.
 * @param message Optional search or location availability feedback.
 * @param onPick Reports a temporary source-image point.
 * @param onChooseMap Enters map selection.
 * @param onConfirm Accepts the temporary point.
 * @param onSearch Requests address search.
 * @param onRetryLocation Requests current location.
 * @param onBack Cancels the current mode.
 * @param modifier Parent layout constraints.
 * @param liveMapData Optional live platform map data; null uses [FigmaOriginMap].
 * @param draftLabel Optional formatted coordinate/place label for the staged live-map pin.
 */
@Composable
internal fun OriginSelectionContent(
    origin: TripPoint?,
    minutes: Int,
    locationAccessOff: Boolean,
    picking: Boolean,
    enabled: Boolean,
    message: String?,
    onPick: (TripPoint) -> Unit,
    onChooseMap: () -> Unit,
    onConfirm: () -> Unit,
    onSearch: () -> Unit,
    onRetryLocation: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    liveMapData: TransitMapData? = null,
    draftLabel: String? = null,
) {
    val backState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(state = backState, isBackEnabled = enabled, onBackCompleted = onBack)

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .onPreviewKeyEvent {
                if (enabled && it.type == KeyEventType.KeyDown && it.key == Key.Escape) {
                    onBack()
                    true
                } else {
                    false
                }
            },
    ) {
        val panelWidth = maxWidth.coerceAtMost(ProposalPanelMaxWidth)
        val sheetMaxHeight = (maxHeight * (1f - OriginMapMinimumFraction)).coerceAtLeast(1.dp)
        var sheetHeightPx by remember { mutableIntStateOf(0) }
        val sheetHeight = with(LocalDensity.current) { sheetHeightPx.toDp() }

        if (liveMapData != null) {
            TransitMap(
                liveMapData.copy(
                    sharedTripFlow = true,
                    bottomInset = sheetHeight,
                ),
                Modifier.fillMaxSize(),
            ) {}
        } else {
            FigmaOriginMap(
                origin = if (picking) origin else null,
                enabled = enabled,
                onPick = onPick,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (locationAccessOff && !picking) {
            LocationAccessOffBanner(
                panelWidth = panelWidth,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
            )
        }

        if (liveMapData == null) {
            SampleMapAttribution(Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = sheetHeight + 6.dp))
        }

        key(picking) {
            OriginDockedSheet(
                description = stringResource(if (picking) Res.string.origin_panel_picker else Res.string.origin_panel_options),
                title = if (picking) draftLabel ?: origin?.label ?: stringResource(Res.string.fallback_choose_point)
                    else stringResource(Res.string.origin_choose_starting_point),
                maxHeight = sheetMaxHeight,
                modifier = Modifier.align(Alignment.BottomCenter).onSizeChanged { sheetHeightPx = it.height },
            ) {
                if (picking) {
                    OriginPickerActions(
                        confirmLabel = stringResource(Res.string.origin_start_here),
                        hasDraft = origin != null || draftLabel != null,
                        enabled = enabled,
                        message = message,
                        hasLiveMap = liveMapData != null,
                        onConfirm = onConfirm,
                        onBack = onBack,
                    )
                } else {
                    OriginOptionsActions(
                        choicesLabel = stringResource(Res.string.origin_choices_kept, minutes),
                        enabled = enabled,
                        message = message,
                        locationLabel = stringResource(if (liveMapData != null) Res.string.origin_use_my_location else Res.string.fallback_try_location_again),
                        onChooseMap = onChooseMap,
                        onSearch = onSearch,
                        onRetryLocation = onRetryLocation,
                    )
                }
            }
        }
    }
}

/** Warning banner shown when location access is off and the user is choosing an origin option. */
@Composable
private fun LocationAccessOffBanner(
    panelWidth: Dp,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .width(panelWidth)
            .background(TransitOrange)
            .padding(start = 14.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(
            painterResource(Res.drawable.rnd_warning),
            contentDescription = null,
            modifier = Modifier.size(OriginWarningIconSize),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(Res.string.fallback_location_off),
                color = TransitComplementary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                browserLocationPermissionHint()
                    ?: stringResource(Res.string.fallback_still_plan),
                color = TransitComplementary,
                fontSize = 14.sp,
            )
        }
    }
}

@Composable
internal fun OriginDockedSheet(
    description: String,
    title: String,
    maxHeight: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxWidth().background(TransitComplementary), contentAlignment = Alignment.TopCenter) {
        DockedTripSheet(
            description = description,
            modifier = Modifier.widthIn(max = ProposalPanelMaxWidth).heightIn(max = maxHeight),
            contentPadding = PaddingValues(
                start = OriginSheetPadding,
                end = OriginSheetPadding,
                bottom = OriginSheetPadding,
            ),
        ) { scroll ->
            Column(
                Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(OriginSheetSpacing),
            ) {
                Text(title, color = TransitWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                content()
            }
        }
    }
}

@Composable
internal fun OriginPickerActions(
    confirmLabel: String,
    hasDraft: Boolean,
    enabled: Boolean,
    message: String?,
    hasLiveMap: Boolean,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
) {
    Text(
        stringResource(if (hasLiveMap) Res.string.origin_tap_to_pin else Res.string.fallback_sample_map_hint),
        color = TransitWhite,
        fontSize = 12.sp,
    )
    if (!message.isNullOrBlank()) {
        Text(message, color = TransitWhite, fontSize = 12.sp)
    }
    ProposalButton(confirmLabel, primary = true, onClick = onConfirm, enabled = enabled && hasDraft)
    ProposalButton(stringResource(Res.string.action_cancel), primary = false, onClick = onBack, enabled = enabled)
}

@Composable
internal fun OriginOptionsActions(
    choicesLabel: String,
    enabled: Boolean,
    message: String?,
    locationLabel: String,
    onChooseMap: () -> Unit,
    onSearch: () -> Unit,
    onRetryLocation: () -> Unit,
) {
    ProposalButton(stringResource(Res.string.fallback_search_place), primary = false, onClick = onSearch, enabled = enabled)
    ProposalButton(stringResource(Res.string.fallback_choose_point), primary = true, onClick = onChooseMap, enabled = enabled)
    ProposalButton(
        locationLabel,
        primary = false,
        onClick = onRetryLocation,
        enabled = enabled,
    )
    Text(choicesLabel, color = TransitWhite, fontSize = 12.sp)
    if (!message.isNullOrBlank()) {
        Text(message, color = TransitWhite, fontSize = 12.sp)
    }
}
