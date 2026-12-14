/*
 * Main author(s): Artiom (86%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.history.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.View.history.formatTripTimestampUtc
import com.example.rnd_transit_mtl.View.history.tripRouteSummary
import com.example.rnd_transit_mtl.View.history.tripTransportSummary
import com.example.rnd_transit_mtl.model.group.GroupSectionState
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.formatDemoDistanceKm
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.formatGeoPoint
import com.example.rnd_transit_mtl.ui.global_ui_ellements.ratings.RatingStarsDisplay
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.GroupTripBadge
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.TripReviewSummary
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitHighlight
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitSelected
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.ic_arrow_drop_down
import rnd_transit_mtl.shared.generated.resources.ic_arrow_drop_up
import rnd_transit_mtl.shared.generated.resources.ic_google_demo_delete
import rnd_transit_mtl.shared.generated.resources.ic_google_demo_edit
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat
import com.example.rnd_transit_mtl.ui.units.DistanceFormat
import rnd_transit_mtl.shared.generated.resources.trip_cover_default
import com.example.rnd_transit_mtl.ui.theme.PhonePageInset
import com.example.rnd_transit_mtl.ui.theme.PhoneSectionSpacing
import com.example.rnd_transit_mtl.ui.theme.PhoneTouchTarget

// Layout settings — dp sizes, cover photo share and horizontal swipe threshold used by the history card.
private val HistoryCardButtonMinHeight = PhoneTouchTarget
private val HistoryCardExpandIconSize = 20.dp
private val HistoryCardSwipeThreshold = 64.dp

private data class HistoryCardLayout(
    val contentPadding: Dp,
    val sectionSpacing: Dp,
    val coverMinHeight: Dp,
    val coverWeight: Float,
)

private val CompactHistoryCardLayout = HistoryCardLayout(PhonePageInset, PhoneSectionSpacing, 108.dp, 0.34f)
private val WideHistoryCardLayout = HistoryCardLayout(16.dp, 12.dp, 140.dp, 0.42f)

/**
 * Stateless history card for a completed or kept cancelled trip.
 *
 * Collapsed, it shows the cover photo beside the status, title, route and a summary line; More expands every detail,
 * including the full review. The parent owns expansion and action-tray
 * visibility by trip ID. A drag only requests a presentation change; it never removes a trip.
 *
 * @param trip Completed or cancelled trip record to display.
 * @param expanded Whether full route and review details are currently expanded.
 * @param actionsVisible Whether the Review / Remove action tray below the card is visible.
 * @param onToggleExpanded Toggles the expanded details section.
 * @param onShowActions Reveals the action tray.
 * @param onHideActions Hides the action tray.
 * @param onOpenDetails Opens saved trip details, or null if navigation is unavailable.
 * @param onReview Opens the review editor, or null if unavailable.
 * @param onRemove Requests removal confirmation for this trip.
 * @param modifier Parent layout constraints.
 * @param actionsEnabled Whether gestures and action buttons accept input.
 * @param groupSection Group badge for a group trip ("Party of N"); solo trips show none.
 * @param compact Whether the History list has phone-width space available.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TripHistoryCard(
    trip: Trip,
    expanded: Boolean,
    actionsVisible: Boolean,
    onToggleExpanded: () -> Unit,
    onShowActions: () -> Unit,
    onHideActions: () -> Unit,
    onOpenDetails: (() -> Unit)?,
    onReview: (() -> Unit)?,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    actionsEnabled: Boolean = true,
    groupSection: GroupSectionState = GroupSectionState.Solo,
    compact: Boolean = true,
) {
    val layout = if (compact) CompactHistoryCardLayout else WideHistoryCardLayout
    val density = LocalDensity.current
    val swipeThreshold = with(density) { HistoryCardSwipeThreshold.toPx() }
    val latestShowActions by rememberUpdatedState(onShowActions)
    val latestHideActions by rememberUpdatedState(onHideActions)
    val review = trip.review
    val cancelled = trip.status == TripStatus.Cancelled

    Column(modifier.fillMaxWidth().animateContentSize()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .pointerInput(trip.id, swipeThreshold, actionsEnabled) {
                    if (!actionsEnabled) return@pointerInput
                    var horizontalDrag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { horizontalDrag = 0f },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            horizontalDrag += amount
                        },
                        onDragEnd = {
                            when {
                                horizontalDrag <= -swipeThreshold -> latestShowActions()
                                horizontalDrag >= swipeThreshold -> latestHideActions()
                            }
                            horizontalDrag = 0f
                        },
                        onDragCancel = { horizontalDrag = 0f },
                    )
                }
                .combinedClickable(
                    enabled = actionsEnabled,
                    onClickLabel = stringResource(if (actionsVisible) Res.string.history_hide_trip_actions else Res.string.history_show_trip_actions),
                    onDoubleClick = onOpenDetails,
                    onLongClickLabel = stringResource(Res.string.history_show_edit_remove),
                    onLongClick = { latestShowActions() },
                    onClick = { if (actionsVisible) latestHideActions() else latestShowActions() },
                ),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = TransitWhite, contentColor = TransitMain),
            border = BorderStroke(width = 1.dp, color = TransitMain.copy(alpha = 0.28f)),
        ) {
            HistoryCardCoverRow(
                trip = trip,
                cancelled = cancelled,
                hasReview = review != null,
                groupSection = groupSection,
                layout = layout,
            )
            Column(
                modifier = Modifier.padding(
                    start = layout.contentPadding,
                    end = layout.contentPadding,
                    bottom = layout.contentPadding / 2,
                ),
                verticalArrangement = Arrangement.spacedBy(layout.sectionSpacing),
            ) {
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    HistoryCardExpandedDetails(
                        trip = trip,
                        cancelled = cancelled,
                        actionsEnabled = actionsEnabled,
                        sectionSpacing = layout.sectionSpacing,
                        modifier = Modifier.padding(top = layout.sectionSpacing),
                    )
                }
                HorizontalDivider(color = TransitMain.copy(alpha = 0.22f))
                HistoryCardFooterRow(
                    expanded = expanded,
                    actionsEnabled = actionsEnabled,
                    onToggleExpanded = onToggleExpanded,
                    onOpenDetails = onOpenDetails,
                )
            }
        }

        AnimatedVisibility(
            visible = actionsVisible,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            HistoryCardActionTray(
                cancelled = cancelled,
                hasReview = review != null,
                actionsEnabled = actionsEnabled,
                onReview = onReview,
                onRemove = onRemove,
            )
        }
    }
}

/**
 * Top of [TripHistoryCard]: the trip's cover photo on the left, fading into the card color,
 * and the status, title, route and summary on the right.
 *
 * Every trip uses the same placeholder photo until users can take their own during a trip.
 */
