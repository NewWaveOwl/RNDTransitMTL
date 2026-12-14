/*
 * Main author(s): Artiom (65%), Jimmy (21%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.history

import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import androidx.compose.foundation.background
import com.example.rnd_transit_mtl.state.NullableTripIdSaver
import com.example.rnd_transit_mtl.model.ids.TripId
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import com.example.rnd_transit_mtl.layout.PageTitle
import com.example.rnd_transit_mtl.navigation.HistoryScreenKey
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rnd_transit_mtl.ViewModels.history.GroupHistoryViewModel
import com.example.rnd_transit_mtl.ViewModels.history.groupSectionFor
import com.example.rnd_transit_mtl.data.group.LocalGroupRepository
import com.example.rnd_transit_mtl.data.trips.LocalCloudTrips
import com.example.rnd_transit_mtl.data.trips.tryCloudAction
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.TripActionResult
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

/**
 * Displays owner-scoped History for signed-in users and local History for guests.
 *
 * Remove requests confirmation. Only the dialog's explicit confirmation
 * calls removeCompleted. Cancel, Back and outside dismissal keep the trip.
 */
@Composable
fun HistoryScreen(
    onOpenDetails: ((TripId) -> Unit)? = null,
    onReview: ((TripId) -> Unit)? = null,
    isDestinationActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tripsStore = LocalTripsStore.current
    val cloud = LocalCloudTrips.current
    val scope = rememberCoroutineScope()
    val cloudPage = cloud?.historySnapshot
    var loadedRevision by remember(cloud) { mutableStateOf(-1) }
    var loading by remember(cloud) { mutableStateOf(cloud != null) }
    var loadFailed by remember(cloud) { mutableStateOf(false) }
    var retry by remember(cloud) { mutableStateOf(0) }
    var loadingMore by remember(cloud) { mutableStateOf(false) }
    var loadMoreFailed by remember(cloud, cloudPage) { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }

    LaunchedEffect(cloud, cloud?.revision, isDestinationActive, retry) {
        if (cloud != null && isDestinationActive) {
            loading = true
            loadFailed = false
            try {
                val requestedRevision = cloud.revision
                loadFailed = !tryCloudAction {
                    cloud.history()
                    loadedRevision = requestedRevision
                }
            } finally {
                loading = false
            }
        }
    }

    val latestDestinationActive by rememberUpdatedState(
        isDestinationActive
    )

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    // Store only the ID. Resolve the latest record from TripsStore.
    var pendingRemovalId by rememberSaveable(stateSaver = NullableTripIdSaver) {
        mutableStateOf<TripId?>(null)
    }

    var filterName by rememberSaveable { mutableStateOf(TripHistoryFilter.ALL.name) }
    val filter = TripHistoryFilter.entries.firstOrNull { it.name == filterName } ?: TripHistoryFilter.ALL
    val textTripGone = stringResource(Res.string.msg_trip_gone)
    val textAlreadyRemoved = stringResource(Res.string.msg_already_removed)
    val textRemoveRetry = stringResource(Res.string.msg_remove_retry)
    val textRemoveFailed = stringResource(Res.string.msg_remove_failed)

    // History lists completed trips and cancelled trips the user chose to keep.
    val snapshot by tripsStore.state
    val localRecords = snapshot.completedTrips + snapshot.cancelledTrips
    val historyRecords = if (cloud != null) {
        // Pending records remain visible offline. Keep acknowledged local records
        // visible until History has fetched the corresponding cloud revision.
        val localVisible = localRecords.filter {
            it.id in snapshot.pendingFinalTripIds || loadedRevision != cloud.revision
        }
        (localVisible + cloudPage?.trips.orEmpty()).distinctBy { it.id }
    } else {
        localRecords
    }
    val pendingRemovalTrip = historyRecords.firstOrNull {
        it.id == pendingRemovalId
    }

    // Who travelled on each group trip, read in one request for the visible records.
    val groupRepository = LocalGroupRepository.current
    val groupHistory = groupRepository?.let { viewModel { GroupHistoryViewModel(it) } }
    val groupSections = groupHistory?.sections?.collectAsStateWithLifecycle()?.value
    // Reloaded on every visit: a group trip can gain participants after the user finished it.
    LaunchedEffect(groupHistory, historyRecords.mapNotNull { it.groupTripId }, isDestinationActive) {
        if (isDestinationActive) groupHistory?.load(historyRecords)
    }

    // Do not leave a confirmation pending after navigating away.
    // Also recover if another action removes the selected record.
    LaunchedEffect(
        isDestinationActive,
        pendingRemovalId,
        pendingRemovalTrip?.id
    ) {
        if (!isDestinationActive) {
            pendingRemovalId = null
        } else if (
            pendingRemovalId != null &&
            pendingRemovalTrip == null
        ) {
            pendingRemovalId = null
            errorMessage = textTripGone
        }
    }

    fun openExistingTrip(
        tripId: TripId,
        callback: (TripId) -> Unit
    ) {
        if (!latestDestinationActive) return

        val trip = historyRecords.firstOrNull { it.id == tripId }
        if (trip == null) {
            errorMessage = textTripGone
        } else {
            errorMessage = null
            if (cloud != null) tripsStore.acceptStoredTrip(trip)
            callback(tripId)
        }
    }

    fun requestRemoval(tripId: TripId) {
        if (!latestDestinationActive) return

        val trip = historyRecords.firstOrNull { it.id == tripId }
        if (trip == null) {
            errorMessage = textTripGone
            return
        }

        errorMessage = null
        pendingRemovalId = tripId
    }

    fun confirmRemoval() {
        if (!latestDestinationActive) return
        val tripId = pendingRemovalId ?: return

        // Check again at confirmation time, rather than using an old record.
        val trip = historyRecords.firstOrNull { it.id == tripId }
        if (trip == null) {
            pendingRemovalId = null
            errorMessage = textAlreadyRemoved
            return
        }

        if (cloud != null) {
            if (removing) return
            removing = true
            scope.launch {
                try {
                    if (tryCloudAction { cloud.removeTrip(tripId) }) {
                        pendingRemovalId = null
                        errorMessage = null
                    } else {
                        errorMessage = textRemoveRetry
                    }
                } finally {
                    removing = false
                }
            }
            return
        }

        when (val result = tripsStore.removeFromHistory(tripId)) {
            TripActionResult.Applied -> {
                pendingRemovalId = null
                errorMessage = null
            }

            is TripActionResult.MissingTrip -> {
                pendingRemovalId = null
                errorMessage = textAlreadyRemoved
            }

            is TripActionResult.InvalidInput -> {
                pendingRemovalId = null
                errorMessage = result.message
            }

            else -> {
                pendingRemovalId = null
                errorMessage = textRemoveFailed
            }
        }
    }

    val detailsCallback: ((TripId) -> Unit)? =
        onOpenDetails?.let { callback ->
            { tripId -> openExistingTrip(tripId, callback) }
        }

    val reviewCallback: ((TripId) -> Unit)? =
        onReview?.let { callback ->
            { tripId -> openExistingTrip(tripId, callback) }
        }

    val desktop = LocalBrowserLayout.current
    Column(modifier.fillMaxSize().background(if (desktop) TransitWhite else Color.White)) {
        if (desktop) {
            PageTitle(title = stringResource(HistoryScreenKey.screenTitle), layoutScale = 1f, highlighted = false)
        }
        if (desktop && loadFailed) {
            TextButton(onClick = { retry++ }, enabled = isDestinationActive && !loading) {
                Text(stringResource(Res.string.history_cloud_retry))
            }
        }
        HistoryContent(
            trips = historyTrips(historyRecords, filter),
            filter = filter,
            totalCount = historyRecords.size,
            onFilterChange = { selected ->
                if (latestDestinationActive) {
                    filterName = selected.name
                    errorMessage = null
                }
            },
            onOpenDetails = detailsCallback,
            onReview = reviewCallback,
            onRemove = { requestRemoval(it) },
            actionsEnabled = isDestinationActive,
            errorMessage = errorMessage,
            isLoading = loading,
            loadFailed = loadFailed,
            isLoadingMore = loadingMore,
            loadMoreFailed = loadMoreFailed,
            onLoadMore = if (cloud != null && cloudPage?.next != null) {
                {
                    if (latestDestinationActive && !loading && !loadingMore) {
                        loadingMore = true
                        loadMoreFailed = false
                        scope.launch {
                            try {
                                loadMoreFailed = !tryCloudAction { cloud.loadMoreHistory(cloudPage) }
                            } finally {
                                loadingMore = false
                            }
                        }
                    }
                }
            } else {
                null
            },
            groupSectionFor = { trip -> groupSectionFor(trip, groupSections) },
            onRetryLoad = if (loadFailed) ({ retry++ }) else null,
        )
    }
    if (isDestinationActive && pendingRemovalTrip != null) {
        AlertDialog(
            onDismissRequest = {
                pendingRemovalId = null
            },
            containerColor = TransitWhite,
            titleContentColor = TransitComplementary,
            textContentColor = TransitComplementary,
            title = {
                Text(stringResource(Res.string.history_remove_title))
            },
            text = {
                Text(
                    stringResource(Res.string.history_remove_body, pendingRemovalTrip.title) +
                        if (errorMessage != null) "\n${errorMessage.orEmpty()}" else ""
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !removing,
                    onClick = { confirmRemoval() }
                ) {
                    Text(
                        stringResource(Res.string.history_remove_trip),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingRemovalId = null
                    }
                ) {
                    Text(stringResource(Res.string.history_keep_trip), color = TransitMain)
                }
            }
        )
    }
}
