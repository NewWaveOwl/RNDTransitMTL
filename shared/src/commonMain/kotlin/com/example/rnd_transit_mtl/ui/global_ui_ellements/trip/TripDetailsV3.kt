/*
 * Main author(s): Artiom (85%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (live group trips #122), ~6% of the lines
 */

package com.example.rnd_transit_mtl.ui.global_ui_ellements.trip

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.data.assets.toSampleMapPoint
import com.example.rnd_transit_mtl.model.group.GroupSectionState
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.model.trip.explorationWaypoints
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.MockTripMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.toSampleMapLegs
import com.example.rnd_transit_mtl.ui.global_ui_ellements.transitions.TripPanelDetails
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitSelected
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.ic_arrow_drop_down
import rnd_transit_mtl.shared.generated.resources.ic_arrow_drop_up
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat

// Layout settings — dp limits for the saved-trip details map badge and bottom sheet.
private val V3DetailsMaximumPanelHeight = 330.dp
private val V3DetailsMapTopInset = 56.dp
private val V3DetailsBadgeCornerRadius = 16.dp
private val V3DetailsBadgeInnerPadding = 8.dp
private val V3DetailsPanelSpacing = 12.dp

/**
 * Saved-trip presentation. Repeat creates a fresh proposal; Edit copy restores preferences without overwriting history.
 * A kept cancelled trip shows as Cancelled without a review section.
 *
 * @param trip Saved trip record to visualize and summarize.
 * @param completedLabel Formatted time the trip ended, by completion or cancellation.
 * @param onRepeat Called when the user requests a fresh trip using these settings.
 * @param onEditCopy Called when the user restores these settings into the planner.
 * @param modifier Configuration applied to the root layout.
 * @param enabled Whether map and action controls accept interaction.
 * @param errorMessage Optional error message shown above the action buttons.
 * @param onReview Opens the saved trip's review editor when available.
 * @param onTripSettings Opens metadata settings for this saved trip.
 * @param onDeleteReview Requests deletion of this trip's review.
 * @param groupSection Who travelled on a group trip; [GroupSectionState.Solo] shows no section.
 * @param onRetryGroup Reads the group details again after a failure, or null.
 */