@Composable
private fun HistoryCardCoverRow(
    trip: Trip,
    cancelled: Boolean,
    hasReview: Boolean,
    groupSection: GroupSectionState,
    layout: HistoryCardLayout,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = layout.coverMinHeight)
            .height(IntrinsicSize.Min),
    ) {
        Box(
            modifier = Modifier
                .weight(layout.coverWeight)
                .fillMaxHeight()
                .clipToBounds()
                // sizeToIntrinsics = false: the text column alone decides the row height.
                .paint(
                    painter = painterResource(Res.drawable.trip_cover_default),
                    sizeToIntrinsics = false,
                    contentScale = ContentScale.Crop,
                )
                // Transparent over the photo, ending in the exact card color, so there is no visible edge.
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.55f to TransitWhite.copy(alpha = 0.35f),
                        1.0f to TransitWhite,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .weight(1f - layout.coverWeight)
                .padding(
                    start = 4.dp,
                    end = layout.contentPadding,
                    top = layout.contentPadding,
                    bottom = layout.sectionSpacing,
                ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            HistoryCardStatusPill(cancelled = cancelled, hasReview = hasReview)
            Text(
                text = trip.title,
                style = MaterialTheme.typography.titleLarge,
                color = TransitComplementary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            GroupTripBadge(state = groupSection, contentColor = TransitMain)
            Text(
                text = stringResource(Res.string.history_origin_to_destination, trip.origin.label, trip.destination.label),
                style = MaterialTheme.typography.bodyMedium,
                color = TransitComplementary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = historyCardSummaryLine(trip, LocalDistanceFormat.current),
                style = MaterialTheme.typography.labelLarge,
                color = TransitComplementary,
                // Two lines so the date and rating stay visible beside the photo on phones.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Cancelled / Not reviewed / Reviewed pill at the top of [HistoryCardCoverRow]. */
@Composable
private fun HistoryCardStatusPill(cancelled: Boolean, hasReview: Boolean) {
    Text(
        text = when {
            cancelled -> stringResource(Res.string.history_cancelled)
            !hasReview -> stringResource(Res.string.history_not_reviewed)
            else -> stringResource(Res.string.history_reviewed)
        },
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .background(
                color = when {
                    cancelled -> TransitMain.copy(alpha = 0.15f)
                    !hasReview -> TransitHighlight
                    else -> TransitSelected
                },
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

/** Expanded coordinates, transport summary, timestamp, and full review summary inside [TripHistoryCard]. */
@Composable
private fun HistoryCardExpandedDetails(
    trip: Trip,
    cancelled: Boolean,
    actionsEnabled: Boolean,
    sectionSpacing: Dp,
    modifier: Modifier = Modifier,
) {
    val review = trip.review
    Column(modifier, verticalArrangement = Arrangement.spacedBy(sectionSpacing)) {
        Text(
            text = stringResource(Res.string.history_from_to, formatGeoPoint(trip.origin.point), formatGeoPoint(trip.destination.point)),
            style = MaterialTheme.typography.bodySmall,
        )
        Text(text = stringResource(Res.string.history_transport_value, tripTransportSummary(trip)), style = MaterialTheme.typography.bodyMedium)
        Text(text = stringResource(Res.string.history_routes_value, tripRouteSummary(trip)), style = MaterialTheme.typography.bodyMedium)
        if (cancelled) {
            Text(
                text = stringResource(Res.string.history_cancelled_at, formatTripTimestampUtc(trip.cancelledAt ?: trip.createdAt)),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = stringResource(Res.string.history_cancelled_no_review),
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            val completionText = trip.completedAt?.let(::formatTripTimestampUtc) ?: stringResource(Res.string.history_completion_unavailable)
            Text(text = stringResource(Res.string.history_completed_at, completionText), style = MaterialTheme.typography.bodySmall)
            if (review == null) {
                Text(
                    text = stringResource(Res.string.history_no_review),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                RatingStarsDisplay(
                    label = stringResource(Res.string.review_overall),
                    rating = review.overall,
                    prominent = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = TransitMain, shape = RoundedCornerShape(16.dp))
                        .padding(12.dp),
                )
                TripReviewSummary(
                    review = review,
                    includeOverall = false,
                    linksEnabled = actionsEnabled,
                )
            }
        }
    }
}

/** Footer row with the More/Less and Details buttons inside [TripHistoryCard]. */
@Composable
private fun HistoryCardFooterRow(
    expanded: Boolean,
    actionsEnabled: Boolean,
    onToggleExpanded: () -> Unit,
    onOpenDetails: (() -> Unit)?,
) {
    val colors = ButtonDefaults.textButtonColors(
        contentColor = TransitMain,
        disabledContentColor = TransitMain.copy(alpha = 0.45f),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextButton(
            onClick = onToggleExpanded,
            enabled = actionsEnabled,
            colors = colors,
            modifier = Modifier.weight(1f).heightIn(min = HistoryCardButtonMinHeight),
        ) {
            Text(stringResource(if (expanded) Res.string.history_less else Res.string.history_more))
            Icon(
                painter = painterResource(
                    if (expanded) Res.drawable.ic_arrow_drop_up else Res.drawable.ic_arrow_drop_down,
                ),
                contentDescription = null,
                modifier = Modifier.size(HistoryCardExpandIconSize),
            )
        }
        TextButton(
            onClick = { onOpenDetails?.invoke() },
            enabled = actionsEnabled && onOpenDetails != null,
            colors = colors,
            modifier = Modifier.weight(1f).heightIn(min = HistoryCardButtonMinHeight),
        ) {
            Text(stringResource(Res.string.history_details))
        }
    }
}

/** Expandable Review / Edit review and Remove action tray beneath [TripHistoryCard]. */
@Composable
private fun HistoryCardActionTray(
    cancelled: Boolean,
    hasReview: Boolean,
    actionsEnabled: Boolean,
    onReview: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!cancelled) {
            Button(
                onClick = { onReview?.invoke() },
                enabled = actionsEnabled && onReview != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TransitSelected,
                    contentColor = TransitMain,
                    disabledContainerColor = TransitMain.copy(alpha = 0.08f),
                    disabledContentColor = TransitMain.copy(alpha = 0.45f),
                ),
                modifier = Modifier.weight(1f).heightIn(min = HistoryCardButtonMinHeight),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_google_demo_edit),
                    contentDescription = null,
                    modifier = Modifier.size(HistoryCardExpandIconSize),
                )
                Text(
                    text = stringResource(if (!hasReview) Res.string.history_review else Res.string.history_edit_review),
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
        Button(
            onClick = onRemove,
            enabled = actionsEnabled,
            colors = ButtonDefaults.buttonColors(
                containerColor = TransitHighlight,
                contentColor = TransitMain,
                disabledContainerColor = TransitMain.copy(alpha = 0.08f),
                disabledContentColor = TransitMain.copy(alpha = 0.45f),
            ),
            modifier = Modifier.weight(1f).heightIn(min = HistoryCardButtonMinHeight),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_google_demo_delete),
                contentDescription = null,
                modifier = Modifier.size(HistoryCardExpandIconSize),
            )
            Text(text = stringResource(Res.string.action_remove), modifier = Modifier.padding(start = 6.dp))
        }
    }
}

/**
 * The collapsed card's second line: planned time, distance, end date and,
 * for a reviewed trip, its overall rating.
 *
 * @param trip Completed or kept cancelled trip.
 * @param units Unit and symbols to show the distance in.
 * @return Formatted summary string.
 */
internal fun historyCardSummaryLine(trip: Trip, units: DistanceFormat = DistanceFormat.Metric): String {
    val endedAt = trip.completedAt ?: trip.cancelledAt ?: trip.createdAt
    val date = formatTripTimestampUtc(endedAt).substringBefore(' ')
    val rating = trip.review?.let { " · ★ ${it.overall}/5" }.orEmpty()
    return "${trip.plannedMinutes} min · ${units.distance(trip.distanceKm, decimals = 2)} · $date$rating"
}
