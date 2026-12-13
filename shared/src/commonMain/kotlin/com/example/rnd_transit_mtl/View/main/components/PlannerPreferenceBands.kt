package com.example.rnd_transit_mtl.View.main.components
import com.example.rnd_transit_mtl.model.ids.ZoneId
import com.example.rnd_transit_mtl.model.ids.TransportId

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.center
import kotlin.math.hypot
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ViewModels.main.isPlannerTransportAvailable
import com.example.rnd_transit_mtl.ViewModels.main.DEFAULT_ROUTE_SHAPE
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerViewModel
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.ui.theme.*
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.language.attractionLabel
import com.example.rnd_transit_mtl.ui.language.displayLabel
import com.example.rnd_transit_mtl.ui.language.walkingPaceLabel

// Layout settings — padding/spacing determine responsive cell widths; fractions (0..1) size buttons within cells.
private val PreferenceBandHorizontalPadding = 24.dp
private val PreferenceBandVerticalPadding = 16.dp
private val PreferenceChoiceSpacing = 8.dp
private val TransportGridColumnCount = 3
private val PreferenceGridColumnCount = 3
private val TransportButtonWidthFraction = 1f
private val ZoneButtonWidthFraction = 1f
private val WalkingButtonWidthFraction = 1f
private val AttractionButtonWidthFraction = 1f
private val PreferenceChoiceHeight = 44.dp
private val PreferenceChoiceCornerRadius = 14.dp
private val PreferenceChoiceHorizontalPadding = 8.dp
private val PreferenceChoiceVerticalPadding = 10.dp
private val ZoneDropdownMinimumHeight = 203.dp

// Animation settings — shared by Walk and transit dropdowns. Larger duration means slower motion.
private const val PREFERENCE_DROPDOWN_ANIMATION_DURATION_MILLIS = 500
private const val TRANSPORT_SELECTION_FILL_ANIMATION_DURATION_MILLIS = 400
private val PreferenceDropdownEasing = FastOutSlowInEasing

/**
 * Adds the main planner preference bands in scroll order.
 *
 * @param scale Responsive size multiplier relative to the 412 px Figma width.
 * @param transportTypes Loaded transport catalogue.
 * @param selectedTransportIds Enabled transport IDs.
 * @param selectedZonesByTransport Independently selected zone IDs for each transit mode.
 * @param onToggleTransport Requests a transport toggle.
 * @param onToggleZone Requests a zone toggle for the supplied transport ID and zone ID.
 * @param walkingPreference Selected walking style.
 * @param bikeSpeedKmh Selected cycling speed in km/h.
 * @param onBikeSpeedChange Requests a cycling-speed change.
 * @param selectedAttractionIds Enabled attraction labels.
 * @param onWalkingPreferenceChange Requests a walking-style change.
 * @param onToggleAttraction Requests an attraction toggle.
 * @param enabled Whether choices can change.
 * @param onOpenDetailedSettings Opens the existing Settings destination.
 * @param expandedTransportId Mode whose zone dropdown is open, independently of selection.
 * @param onExpandedTransportChange Opens, closes, or switches the transit dropdown.
 * @param routeShape Preference from straight to winding.
 * @param onRouteShapeChange Updates the route shape when live generation is available.
 */