@Composable
fun TripDetailsV3(
    trip: Trip,
    completedLabel: String,
    onRepeat: () -> Unit,
    onEditCopy: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    errorMessage: String? = null,
    onReview: (() -> Unit)? = null,
    onTripSettings: (() -> Unit)? = null,
    onDeleteReview: (() -> Unit)? = null,
    groupSection: GroupSectionState = GroupSectionState.Solo,
    onRetryGroup: (() -> Unit)? = null,
) {
    val liveMap = LocalTransitMap.current != null
    Column(modifier.fillMaxSize().background(TransitWhite)) {
        TripDetailsMapSection(
            trip = trip,
            liveMap = liveMap,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
        TripDetailsSummaryPanel(
            trip = trip,
            completedLabel = completedLabel,
            enabled = enabled,
            errorMessage = errorMessage,
            onReview = onReview,
            onTripSettings = onTripSettings,
            onDeleteReview = onDeleteReview,
            onRepeat = onRepeat,
            onEditCopy = onEditCopy,
            groupSection = groupSection,
            onRetryGroup = onRetryGroup,
        )
    }
}

/**
 * Renders the saved trip route map, badge overlay, and sample-map attribution when offline.
 *
 * @param trip Saved trip whose origin, destination, waypoints, and legs are drawn.
 * @param liveMap Whether a platform live map provider is active.
 * @param enabled Whether map gestures are enabled.
 * @param modifier Configuration applied to the map container.
 */
@Composable
private fun TripDetailsMapSection(
    trip: Trip,
    liveMap: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        TransitMap(
            data = TransitMapData(
                trip = trip,
                progress = 1f,
                interactive = enabled,
                topInset = V3DetailsMapTopInset,
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            MockTripMap(
                start = trip.origin.toSampleMapPoint(),
                destination = trip.destination.toSampleMapPoint(),
                waypoints = trip.explorationWaypoints.map { it.toSampleMapPoint() },
                legs = trip.toSampleMapLegs(),
                progress = 1f,
                interactive = enabled,
                matchPlannerBackground = true,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(V3SectionPadding),
            color = TransitWhite,
            shape = RoundedCornerShape(V3DetailsBadgeCornerRadius),
        ) {
            Text(
                stringResource(Res.string.details_saved_trip_reference, trip.title),
                color = TransitMain,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(V3DetailsBadgeInnerPadding),
            )
        }

        if (!liveMap) {
            Text(
                stringResource(Res.string.map_attribution_sample),
                color = TransitComplementary,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .background(TransitWhite)
                    .padding(4.dp),
            )
        }
    }
}

/**
 * Displays the saved trip's metadata, review summary, and action buttons below the map.
 *
 * @param trip Saved trip record being inspected.
 * @param completedLabel Formatted completion or cancellation timestamp label.
 * @param enabled Whether buttons and review links accept interaction.
 * @param errorMessage Optional error message rendered above the actions.
 * @param onReview Optional callback to open or edit the trip's review.
 * @param onRepeat Called to repeat this trip as a fresh proposal.
 * @param onEditCopy Called to copy these settings into the planner.
 * @param groupSection Who travelled on a group trip.
 * @param onRetryGroup Reads the group details again after a failure, or null.
 */
@Composable
private fun TripDetailsSummaryPanel(
    trip: Trip,
    completedLabel: String,
    enabled: Boolean,
    errorMessage: String?,
    onReview: (() -> Unit)?,
    onRepeat: () -> Unit,
    onEditCopy: () -> Unit,
    onTripSettings: (() -> Unit)?,
    onDeleteReview: (() -> Unit)?,
    groupSection: GroupSectionState,
    onRetryGroup: (() -> Unit)?,
) {
    var expanded by rememberSaveable(trip.id.value) { mutableStateOf(true) }
    val textExpanded = stringResource(if (expanded) Res.string.nav_expanded else Res.string.nav_collapsed)
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(max = V3DetailsMaximumPanelHeight)
            .background(TransitComplementary)
            .padding(V3SectionPadding),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .semantics { stateDescription = textExpanded }
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClickLabel = stringResource(if (expanded) Res.string.details_collapse_info else Res.string.details_expand_info),
                    onClick = { expanded = !expanded },
                ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    trip.title,
                    color = TransitWhite,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(Res.string.details_minutes_distance, trip.plannedMinutes, v3DistanceText(trip, LocalDistanceFormat.current)),
                    color = TransitWhite,
                    fontSize = 18.sp,
                )
            }
            Icon(
                painterResource(if (expanded) Res.drawable.ic_arrow_drop_up else Res.drawable.ic_arrow_drop_down),
                contentDescription = null,
                tint = TransitWhite,
            )
        }

        TripPanelDetails(expanded, Modifier.weight(1f, fill = false)) {
            Column(
                Modifier.padding(top = V3DetailsPanelSpacing).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(V3DetailsPanelSpacing),
            ) {
                val cancelled = trip.status == TripStatus.Cancelled
                Text(
                    stringResource(if (cancelled) Res.string.details_status_cancelled else Res.string.details_status_completed, completedLabel),
                    color = TransitSelected,
                    fontWeight = FontWeight.Bold,
                )
                Text(v3TransportText(trip), color = TransitWhite, fontSize = 18.sp)
                GroupTripSection(
                    state = groupSection,
                    title = stringResource(Res.string.details_travelled_with),
                    contentColor = TransitWhite,
                    onRetry = onRetryGroup,
                )
                if (onTripSettings != null) V3Button(stringResource(Res.string.details_trip_settings), onTripSettings, enabled, true)
                val review = trip.review
                if (!cancelled) TripReviewSummary(review = review, linksEnabled = enabled)

                V3Error(errorMessage)
                if (onReview != null) {
                    V3Button(stringResource(if (review == null) Res.string.web_review_trip else Res.string.history_edit_review), onReview, enabled)
                }
                if (onDeleteReview != null) V3Button(stringResource(Res.string.details_delete_review), onDeleteReview, enabled, true)
                V3Button(stringResource(Res.string.details_repeat), onRepeat, enabled)
                V3Button(stringResource(Res.string.details_edit_copy), onEditCopy, enabled, true)
                Text(stringResource(Res.string.details_repeat_note), color = TransitWhite, fontSize = 12.sp)
            }
        }
    }
}
