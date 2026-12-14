/*
 * Main author(s): Artiom (61%), Jimmy (27%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (live group trips #122), ~5% of the lines
 */

package com.example.rnd_transit_mtl.View.trip_details

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.rnd_transit_mtl.View.history.formatTripTimestampUtc
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rnd_transit_mtl.ViewModels.history.GroupHistoryViewModel
import com.example.rnd_transit_mtl.ViewModels.history.groupSectionFor
import com.example.rnd_transit_mtl.data.group.LocalGroupRepository
import com.example.rnd_transit_mtl.data.trips.LocalCloudTrips
import com.example.rnd_transit_mtl.data.trips.tryCloudAction
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.navigation.LocalTripNavigation
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.TripDetailsV3
import kotlinx.coroutines.launch
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

// Layout settings — delegated to TripDetailsV3.kt and TripDetailsContent.kt.

/**
 * Resolves the latest saved record by stable ID and coordinates cloud edit/delete dialogs.
 * No trip is generated, appended, or reconstructed from a route snapshot.
 *
 * @param tripId Stable identifier of the trip being inspected.
 * @param onReturnToHistory Navigates back to History when the trip is missing or cancelled.
 * @param onReview Optional callback opening the review editor for [tripId].
 * @param isDestinationActive True only while this details entry is on top of the back stack.
 * @param modifier Parent layout constraints.
 */
