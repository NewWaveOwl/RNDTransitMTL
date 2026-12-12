package com.example.rnd_transit_mtl.View.main

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.View.main.components.TripSearchBar
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.model.trip.TripPoint
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalSharedTransitMapHost
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.DockedTripSheet
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.language.walkingPaceLabel
import org.jetbrains.compose.resources.pluralStringResource

// Layout settings — dp limits for the trip search loading overlay; shared max width is in TripLabelValueField.kt.
private val LoadingPanelMaximumHeight = 300.dp
private val LoadingFieldPadding = 16.dp
private val LoadingPanelPadding = 24.dp
private val LoadingPanelSpacing = 16.dp
private val LoadingAttributionTopPadding = 90.dp
private val LoadingAttributionStartPadding = 8.dp

// Animation settings — milliseconds between rotating indeterminate search status messages.
private const val SEARCH_STATUS_ROTATION_DURATION_MILLIS = 4_000L

/**
 * Trip-generation loading overlay displayed below the application header while searching for routes.
 *
 * @param minutes Requested trip duration in minutes.
 * @param transportSummary Selected transport labels.
 * @param onCancel Cancels the pending search.
 * @param modifier Parent layout constraints.
 * @param origin Selected sample-map point shown during loading.
 * @param liveOrigin Confirmed geographic origin shown on the live map, when available.
 * @param originIsManual Whether the live map should center directly on [liveOrigin].
 * @param liveRecenterRequest Carries the confirmed origin camera request through the GO transition.
 */
@Composable
internal fun TripLoadingContent(
    minutes: Int,
    transportSummary: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    origin: TripPoint? = TripPoint(stringResource(Res.string.origin_current_location), 0.5f, 0.35f),
    liveOrigin: Place? = null,
    originIsManual: Boolean = true,
    liveRecenterRequest: Int = 0,
    wildWalkingPreference: String? = null,
) {
    val liveMap = LocalTransitMap.current != null
    val hostedMap = LocalSharedTransitMapHost.current != null
    val allowMapGestures = !LocalBrowserLayout.current
    val density = LocalDensity.current
    var panelHeight by remember { mutableIntStateOf(0) }
    Column(modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
            TransitMap(
                data = TransitMapData(
                    interactive = allowMapGestures,
                    sharedTripFlow = true,
                    browsing = true,
                    recenterRequest = liveRecenterRequest,
                    pin = liveOrigin?.point,
                    centerOnPin = originIsManual,
                    bottomInset = with(density) { if (hostedMap) panelHeight.toDp() else 0.dp },
                ),
                modifier = Modifier.fillMaxSize(),
            ) {
                FigmaOriginMap(origin = origin, enabled = allowMapGestures, modifier = Modifier.fillMaxSize())
            }

            TripLabelValueField(
                label = stringResource(Res.string.label_starting_point),
                value = liveOrigin?.label ?: origin?.label ?: stringResource(Res.string.fallback_search_place),
                showLocationIcon = true,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(LoadingFieldPadding)
                    .widthIn(max = ProposalPanelMaxWidth),
            )

            if (!liveMap) {
                SampleMapAttribution(
                    Modifier.align(Alignment.TopStart).padding(
                        top = LoadingAttributionTopPadding,
                        start = LoadingAttributionStartPadding,
                    ),
                )
            }
        }
        TripSearchPanel(
            minutes = minutes,
            transportSummary = transportSummary,
            onCancel = onCancel,
            wildWalkingPreference = wildWalkingPreference,
            modifier = Modifier.onSizeChanged { panelHeight = it.height },
        )
    }
}

/** The same indeterminate route search, whether shown over the map or below the compass. */
@Composable
internal fun TripSearchPanel(
    minutes: Int,
    transportSummary: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    wildWalkingPreference: String? = null,
    showWildModeLabel: Boolean = true,
) {
    val searchMessage by produceState(0) {
        while (true) {
            delay(SEARCH_STATUS_ROTATION_DURATION_MILLIS)
            value = (value + 1) % 3
        }
    }
    Box(modifier.fillMaxWidth().background(TransitComplementary), contentAlignment = Alignment.TopCenter) {
        DockedTripSheet(
            description = stringResource(Res.string.loading_panel),
            modifier = Modifier.widthIn(max = ProposalPanelMaxWidth).heightIn(max = LoadingPanelMaximumHeight),
            contentPadding = PaddingValues(
                start = LoadingPanelPadding,
                end = LoadingPanelPadding,
                bottom = LoadingPanelPadding,
            ),
        ) { scroll ->
            TripSearchBar()
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(scroll).padding(top = LoadingPanelSpacing),
                verticalArrangement = Arrangement.spacedBy(LoadingPanelSpacing),
            ) {
                if (wildWalkingPreference != null && showWildModeLabel) WildModeLabel()
                Crossfade(searchMessage, label = "Search status") { message ->
                    Text(
                        if (wildWalkingPreference == null) {
                            stringResource(listOf(Res.string.loading_looking_around, Res.string.loading_trying_routes, Res.string.loading_finding_fit)[message])
                        } else {
                            stringResource(listOf(Res.string.loading_looking_around, Res.string.loading_checking_area, Res.string.loading_mystery_point)[message])
                        },
                        color = TransitWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                Text(
                    text = if (wildWalkingPreference == null) {
                        stringResource(
                            Res.string.loading_checking_routes,
                            pluralStringResource(Res.plurals.minutes_count, minutes, minutes),
                            transportSummary,
                        )
                    } else stringResource(Res.string.loading_wild_pace, minutes, walkingPaceLabel(wildWalkingPreference)),
                    color = TransitWhite,
                    fontSize = 16.sp,
                )
            }
            ProposalButton(
                label = stringResource(Res.string.loading_cancel_search),
                primary = false,
                onClick = onCancel,
                modifier = Modifier.padding(top = LoadingPanelSpacing),
            )
        }
    }
}
