/*
 * Main author(s): Artiom (68%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (live group trips #122), ~10% of the lines
 */

package com.example.rnd_transit_mtl.View.history
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.model.trip.*
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.group.GroupSectionState
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.GroupTripBadge
import com.example.rnd_transit_mtl.ui.theme.*
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat

/**
 * Browser History: a compact list under 800 dp, a table above.
 *
 * @param groupSectionFor Group badge state for a trip ("Party of N"); solo trips get [GroupSectionState.Solo].
 */
@Composable
internal fun WebHistoryContent(
    trips: List<Trip>,
    filter: TripHistoryFilter,
    totalCount: Int,
    onFilter: (TripHistoryFilter) -> Unit,
    onDetails: ((TripId) -> Unit)?,
    onReview: ((TripId) -> Unit)?,
    onRemove: (TripId) -> Unit,
    enabled: Boolean,
    error: String?,
    loading: Boolean,
    loadFailed: Boolean = false,
    loadingMore: Boolean = false,
    loadMoreFailed: Boolean = false,
    onLoadMore: (() -> Unit)? = null,
    groupSectionFor: (Trip) -> GroupSectionState = { GroupSectionState.Solo },
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(TransitWhite)) {
        val compact = maxWidth < 800.dp
        val inset = if (compact) 16.dp else 24.dp
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(Modifier.padding(horizontal = inset), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(historyCountLabel(totalCount, onLoadMore != null), color = TransitComplementary, fontSize = 18.sp)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TripHistoryFilter.entries.forEach { option ->
                            FilterChip(filter == option, { onFilter(option) }, enabled = enabled, label = { Text(stringResource(option.label)) })
                        }
                    }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (loading) {
                        Text(if (totalCount == 0) stringResource(Res.string.history_loading) else stringResource(Res.string.history_refreshing))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else if (!loadFailed && trips.isEmpty()) {
                        Text(
                            if (onLoadMore == null) stringResource(Res.string.history_none_to_display) else stringResource(Res.string.history_no_matching),
                            fontSize = 24.sp,
                        )
                    }
                }
            }
            if (!compact && trips.isNotEmpty()) item {
                Row(Modifier.fillMaxWidth().background(TransitComplementary).padding(inset),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(Res.string.history_col_destination, Res.string.history_col_ended, Res.string.history_col_budget, Res.string.history_review).map { stringResource(it) }.forEachIndexed { i, label ->
                        Text(label, Modifier.weight(if (i == 0) 2f else 1f), color = TransitWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
            items(trips, key = { it.id.value }) { trip ->
                val timestamp = formatTripTimestampUtc(trip.completedAt ?: trip.cancelledAt ?: trip.createdAt)
                val budget = stringResource(Res.string.duration_min, trip.plannedMinutes)
                Column(Modifier.fillMaxWidth().padding(horizontal = inset), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (compact) {
                        HistoryDestination(trip, enabled, onDetails, groupSectionFor(trip))
                        Text(timestamp, color = TransitComplementary)
                        Text(stringResource(Res.string.history_time_budget_value, budget), fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HistoryActions(trip, enabled, onReview, onRemove)
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(2f)) { HistoryDestination(trip, enabled, onDetails, groupSectionFor(trip)) }
                            Text(timestamp, Modifier.weight(1f), fontSize = 14.sp)
                            Text(budget, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                            Column(Modifier.weight(1f)) { HistoryActions(trip, enabled, onReview, onRemove) }
                        }
                    }
                    HorizontalDivider()
                }
            }
            if (onLoadMore != null) {
                item { HistoryLoadMoreFooter(loadingMore, loadMoreFailed, enabled && !loading, onLoadMore) }
            }
        }
    }
}

@Composable
private fun HistoryDestination(trip: Trip, enabled: Boolean, onDetails: ((TripId) -> Unit)?, group: GroupSectionState) {
    TextButton(onClick = { onDetails?.invoke(trip.id) }, enabled = enabled && onDetails != null,
        contentPadding = PaddingValues(0.dp)) {
        Text(trip.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TransitComplementary)
    }
    Text(tripTransportSummary(trip) + " · " + LocalDistanceFormat.current.distance(trip.distanceKm, roundDown = true), color = TransitComplementary)
    GroupTripBadge(state = group, contentColor = TransitComplementary)
    trip.review?.comment?.takeIf { it.isNotBlank() }?.let { Text(it, color = TransitMain) }
}

@Composable
private fun HistoryActions(trip: Trip, enabled: Boolean, onReview: ((TripId) -> Unit)?, onRemove: (TripId) -> Unit) {
    val completed = trip.status == TripStatus.Completed
    Button(onClick = { onReview?.invoke(trip.id) }, enabled = enabled && completed && onReview != null,
        colors = ButtonDefaults.buttonColors(containerColor = if (trip.review != null) TransitSelected else TransitComplementary)) {
        Text(stringResource(if (!completed) Res.string.history_cancelled else if (trip.review != null) Res.string.history_reviewed else Res.string.history_review))
    }
    TextButton(onClick = { onRemove(trip.id) }, enabled = enabled) { Text(stringResource(Res.string.action_remove)) }
}
