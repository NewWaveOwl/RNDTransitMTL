/*
 * Main author(s): Artiom (92%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.View.current_trip.TripActionButton
import com.example.rnd_transit_mtl.View.current_trip.TripWarning
import com.example.rnd_transit_mtl.data.location.browserLocationPermissionHint
import com.example.rnd_transit_mtl.model.trip.TripPoint
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

// Layout settings — dp widths/padding and viewport fractions from the supplied layouts.
private val FallbackPanelMaximumWidth = 620.dp
private const val FallbackFailureMaximumHeightFraction = 0.65f

/**
 * Renders explicit request failures and a temporary manual-origin selection.
 *
 * @param failure Explicit validation, routing, or permission outcome.
 * @param detail Optional explanation without altering the saved request.
 * @param requestSummary Original request retained for retry.
 * @param pickingOrigin Whether map taps update a temporary point.
 * @param enabled Whether user actions accept input.
 * @param onChooseMap Enters map selection.
 * @param onConfirmOrigin Saves the temporary point only on confirmation.
 * @param onRetry Retries the request.
 * @param onEditSettings Returns to the planner with its draft intact.
 * @param onUnavailableAction Explains unavailable address search or GPS.
 * @param onCancelPicking Discards temporary selection.
 * @param modifier Parent layout constraints.
 * @param sampleLabel Explicit fixture label; null in the normal application.
 */
