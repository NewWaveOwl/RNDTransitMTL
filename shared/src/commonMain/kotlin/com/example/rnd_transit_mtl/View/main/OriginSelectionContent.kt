package com.example.rnd_transit_mtl.View.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.rnd_transit_mtl.ui.global_ui_ellements.buttons.TripFlowButton
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.DockedTripSheet
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitOrange
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.rnd_warning

// Layout settings — dp dimensions and the Figma panel's reference-height fraction.
private val OriginPanelHorizontalPadding = 24.dp
private val OriginPanelSpacing = 16.dp
private const val OriginPanelTopFraction = 390f / 716f
private val OriginPickerPadding = 16.dp
private val OriginPickerSpacing = 10.dp
private const val OriginPickerMapMinimumFraction = 0.3f
private val OriginWarningIconSize = 26.dp

/**
 * Origin selection overlay matching permission frame 91:588.
 * Map picking is a temporary mode reached by its primary button.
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
        val optionsTop = maxHeight * OriginPanelTopFraction
        val optionsHeight = (maxHeight - optionsTop).coerceAtLeast(1.dp)
        val pickerMaxHeight = (maxHeight * (1f - OriginPickerMapMinimumFraction)).coerceAtLeast(1.dp)
        var pickerHeightPx by remember(picking) { mutableIntStateOf(0) }
        val pickerHeight = with(LocalDensity.current) { pickerHeightPx.toDp() }

        if (liveMapData != null) {
            TransitMap(
                liveMapData.copy(
                    sharedTripFlow = true,
                    bottomInset = if (picking) pickerHeight else optionsHeight,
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
            val attributionPosition = if (picking) {
                Modifier.align(Alignment.BottomStart).padding(bottom = pickerHeight + 6.dp)
            } else {
                Modifier.align(Alignment.TopStart).offset(y = (optionsTop - 24.dp).coerceAtLeast(0.dp))
            }
            SampleMapAttribution(attributionPosition.padding(start = 8.dp))
        }

        if (picking) {
            OriginPickerSheet(
                title = draftLabel ?: origin?.label ?: "Choose a point on the map",
                hasDraft = origin != null || draftLabel != null,
                enabled = enabled,
                message = message,
                hasLiveMap = liveMapData != null,
                onConfirm = onConfirm,
                onBack = onBack,
                maxHeight = pickerMaxHeight,
                modifier = Modifier.align(Alignment.BottomCenter).onSizeChanged { pickerHeightPx = it.height },
            )
        } else {
            OriginOptionsSheet(
                minutes = minutes,
                enabled = enabled,
                message = message,
                hasLiveMap = liveMapData != null,
                onChooseMap = onChooseMap,
                onSearch = onSearch,
                onRetryLocation = onRetryLocation,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = optionsTop)
                    .width(panelWidth)
                    .heightIn(max = optionsHeight),
            )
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
                "Location access is off",
                color = TransitComplementary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                LocalBrowserLocationPermissionHint.current
                    ?: "You can still plan a trip. Choose a starting point.",
                color = TransitComplementary,
                fontSize = 14.sp,
            )
        }
    }
}

/** Map pin confirmation uses the same docked sheet and actions as the trip preview. */
@Composable
private fun OriginPickerSheet(
    title: String,
    hasDraft: Boolean,
    enabled: Boolean,
    message: String?,
    hasLiveMap: Boolean,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
    maxHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth().background(TransitComplementary), contentAlignment = Alignment.TopCenter) {
        DockedTripSheet(
            description = "Location picker panel",
            modifier = Modifier.widthIn(max = ProposalPanelMaxWidth).heightIn(max = maxHeight),
            contentPadding = PaddingValues(
                start = OriginPickerPadding,
                end = OriginPickerPadding,
                bottom = OriginPickerPadding,
            ),
        ) { scroll ->
            Column(
                Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(OriginPickerSpacing),
            ) {
                Text(title, color = TransitWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (hasLiveMap) "Tap to place a pin. Drag to move the map."
                    else "Tap the sample map, or focus it and use arrow keys.",
                    color = TransitWhite,
                    fontSize = 12.sp,
                )
                if (!message.isNullOrBlank()) {
                    Text(message, color = TransitWhite, fontSize = 12.sp)
                }
                ProposalButton("Start here", primary = true, onClick = onConfirm, enabled = enabled && hasDraft)
                ProposalButton("Cancel", primary = false, onClick = onBack, enabled = enabled)
            }
        }
    }
}

/** Location choices shown before the user opens the map picker. */
@Composable
private fun OriginOptionsSheet(
    minutes: Int,
    enabled: Boolean,
    message: String?,
    hasLiveMap: Boolean,
    onChooseMap: () -> Unit,
    onSearch: () -> Unit,
    onRetryLocation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(TransitWhite)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = OriginPanelHorizontalPadding, vertical = OriginPanelSpacing),
        verticalArrangement = Arrangement.spacedBy(OriginPanelSpacing),
    ) {
        TripFlowButton("Search a place or address", onSearch, enabled, secondary = true)
        TripFlowButton("Choose a point on the map", onChooseMap, enabled)
        TripFlowButton(
            if (hasLiveMap) "Use my location" else "Try current location again",
            onRetryLocation,
            enabled,
            secondary = true,
        )
        Text(
            "Your $minutes-minute and transport choices are kept.",
            color = TransitComplementary,
            fontSize = 12.sp,
        )
        if (!message.isNullOrBlank()) {
            Text(message, color = TransitComplementary, fontSize = 12.sp)
        }
    }
}