@Composable
fun TripDetailsScreen(
    tripId: TripId,
    onReturnToHistory: () -> Unit,
    onReview: ((TripId) -> Unit)? = null,
    isDestinationActive: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val tripsStore = LocalTripsStore.current
    val cloud = LocalCloudTrips.current
    val scope = rememberCoroutineScope()
    var storedTrip by remember(cloud, tripId) { mutableStateOf<Trip?>(null) }
    var loading by remember(cloud, tripId) { mutableStateOf(cloud != null) }
    var loadFailed by remember(cloud, tripId) { mutableStateOf(false) }
    var retry by remember { mutableStateOf(0) }
    var edit by remember(tripId) { mutableStateOf(false) }
    var confirmingReviewDeletion by remember(tripId) { mutableStateOf(false) }
    var title by remember(tripId) { mutableStateOf("") }
    var description by remember(tripId) { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(cloud, tripId, cloud?.revision, isDestinationActive, retry) {
        if (cloud != null && isDestinationActive) {
            loading = storedTrip == null
            loadFailed = !tryCloudAction { storedTrip = cloud.details(tripId) }
            loading = false
        }
    }

    if (cloud != null && (loading || loadFailed)) {
        TripDetailsLoadStateView(
            loading = loading,
            loadFailed = loadFailed,
            onRetry = { retry++ },
            onReturnToHistory = onReturnToHistory,
            modifier = modifier,
        )
        return
    }

    val snapshot by tripsStore.state
    val trip = if (cloud != null) {
        storedTrip
    } else {
        snapshot.completedTrips.firstOrNull { it.id == tripId }
            ?: snapshot.cancelledTrips.firstOrNull { it.id == tripId }
    }

    val textTripGone = stringResource(Res.string.msg_trip_gone)
    val textSaveFailed = stringResource(Res.string.msg_save_changes_failed)
    val latestDestinationActive by rememberUpdatedState(isDestinationActive)
    var errorMessage by remember(tripId) { mutableStateOf<String?>(null) }
    val reviewCallback: (() -> Unit)? = onReview?.let { callback ->
        {
            if (latestDestinationActive) {
                if (tripsStore.findCompleted(tripId) == null) {
                    errorMessage = textTripGone
                } else {
                    errorMessage = null
                    callback(tripId)
                }
            }
        }
    }

    val navigation = LocalTripNavigation.current
    // Who travelled on a group trip; a solo trip makes no request.
    val groupRepository = LocalGroupRepository.current
    val groupHistory = groupRepository?.let { viewModel { GroupHistoryViewModel(it) } }
    val groupSections = groupHistory?.sections?.collectAsStateWithLifecycle()?.value
    // Reloaded on every visit, as in History: more members may have started the trip since.
    LaunchedEffect(groupHistory, trip?.groupTripId, isDestinationActive) {
        if (isDestinationActive) trip?.let { groupHistory?.load(listOf(it)) }
    }

    if (trip != null) {
        fun saveChanges() {
            if (saving) return
            val editingTrip = edit
            val updatedTitle = title.trim()
            val updatedDescription = description.trim()
            saving = true
            scope.launch {
                try {
                    val saved = if (cloud == null) {
                        editingTrip && tripsStore.editSavedTrip(tripId, updatedTitle, updatedDescription)
                    } else {
                        tryCloudAction {
                            cloud.flushFinalTrip(tripId)
                            cloud.mutate {
                                if (editingTrip) {
                                    check(updateTrip(tripId, updatedTitle, updatedDescription)) { "Trip unavailable." }
                                } else {
                                    deleteReview(tripId)
                                }
                            }
                        }
                    }
                    if (saved) {
                        if (cloud != null && editingTrip) {
                            storedTrip = storedTrip?.copy(title = updatedTitle, description = updatedDescription)
                            tripsStore.editSavedTrip(tripId, updatedTitle, updatedDescription)
                        }
                        edit = false
                        confirmingReviewDeletion = false
                        errorMessage = null
                    } else {
                        errorMessage = textSaveFailed
                    }
                } finally {
                    saving = false
                }
            }
        }

        TripDetailsV3(
            trip = trip,
            completedLabel = formatTripTimestampUtc(trip.completedAt ?: trip.cancelledAt ?: trip.createdAt),
            onRepeat = { if (latestDestinationActive) navigation.openPlannerCopy(tripId, true) },
            onEditCopy = { if (latestDestinationActive) navigation.openPlannerCopy(tripId, false) },
            onReview = reviewCallback.takeIf { trip.status == TripStatus.Completed },
            onTripSettings = {
                title = trip.title
                description = trip.description
                errorMessage = null
                edit = true
            },
            onDeleteReview = if (cloud != null && trip.review != null) {
                {
                    errorMessage = null
                    confirmingReviewDeletion = true
                }
            } else null,
            enabled = isDestinationActive,
            errorMessage = errorMessage,
            modifier = modifier,
            groupSection = groupSectionFor(trip, groupSections),
            onRetryGroup = groupHistory?.let { it::retry },
        )

        if (isDestinationActive && (edit || confirmingReviewDeletion)) {
            TripDetailsEditOrDeleteDialog(
                editingTrip = edit,
                title = title,
                description = description,
                saving = saving,
                errorMessage = errorMessage,
                onTitleChange = { title = it },
                onDescriptionChange = { description = it },
                onConfirm = { saveChanges() },
                onDismiss = {
                    if (!saving) {
                        edit = false
                        confirmingReviewDeletion = false
                        errorMessage = null
                    }
                },
            )
        }
        return
    }

    TripDetailsContent(
        trip = null,
        onReturnToHistory = { if (latestDestinationActive) onReturnToHistory() },
        onReview = null,
        onOpenImageReference = {},
        actionsEnabled = isDestinationActive,
        errorMessage = errorMessage,
        modifier = modifier,
    )
}

/** Loading or retry fallback shown while fetching cloud trip details. */
@Composable
private fun TripDetailsLoadStateView(
    loading: Boolean,
    loadFailed: Boolean,
    onRetry: () -> Unit,
    onReturnToHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(stringResource(if (loading) Res.string.details_loading else Res.string.details_load_failed))
        if (loadFailed) TextButton(onClick = onRetry) { Text(stringResource(Res.string.action_retry)) }
        TextButton(onClick = onReturnToHistory) { Text(stringResource(Res.string.details_return_history)) }
    }
}

/** Modal dialog supporting either editing a saved trip's metadata or confirming review deletion. */
@Composable
private fun TripDetailsEditOrDeleteDialog(
    editingTrip: Boolean,
    title: String,
    description: String,
    saving: Boolean,
    errorMessage: String?,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (editingTrip) Res.string.details_trip_settings else Res.string.details_delete_review_title)) },
        text = {
            Column {
                if (editingTrip) {
                    OutlinedTextField(
                        title,
                        onValueChange = { onTitleChange(it.replace('\n', ' ').replace('\r', ' ')) },
                        label = { Text(stringResource(Res.string.proposal_trip_name)) },
                        enabled = !saving,
                        singleLine = true,
                    )
                    OutlinedTextField(description, onDescriptionChange, label = { Text(stringResource(Res.string.details_description)) }, enabled = !saving)
                }
                errorMessage?.let { Text(it) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && (!editingTrip || (title.isNotBlank() && description.isNotBlank())),
                onClick = onConfirm,
            ) { Text(stringResource(if (editingTrip) Res.string.action_save else Res.string.details_delete_review)) }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
        },
    )
}