internal fun LazyListScope.PlannerPreferenceBands(
    scale: Float,
    transportTypes: List<TransportType>,
    selectedTransportIds: List<TransportId>,
    selectedZonesByTransport: Map<TransportId, List<ZoneId>>,
    onToggleTransport: (TransportId) -> Unit,
    onToggleZone: (TransportId, ZoneId) -> Unit,
    walkingPreference: String,
    selectedAttractionIds: List<String>,
    onWalkingPreferenceChange: (String) -> Unit,
    onToggleAttraction: (String) -> Unit,
    enabled: Boolean,
    onOpenDetailedSettings: () -> Unit,
    expandedTransportId: TransportId?,
    onExpandedTransportChange: (TransportId) -> Unit,
    bikeSpeedKmh: Int,
    onBikeSpeedChange: (Int) -> Unit,
    routeShape: Int = DEFAULT_ROUTE_SHAPE,
    onRouteShapeChange: ((Int) -> Unit)? = null,
) {
    item(key = "transport") {
        // Animate the dropdown itself so following bands move with its visible height.
        Column(Modifier.fillMaxWidth().background(TransitMain)) {
            PreferenceBand(TransitMain, scale) {
                Text(stringResource(Res.string.planner_types_of_transport), color = TransitWhite, fontSize = 20.sp * scale,
                    lineHeight = 28.sp * scale, fontWeight = FontWeight.Bold)
                val order = listOf("walk", "bike", "bus", "metro", "train", "rem")
                val ordered = transportTypes.sortedBy { order.indexOf(it.id.value).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE }
                ordered.chunked(TransportGridColumnCount).forEach { row ->
                    PreferenceChoiceRow(scale) {
                        row.forEach { transport ->
                            val available = isPlannerTransportAvailable(transport.id)
                            val selected = available && transport.id in selectedTransportIds
                            val title = transport.displayLabel()
                            val selectedZoneIds = selectedZonesByTransport[transport.id].orEmpty()
                            val zones = if (selected && transport.usesRoutes && selectedZoneIds.isNotEmpty())
                                " " + selectedZoneIds.sortedBy { it.value }.joinToString(", ") else ""
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                PlannerChoice(title + zones, selected, enabled && available, {
                                    if (!available) return@PlannerChoice
                                    if (transport.usesRoutes) onExpandedTransportChange(transport.id)
                                    else onToggleTransport(transport.id)
                                }, scale, Modifier.fillMaxWidth(TransportButtonWidthFraction),
                                    dropdownExpanded = if (available && transport.usesRoutes) expandedTransportId == transport.id else null,
                                    unavailable = !available,
                                    fullZoneLabel = if (available && transport.usesRoutes) {
                                        "$title ${MainPlannerViewModel.zoneIds.joinToString(", ")}"
                                    } else null)
                            }
                        }
                        repeat(TransportGridColumnCount - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            TransitZoneDropdown(
                transportTypes = transportTypes,
                requestedTransportId = expandedTransportId,
                selectedZonesByTransport = selectedZonesByTransport,
                onToggleZone = onToggleZone,
                scale = scale,
                enabled = enabled
            )
        }
    }
    // Keep the lazy item mounted until the closing animation has finished.
    item(key = "bike") {
        AnimatedVisibility(visible = TransportId("bike") in selectedTransportIds,
            enter = preferenceDropdownEnter(), exit = preferenceDropdownExit()) {
            BikeSpeedPanel(bikeSpeedKmh, onBikeSpeedChange, scale, enabled && TransportId("bike") in selectedTransportIds)
        }
    }
    item(key = "walking") {
        AnimatedVisibility(
            visible = TransportId("walk") in selectedTransportIds,
            enter = preferenceDropdownEnter(),
            exit = preferenceDropdownExit()
        ) {
            PreferenceBand(TransitComplementary, scale) {
                BandTitle(stringResource(Res.string.planner_choose_pace), TransitWhite, scale)
                PreferenceChoiceRow(scale) {
                    MainPlannerViewModel.walkingPreferences.forEach { preference ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            PlannerChoice(walkingPaceLabel(preference), preference == walkingPreference, enabled && TransportId("walk") in selectedTransportIds,
                                { onWalkingPreferenceChange(preference) }, scale, Modifier.fillMaxWidth(WalkingButtonWidthFraction), Role.RadioButton)
                        }
                    }
                }
            }
        }
    }
    item(key = "attractions") {
        PreferenceBand(TransitMain, scale) {
            Text(stringResource(Res.string.planner_kind_of_random), color = TransitWhite, fontSize = 22.sp * scale,
                lineHeight = 31.sp * scale, fontWeight = FontWeight.Bold)
            ChoiceGrid(MainPlannerViewModel.attractionIds, selectedAttractionIds, enabled, onToggleAttraction, scale) { attractionLabel(it) }
            Text(stringResource(Res.string.planner_interests_note),
                color = TransitWhite, style = MaterialTheme.typography.bodySmall)
        }
    }
    if (onRouteShapeChange != null) {
        item(key = "route-shape") {
            RouteShapePanel(routeShape, onRouteShapeChange, enabled, scale)
        }
    }
    item(key = "settings") {
        PreferenceBand(TransitComplementary, scale) {
            TextButton(onClick = onOpenDetailedSettings, enabled = enabled,
                modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.planner_more_in_settings), color = TransitWhite)
            }
        }
    }
}

