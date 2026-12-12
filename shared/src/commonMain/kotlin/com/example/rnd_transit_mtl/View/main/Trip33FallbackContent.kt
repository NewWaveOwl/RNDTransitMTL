package com.example.rnd_transit_mtl.View.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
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
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.*

// Layout settings — dp widths/padding and viewport fractions from the supplied layouts.
private val FallbackPanelMaximumWidth = 620.dp
private val FallbackPanelHorizontalPadding = 24.dp
private val FallbackPanelSpacing = 16.dp
private const val FallbackPermissionTopFraction = 390f / 716f
private const val FallbackFailureMaximumHeightFraction = 0.65f

/**
 * Renders explicit request failures and a temporary manual-origin selection.
 *
 * @param failure Explicit validation, routing, or permission outcome.
 * @param detail Optional explanation without altering the saved request.
 * @param requestSummary Original request retained for retry.
 * @param originLabel Saved origin label.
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
    originLabel: String,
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
        val permissionTop = maxHeight * FallbackPermissionTopFraction

        val panelTop = if (permission || pickingOrigin) permissionTop
        else maxHeight - with(density) { failurePanelHeightPx.toDp() }
        TransitMap(
            data = TransitMapData(
                browsing = true,
                sharedTripFlow = true,
                interactive = enabled,
                pin = originPoint,
                bottomInset = maxHeight - panelTop,
                cameraInsetsReady = permission || pickingOrigin || failurePanelHeightPx > 0,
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

        if (!permission && !pickingOrigin) {
            TripLabelValueField(
                label = stringResource(Res.string.label_starting_point),
                value = originLabel,
                showLocationIcon = true,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = FallbackPanelMaximumWidth)
                    .padding(16.dp)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onChooseMap),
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
            FallbackOriginRecoverySheet(
                panelWidth = panelWidth,
                permissionTop = permissionTop,
                maxHeight = maxHeight,
                pickingOrigin = pickingOrigin,
                selected = selected,
                detail = detail,
                enabled = enabled,
                onChooseMap = onChooseMap,
                onConfirmOrigin = onConfirmOrigin,
                onUnavailableAction = onUnavailableAction,
                onCancelPicking = onCancelPicking,
                modifier = Modifier.align(Alignment.TopCenter),
            )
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

/** White origin-recovery and map-picking sheet shown when location access is off or picking manually. */
@Composable
private fun FallbackOriginRecoverySheet(
    panelWidth: Dp,
    permissionTop: Dp,
    maxHeight: Dp,
    pickingOrigin: Boolean,
    selected: TripPoint?,
    detail: String,
    enabled: Boolean,
    onChooseMap: () -> Unit,
    onConfirmOrigin: (TripPoint) -> Unit,
    onUnavailableAction: () -> Unit,
    onCancelPicking: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .offset(y = permissionTop)
            .width(panelWidth)
            .heightIn(max = (maxHeight - permissionTop).coerceAtLeast(1.dp))
            .background(TransitWhite)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FallbackPanelHorizontalPadding, vertical = FallbackPanelSpacing),
        verticalArrangement = Arrangement.spacedBy(FallbackPanelSpacing),
    ) {
        TripLabelValueField(
            label = stringResource(Res.string.label_starting_point),
            value = if (pickingOrigin) {
                selected?.label ?: stringResource(Res.string.fallback_choose_point)
            } else {
                stringResource(Res.string.fallback_search_place)
            },
            showLocationIcon = true,
            modifier = Modifier.clickable(enabled = enabled && !pickingOrigin, onClick = onUnavailableAction),
        )

        if (pickingOrigin) {
            TripActionButton(
                label = stringResource(Res.string.fallback_use_start),
                enabled = enabled && selected != null,
                onClick = { selected?.let(onConfirmOrigin) },
            )
            TripActionButton(stringResource(Res.string.action_cancel), onCancelPicking, secondary = true, enabled = enabled)
            Text(
                stringResource(Res.string.fallback_sample_map_hint),
                color = TransitComplementary,
                fontSize = 12.sp,
            )
        } else {
            TripActionButton(stringResource(Res.string.fallback_choose_point), onChooseMap, enabled = enabled)
            TripActionButton(stringResource(Res.string.fallback_try_location_again), onUnavailableAction, secondary = true, enabled = enabled)
            Text(stringResource(Res.string.fallback_choices_kept), color = TransitComplementary, fontSize = 12.sp)
        }

        if (detail.isNotBlank()) {
            Text(detail, color = TransitComplementary, fontSize = 12.sp)
        }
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
        }
    }
}
