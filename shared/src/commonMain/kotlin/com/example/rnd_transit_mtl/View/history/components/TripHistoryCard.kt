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
import rnd_transit_mtl.shared.generated.resources.trip_cover_default

// Layout settings — dp sizes, cover photo share and horizontal swipe threshold used by the history card.
private val HistoryCardContentPadding = 16.dp
private val HistoryCardSectionSpacing = 12.dp
private val HistoryCardButtonMinHeight = 48.dp
private val HistoryCardExpandIconSize = 20.dp
private val HistoryCardSwipeThreshold = 64.dp
private val HistoryCardCoverMinHeight = 140.dp
// Share of the card width taken by the cover photo.
private const val HistoryCardCoverWeight = 0.42f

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
) {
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
                    onClickLabel = if (actionsVisible) "Hide trip actions" else "Show trip actions",
                    onDoubleClick = onOpenDetails,
                    onLongClickLabel = "Show edit and remove actions",
                    onLongClick = { latestShowActions() },
                    onClick = { if (actionsVisible) latestHideActions() else latestShowActions() },
                ),
            shape = RoundedCornerShape(0.dp),
            colors = CardDefaults.cardColors(containerColor = TransitWhite, contentColor = TransitMain),
            border = BorderStroke(width = 1.dp, color = TransitMain.copy(alpha = 0.15f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            HistoryCardCoverRow(
                trip = trip,
                cancelled = cancelled,
                hasReview = review != null,
                groupSection = groupSection,
            )
            Column(
                modifier = Modifier.padding(
                    start = HistoryCardContentPadding,
                    end = HistoryCardContentPadding,
                    bottom = HistoryCardContentPadding / 2,
                ),
                verticalArrangement = Arrangement.spacedBy(HistoryCardSectionSpacing),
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
                        modifier = Modifier.padding(top = HistoryCardSectionSpacing),
                    )
                }
                HistoryCardFooterRow(
                    expanded = expanded,
                    actionsVisible = actionsVisible,
                    actionsEnabled = actionsEnabled,
                    onToggleExpanded = onToggleExpanded,
                    onOpenDetails = onOpenDetails,
                    onToggleActions = { if (actionsVisible) onHideActions() else onShowActions() },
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
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = HistoryCardCoverMinHeight),
    ) {
        Box(
            modifier = Modifier
                .weight(HistoryCardCoverWeight)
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
                .weight(1f - HistoryCardCoverWeight)
                .padding(
                    start = 4.dp,
                    end = HistoryCardContentPadding,
                    top = HistoryCardContentPadding,
                    bottom = HistoryCardSectionSpacing,
                ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            HistoryCardStatusPill(cancelled = cancelled, hasReview = hasReview)
            Text(
                text = trip.title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            GroupTripBadge(state = groupSection, contentColor = TransitMain)
            Text(
                text = "${trip.origin.label} to ${trip.destination.label}",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = historyCardSummaryLine(trip),
                style = MaterialTheme.typography.labelLarge,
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
            cancelled -> "Cancelled"
            !hasReview -> "Not reviewed"
            else -> "Reviewed"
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
    modifier: Modifier = Modifier,
) {
    val review = trip.review
    Column(modifier, verticalArrangement = Arrangement.spacedBy(HistoryCardSectionSpacing)) {
        Text(
            text = "From ${formatGeoPoint(trip.origin.point)} to ${formatGeoPoint(trip.destination.point)}",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(text = "Transport: ${tripTransportSummary(trip)}", style = MaterialTheme.typography.bodyMedium)
        Text(text = "Routes: ${tripRouteSummary(trip)}", style = MaterialTheme.typography.bodyMedium)
        if (cancelled) {
            Text(
                text = "Cancelled: " + formatTripTimestampUtc(trip.cancelledAt ?: trip.createdAt),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "Cancelled before the end, so it cannot be reviewed.",
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            val completionText = trip.completedAt?.let(::formatTripTimestampUtc) ?: "Completion information unavailable"
            Text(text = "Completed: $completionText", style = MaterialTheme.typography.bodySmall)
            if (review == null) {
                Text(
                    text = "No review saved. You can review this trip later.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                RatingStarsDisplay(
                    label = "Overall experience",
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

/** Footer row with the More/Less, Details and Actions buttons inside [TripHistoryCard]. */
@Composable
private fun HistoryCardFooterRow(
    expanded: Boolean,
    actionsVisible: Boolean,
    actionsEnabled: Boolean,
    onToggleExpanded: () -> Unit,
    onOpenDetails: (() -> Unit)?,
    onToggleActions: () -> Unit,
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
            Text(if (expanded) "Less" else "More")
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
            Text("Details")
        }
        TextButton(
            onClick = onToggleActions,
            enabled = actionsEnabled,
            colors = colors,
            modifier = Modifier.weight(1f).heightIn(min = HistoryCardButtonMinHeight),
        ) {
            Text(if (actionsVisible) "Hide actions" else "Actions")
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
                    text = if (!hasReview) "Review" else "Edit review",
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
            Text(text = "Remove", modifier = Modifier.padding(start = 6.dp))
        }
    }
}

/**
 * The collapsed card's second line: planned time, distance, end date and,
 * for a reviewed trip, its overall rating.
 *
 * @param trip Completed or kept cancelled trip.
 * @return Formatted summary string.
 */
internal fun historyCardSummaryLine(trip: Trip): String {
    val endedAt = trip.completedAt ?: trip.cancelledAt ?: trip.createdAt
    val date = formatTripTimestampUtc(endedAt).substringBefore(' ')
    val rating = trip.review?.let { " · ★ ${it.overall}/5" }.orEmpty()
    return "${trip.plannedMinutes} min · ${formatDemoDistanceKm(trip.distanceKm)} km · $date$rating"
}