/** Trip-type choice uses the existing chips; transport dropdown layout remains independent. */
internal fun LazyListScope.PlannerTripTypeBand(scale: Float, roundTrip: Boolean,
    onRoundTripChange: (Boolean) -> Unit, enabled: Boolean) {
    item(key = "trip-type") {
        PreferenceBand(TransitComplementary, scale) {
            BandTitle(stringResource(Res.string.planner_trip_type), TransitWhite, scale)
            PreferenceChoiceRow(scale, Modifier.selectableGroup()) {
                listOf(false to stringResource(Res.string.planner_one_way), true to stringResource(Res.string.planner_round_trip)).forEach { (value, label) ->
                    PlannerChoice(label, roundTrip == value, enabled, { onRoundTripChange(value) },
                        scale, Modifier.weight(1f), Role.RadioButton)
                }
            }
            Text(stringResource(if (roundTrip) Res.string.planner_round_trip_body else Res.string.planner_one_way_body),
                color = TransitWhite, fontSize = 13.sp * scale, lineHeight = 18.sp * scale)
        }
    }
}

/** Shared opening motion for walking preferences and transit-zone dropdowns. */
private fun preferenceDropdownEnter() = expandVertically(
    animationSpec = tween(PREFERENCE_DROPDOWN_ANIMATION_DURATION_MILLIS, easing = PreferenceDropdownEasing),
    expandFrom = Alignment.Top
)

/** Shared closing motion; content remains mounted and clipped while its height shrinks. */
private fun preferenceDropdownExit() = shrinkVertically(
    animationSpec = tween(PREFERENCE_DROPDOWN_ANIMATION_DURATION_MILLIS, easing = PreferenceDropdownEasing),
    shrinkTowards = Alignment.Top
)

/**
 * Retains the current menu during collapse, then opens the most recently requested mode.
 *
 * A new request cancels the pending switch, so rapid clicks never open a stale menu.
 * The transition owns layout height and clipping; no second parent size animation competes with it.
 *
 * @param transportTypes Catalogue used to resolve the dropdown title.
 * @param requestedTransportId Requested open mode, or null to close all menus.
 * @param selectedZonesByTransport Independent zone selections, unchanged by expansion.
 * @param onToggleZone Requests a selection change for a transport and zone ID.
 * @param scale Responsive size multiplier.
 * @param enabled Whether zone choices can change.
 */
@Composable
private fun TransitZoneDropdown(
    transportTypes: List<TransportType>,
    requestedTransportId: TransportId?,
    selectedZonesByTransport: Map<TransportId, List<ZoneId>>,
    onToggleZone: (TransportId, ZoneId) -> Unit,
    scale: Float,
    enabled: Boolean
) {
    val requestedMode = transportTypes.firstOrNull { it.usesRoutes && it.id == requestedTransportId && isPlannerTransportAvailable(it.id) }
    // A restored open menu starts at its full height. Replaying its entrance when
    // returning to GO would push the Bike/Walk bands down during tab navigation.
    var displayedTransportId by remember { mutableStateOf(requestedMode?.id) }
    val visibility = remember { MutableTransitionState(requestedMode != null) }

    LaunchedEffect(requestedMode?.id) {
        if (displayedTransportId != requestedMode?.id) {
            visibility.targetState = false
            snapshotFlow { visibility.isIdle && !visibility.currentState }.first { it }
            displayedTransportId = requestedMode?.id
        }
        visibility.targetState = requestedMode != null
    }

    AnimatedVisibility(
        visibleState = visibility,
        enter = preferenceDropdownEnter(),
        exit = preferenceDropdownExit()
    ) {
        transportTypes.firstOrNull { it.usesRoutes && it.id == displayedTransportId }?.let { transport ->
            PreferenceBand(TransitHighlight, scale, Modifier.heightIn(min = ZoneDropdownMinimumHeight * scale)) {
                BandTitle(stringResource(Res.string.planner_zones_title, transport.displayLabel()), TransitComplementary, scale)
                Text(stringResource(Res.string.planner_zones_body, transport.displayLabel()), color = TransitComplementary,
                    fontSize = 13.sp * scale, lineHeight = 18.sp * scale)
                ChoiceGrid(MainPlannerViewModel.zoneIds, selectedZonesByTransport[transport.id].orEmpty(),
                    enabled && requestedMode?.id == transport.id && visibility.targetState,
                    { onToggleZone(transport.id, it) }, scale, buttonWidthFraction = ZoneButtonWidthFraction) { stringResource(Res.string.planner_zone, "$it") }
            }
        }
    }
}