@Composable
internal fun Trip33FallbackContent(
    failure: Trip33Failure,
    detail: String,
    requestSummary: String,
    pickingOrigin: Boolean,
    enabled: Boolean,
    onChooseMap: () -> Unit,
    onConfirmOrigin: (TripPoint) -> Unit,
    onRetry: () -> Unit,
    onEditSettings: () -> Unit,
    onUnavailableAction: () -> Unit,
    onCancelPicking: () -> Unit,
    modifier: Modifier = Modifier,
    sampleLabel: String? = null,
    originPoint: GeoPoint? = null,
    onSignIn: () -> Unit = {},
    onWildMode: (() -> Unit)? = null,
) {
    var selectedX by rememberSaveable(pickingOrigin) { mutableStateOf<Float?>(null) }
    var selectedY by rememberSaveable(pickingOrigin) { mutableStateOf<Float?>(null) }
    var failurePanelHeightPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val permissionDenied = failure == Trip33Failure.PermissionDenied
    val permission = permissionDenied || failure == Trip33Failure.LocationUnavailable
    val x = selectedX
    val y = selectedY
    val selected = if (x != null && y != null) TripPoint(stringResource(Res.string.origin_selected_point), x, y) else null

    BoxWithConstraints(modifier.fillMaxSize()) {
        val panelWidth = maxWidth.coerceAtMost(FallbackPanelMaximumWidth)
        val panelTop = maxHeight - with(density) { failurePanelHeightPx.toDp() }
        TransitMap(
            data = TransitMapData(
                browsing = true,
                sharedTripFlow = true,
                interactive = enabled,
                pin = originPoint,
                bottomInset = maxHeight - panelTop,
                cameraInsetsReady = failurePanelHeightPx > 0,
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            FigmaOriginMap(
                origin = if (pickingOrigin) selected else null,
                enabled = enabled,
                onPick = if (pickingOrigin) {
                    { point ->
                        selectedX = point.x
                        selectedY = point.y
                    }
                } else null,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (permission && !pickingOrigin) {
            TripWarning(
                title = stringResource(if (permissionDenied) Res.string.fallback_location_off else Res.string.fallback_location_unavailable),
                detail = if (permissionDenied) {
                    browserLocationPermissionHint()
                        ?: stringResource(Res.string.fallback_still_plan)
                } else stringResource(Res.string.fallback_try_location_again_body),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
                    .width(panelWidth),
            )
        }

        if (sampleLabel != null) {
            Surface(
                color = TransitWhite,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 16.dp, top = 112.dp),
            ) {
                Text(sampleLabel, color = TransitMain, fontSize = 11.sp, modifier = Modifier.padding(6.dp))
            }
        }

        if (permission || pickingOrigin) {
            key(pickingOrigin) {
                OriginDockedSheet(
                    description = stringResource(if (pickingOrigin) Res.string.origin_panel_picker else Res.string.origin_panel_options),
                    title = if (pickingOrigin) selected?.label ?: stringResource(Res.string.fallback_choose_point)
                        else stringResource(Res.string.origin_choose_starting_point),
                    maxHeight = maxHeight * FallbackFailureMaximumHeightFraction,
                    modifier = Modifier.align(Alignment.BottomCenter).onSizeChanged { failurePanelHeightPx = it.height },
                ) {
                    if (pickingOrigin) {
                        OriginPickerActions(
                            confirmLabel = stringResource(Res.string.fallback_use_start),
                            hasDraft = selected != null,
                            enabled = enabled,
                            message = detail,
                            hasLiveMap = false,
                            onConfirm = { selected?.let(onConfirmOrigin) },
                            onBack = onCancelPicking,
                        )
                    } else {
                        OriginOptionsActions(
                            choicesLabel = stringResource(Res.string.fallback_choices_kept),
                            enabled = enabled,
                            message = detail,
                            locationLabel = stringResource(Res.string.fallback_try_location_again),
                            onChooseMap = onChooseMap,
                            onSearch = onUnavailableAction,
                            onRetryLocation = onUnavailableAction,
                        )
                    }
                }
            }
        } else {
            FallbackRouteFailureSheet(
                failure = failure,
                detail = detail,
                requestSummary = requestSummary,
                panelWidth = panelWidth,
                maxHeight = maxHeight,
                enabled = enabled,
                onRetry = onRetry,
                onEditSettings = onEditSettings,
                onSignIn = onSignIn,
                onChooseMap = onChooseMap,
                onWildMode = onWildMode,
                onMeasuredHeight = { failurePanelHeightPx = it },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        if (LocalTransitMap.current == null) Text(
            stringResource(Res.string.map_attribution_sample),
            color = TransitComplementary,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(y = (panelTop - 24.dp).coerceAtLeast(0.dp))
                .padding(start = 8.dp)
                .background(TransitWhite, RoundedCornerShape(4.dp))
                .padding(4.dp),
        )
    }
}

/** Teal failure summary sheet shown for NoRoute, ProviderUnavailable, and InvalidInput outcomes. */
@Composable
private fun FallbackRouteFailureSheet(
    failure: Trip33Failure,
    detail: String,
    requestSummary: String,
    panelWidth: Dp,
    maxHeight: Dp,
    enabled: Boolean,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    onEditSettings: () -> Unit,
    onMeasuredHeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onChooseMap: () -> Unit,
    onWildMode: (() -> Unit)?,
) {
    Column(
        modifier
            .width(panelWidth)
            .heightIn(max = maxHeight * FallbackFailureMaximumHeightFraction)
            .onSizeChanged { onMeasuredHeight(it.height) }
            .background(TransitComplementary)
            .verticalScroll(rememberScrollState()),
    ) {
        val title = when (failure) {
            Trip33Failure.NoRoute -> stringResource(Res.string.fallback_title_no_route)
            Trip33Failure.UnlinkedWalkingOrigin -> stringResource(Res.string.fallback_title_unlinked)
            Trip33Failure.SignInRequired -> stringResource(Res.string.fallback_title_sign_in)
            Trip33Failure.ProviderUnavailable -> stringResource(Res.string.fallback_title_provider)
            else -> stringResource(Res.string.fallback_title_check)
        }
        val explanation = detail.ifBlank {
            when (failure) {
                Trip33Failure.NoRoute -> stringResource(Res.string.fallback_body_no_route)
                Trip33Failure.UnlinkedWalkingOrigin -> stringResource(Res.string.fallback_body_unlinked)
                Trip33Failure.ProviderUnavailable -> stringResource(Res.string.fallback_body_provider)
                else -> stringResource(Res.string.fallback_body_check)
            }
        }
        TripWarning(title, explanation)

        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (failure == Trip33Failure.UnlinkedWalkingOrigin) {
                WildModeRecovery(onChooseMap, onWildMode, enabled)
                return@Column
            }
            Text(stringResource(Res.string.fallback_request_unchanged), color = TransitWhite, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(requestSummary, color = TransitWhite, fontSize = 14.sp)

            if (failure == Trip33Failure.SignInRequired) {
                TripActionButton(stringResource(Res.string.settings_sign_in), onSignIn, enabled = enabled)
                TripActionButton(stringResource(Res.string.fallback_change_start), onChooseMap, secondary = true, enabled = enabled)
                TripActionButton(stringResource(Res.string.fallback_back_to_planner), onEditSettings, secondary = true, enabled = enabled)
                return@Column
            }
            val provider = failure == Trip33Failure.ProviderUnavailable
            TripActionButton(
                label = stringResource(if (provider) Res.string.action_try_again else Res.string.fallback_adjust),
                onClick = if (provider) onRetry else onEditSettings,
                enabled = enabled,
            )
            TripActionButton(
                label = stringResource(if (provider) Res.string.fallback_edit_settings else Res.string.fallback_try_another),
                onClick = if (provider) onEditSettings else onRetry,
                secondary = true,
                enabled = enabled,
            )
            TripActionButton("Change starting point", onChooseMap, secondary = true, enabled = enabled)
        }
    }
}
