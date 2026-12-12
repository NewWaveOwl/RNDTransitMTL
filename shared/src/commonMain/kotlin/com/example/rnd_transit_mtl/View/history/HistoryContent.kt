package com.example.rnd_transit_mtl.View.history
import com.example.rnd_transit_mtl.model.ids.TripId

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitSelected
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.View.history.components.TripHistoryCard
import com.example.rnd_transit_mtl.model.group.GroupSectionState
import com.example.rnd_transit_mtl.model.trip.TripStatus
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import org.jetbrains.compose.resources.pluralStringResource

// Layout settings — cards fill the viewport; headings and filters retain their horizontal inset.
private val HistoryHeadingHorizontalPadding = 16.dp
private val HistoryListVerticalPadding = 16.dp

/**
 * Presents an already sorted/filtered list.
 *
 * The only local state is card expansion and tray visibility.
 * Stable item keys associate those states with trip IDs.
 * Collection operations are delegated to the screen.
 *
 * @param groupSectionFor Group badge state for a trip; solo trips get [GroupSectionState.Solo].
 */
@Composable
fun HistoryContent(
    trips: List<Trip>,
    filter: TripHistoryFilter,
    totalCount: Int,
    onFilterChange: (TripHistoryFilter) -> Unit,
    onOpenDetails: ((TripId) -> Unit)?,
    onReview: ((TripId) -> Unit)?,
    onRemove: (TripId) -> Unit,
    modifier: Modifier = Modifier,
    actionsEnabled: Boolean = true,
    errorMessage: String? = null,
    isLoading: Boolean = false,
    loadFailed: Boolean = false,
    isLoadingMore: Boolean = false,
    loadMoreFailed: Boolean = false,
    onLoadMore: (() -> Unit)? = null,
    groupSectionFor: (Trip) -> GroupSectionState = { GroupSectionState.Solo },
) {
    if (LocalBrowserLayout.current) {
        WebHistoryContent(
            trips = trips,
            filter = filter,
            totalCount = totalCount,
            onFilter = onFilterChange,
            onDetails = onOpenDetails,
            onReview = onReview,
            onRemove = onRemove,
            enabled = actionsEnabled,
            error = errorMessage,
            loading = isLoading,
            loadFailed = loadFailed,
            loadingMore = isLoadingMore,
            loadMoreFailed = loadMoreFailed,
            onLoadMore = onLoadMore,
            groupSectionFor = groupSectionFor,
        )
        return
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TransitMain),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
            contentPadding = PaddingValues(vertical = HistoryListVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = HistoryHeadingHorizontalPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = historyCountLabel(totalCount, onLoadMore != null),
                        style = MaterialTheme.typography.titleMedium,
                        color = TransitWhite
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TripHistoryFilter.entries.forEach { option ->
                            FilterChip(
                                selected = filter == option,
                                onClick = { onFilterChange(option) },
                                enabled = actionsEnabled,
                                label = { Text(stringResource(option.label)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = TransitMain,
                                    labelColor = TransitWhite,
                                    selectedContainerColor = TransitSelected,
                                    selectedLabelColor = TransitMain
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                item {
                    Text(
                        text = errorMessage,
                        modifier = Modifier.padding(horizontal = HistoryHeadingHorizontalPadding),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TransitWhite
                    )
                }
            }

            if (isLoading) {
                item {
                    Column(Modifier.fillMaxWidth().background(TransitWhite).padding(16.dp)) {
                        Text(
                            if (totalCount == 0) stringResource(Res.string.history_loading) else stringResource(Res.string.history_refreshing),
                            color = TransitMain
                        )
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            if (!isLoading && !loadFailed && trips.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = TransitWhite,
                                shape = RoundedCornerShape(0.dp)
                            )
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = when {
                                onLoadMore != null -> stringResource(Res.string.history_no_matching)
                                totalCount == 0 -> stringResource(Res.string.history_no_trips_yet)
                                filter == TripHistoryFilter.REVIEWED ->
                                    stringResource(Res.string.history_no_reviewed)
                                filter == TripHistoryFilter.NOT_REVIEWED ->
                                    stringResource(Res.string.history_all_reviewed)
                                filter == TripHistoryFilter.CANCELLED ->
                                    stringResource(Res.string.history_no_cancelled)
                                else -> stringResource(Res.string.history_none_to_display)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = TransitMain
                        )

                        Text(
                            text = when {
                                onLoadMore != null -> stringResource(Res.string.history_load_more_or_filter)
                                totalCount == 0 -> stringResource(Res.string.history_finish_to_add)
                                else -> stringResource(Res.string.history_choose_filter)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = TransitMain
                        )

                        if (filter != TripHistoryFilter.ALL) {
                            TextButton(
                                onClick = {
                                    onFilterChange(TripHistoryFilter.ALL)
                                },
                                enabled = actionsEnabled
                            ) {
                                Text(stringResource(Res.string.history_show_all))
                            }
                        }
                    }
                }
            }

            items(
                items = trips,
                key = { trip -> trip.id }
            ) { trip ->
                var expanded by rememberSaveable(trip.id) {
                    mutableStateOf(false)
                }
                var actionsVisible by rememberSaveable(trip.id) {
                    mutableStateOf(false)
                }

                TripHistoryCard(
                    trip = trip,
                    expanded = expanded,
                    actionsVisible = actionsVisible,
                    onToggleExpanded = { expanded = !expanded },
                    onShowActions = { actionsVisible = true },
                    onHideActions = { actionsVisible = false },
                    onOpenDetails = onOpenDetails?.let { callback ->
                        { callback(trip.id) }
                    },
                    // Cancelled trips cannot be reviewed.
                    onReview = onReview?.takeIf { trip.status == TripStatus.Completed }?.let { callback ->
                        { callback(trip.id) }
                    },
                    onRemove = { onRemove(trip.id) },
                    actionsEnabled = actionsEnabled,
                    groupSection = groupSectionFor(trip),
                )
            }

            if (onLoadMore != null) {
                item {
                    HistoryLoadMoreFooter(isLoadingMore, loadMoreFailed, actionsEnabled && !isLoading, onLoadMore)
                }
            }
        }
    }
}

@Composable
internal fun historyCountLabel(count: Int, hasMore: Boolean): String =
    pluralStringResource(if (hasMore) Res.plurals.history_trips_loaded else Res.plurals.history_saved_trips, count, count)

@Composable
internal fun HistoryLoadMoreFooter(loading: Boolean, failed: Boolean, enabled: Boolean, onLoadMore: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(TransitWhite).padding(16.dp)) {
        if (loading) {
            Text(stringResource(Res.string.history_loading_more), color = TransitMain)
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        } else {
            if (failed) Text(stringResource(Res.string.history_load_more_failed), color = TransitMain)
            TextButton(onClick = onLoadMore, enabled = enabled) {
                Text(if (failed) stringResource(Res.string.history_retry_load_more) else stringResource(Res.string.history_load_more))
            }
        }
    }
}