/** A full-width Figma band with 24 px side padding and 16 px vertical padding.
 * @param color Band background colour.
 * @param scale Responsive size multiplier.
 * @param modifier Optional band constraints.
 * @param content Preference controls in an 8 px spaced column.
 */
@Composable
private fun PreferenceBand(color: Color, scale: Float, modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit) {
    val desktop = LocalBrowserLayout.current
    val horizontal = if (desktop) PreferenceBandHorizontalPadding else PhonePageInset
    val vertical = if (desktop) PreferenceBandVerticalPadding else PhoneSectionSpacing
    Column(modifier.fillMaxWidth().background(color)
        .padding(horizontal = horizontal * scale, vertical = vertical * scale),
        verticalArrangement = Arrangement.spacedBy((if (desktop) PreferenceChoiceSpacing else PhoneTightSpacing) * scale),
        content = content)
}

/** Figma band heading.
 * @param title Visible heading.
 * @param color Foreground colour for the band.
 * @param scale Responsive size multiplier.
 */
@Composable
private fun BandTitle(title: String, color: Color, scale: Float) {
    Text(title, color = color, fontSize = 24.sp * scale, lineHeight = 34.sp * scale,
        fontWeight = FontWeight.Bold)
}

/** Three-column choices; missing cells keep equal widths.
 * @param ids Supported selection identifiers.
 * @param selected Currently selected identifiers.
 * @param enabled Whether choices can change.
 * @param onToggle Requests a selection change.
 * @param scale Responsive size multiplier.
 * @param buttonWidthFraction Fraction of each responsive cell occupied by the button, from 0 to 1.
 * @param label Converts an identifier to its visible label.
 */
@Composable
private fun <T> ChoiceGrid(ids: List<T>, selected: List<T>, enabled: Boolean,
    onToggle: (T) -> Unit, scale: Float,
    buttonWidthFraction: Float = AttractionButtonWidthFraction, label: @Composable (T) -> String = { it.toString() }) {
    ids.chunked(PreferenceGridColumnCount).forEach { row ->
        PreferenceChoiceRow(scale) {
            row.forEach { id ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    PlannerChoice(label(id), id in selected, enabled, { onToggle(id) }, scale,
                        Modifier.fillMaxWidth(buttonWidthFraction))
                }
            }
            repeat(PreferenceGridColumnCount - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun PreferenceChoiceRow(
    scale: Float,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val height = if (LocalBrowserLayout.current) Modifier else Modifier.height(IntrinsicSize.Min)
    Row(
        modifier.fillMaxWidth().then(height),
        horizontalArrangement = Arrangement.spacedBy(PreferenceChoiceSpacing * scale),
        content = content,
    )
}

/** Accessible preference choice. Its row supplies the responsive width and shared height.
 * @param label Visible label, including selected zones for enabled transit modes.
 * @param selected Whether the choice is selected.
 * @param enabled Whether interaction is allowed.
 * @param onClick Requests a selection change.
 * @param scale Responsive size multiplier.
 * @param modifier Layout supplied by the row.
 * @param role Checkbox for multi-select choices, radio button for walking style.
 * @param dropdownExpanded Null for ordinary choices; otherwise controls the transit expansion indicator.
 * @param unavailable Figma State=Disabled (85:94): white/blue chip at 45% opacity.
 * @param fullZoneLabel Reserves the phone row height before changing the zone selection.
 */
@Composable
private fun PlannerChoice(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit,
    scale: Float, modifier: Modifier = Modifier, role: Role = Role.Checkbox,
    dropdownExpanded: Boolean? = null, unavailable: Boolean = false, fullZoneLabel: String? = null) {
    val expanded = dropdownExpanded == true
    val notAvailable = stringResource(Res.string.nav_not_available_yet)
    val zoneToggleLabel = stringResource(if (dropdownExpanded == true) Res.string.planner_close_zones else Res.string.planner_open_zones)
    val zoneState = stringResource(if (selected) Res.string.planner_included else Res.string.planner_not_included) +
        stringResource(if (dropdownExpanded == true) Res.string.planner_zones_expanded else Res.string.planner_zones_collapsed)
    val animateTransportFill = dropdownExpanded != null
    val desktop = LocalBrowserLayout.current
    val height = if (desktop) {
        Modifier.height(PreferenceChoiceHeight * scale)
    } else {
        Modifier.fillMaxHeight().heightIn(min = PhoneTouchTarget)
    }
    val selectionFill by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(if (animateTransportFill) TRANSPORT_SELECTION_FILL_ANIMATION_DURATION_MILLIS else 0,
            easing = FastOutSlowInEasing),
        label = "Transport selection radial fill"
    )
    Surface(
        modifier = modifier.then(height)
            .graphicsLayer { alpha = if (unavailable) 0.45f else 1f }
            .then(if (unavailable) Modifier.semantics { stateDescription = notAvailable } else Modifier)
            .then(if (dropdownExpanded == null) {
                if (role == Role.RadioButton) Modifier.selectable(selected, enabled = enabled, role = role, onClick = onClick)
                else Modifier.toggleable(selected, enabled = enabled, role = role, onValueChange = { onClick() })
            } else {
                Modifier.clickable(enabled = enabled, role = Role.Button,
                    onClickLabel = zoneToggleLabel,
                    onClick = onClick)
                    .semantics {
                        stateDescription = zoneState
                    }
            }),
        color = if (animateTransportFill) TransitWhite else if (selected) TransitSelected else TransitWhite,
        contentColor = if (selected || expanded) TransitComplementary else TransitMain,
        shape = RoundedCornerShape(PreferenceChoiceCornerRadius * scale)
    ) {
        Box(Modifier.fillMaxSize()
            .then(if (animateTransportFill) Modifier.drawBehind {
                // Shrink the white centre so lime advances inward from the borders.
                drawRect(TransitSelected)
                if (selectionFill < 1f) {
                    drawCircle(TransitWhite,
                        radius = hypot(size.width, size.height) / 2f * (1f - selectionFill),
                        center = size.center)
                }
            } else Modifier)
            .then(if (expanded && !selected) Modifier.drawWithCache {
                val highlight = Brush.radialGradient(
                    *TransitOpenChoiceGradientStops,
                    center = size.center,
                    radius = size.height / 2f
                )
                // Figma uses a centred ellipse spanning the entire chip, rather than a small spot.
                onDrawBehind {
                    withTransform({ scale(size.width / size.height, 1f, size.center) }) {
                        drawRect(highlight)
                    }
                }
            } else Modifier)
            .padding(
                horizontal = (if (desktop) PreferenceChoiceHorizontalPadding else PhoneTightSpacing) * scale,
                vertical = (if (desktop) PreferenceChoiceVerticalPadding else PhoneTightSpacing) * scale,
            ),
            contentAlignment = Alignment.Center) {
            if (!desktop && fullZoneLabel != null && fullZoneLabel != label) {
                Text(
                    fullZoneLabel, Modifier.clearAndSetSemantics {},
                    color = Color.Transparent, fontSize = 14.sp * scale, lineHeight = 20.sp * scale,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                )
            }
            Text(label, fontSize = 14.sp * scale, lineHeight = 20.sp * scale,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                maxLines = if (desktop) 1 else Int.MAX_VALUE, softWrap = !desktop, overflow = TextOverflow.Ellipsis)
        }
    }
}
