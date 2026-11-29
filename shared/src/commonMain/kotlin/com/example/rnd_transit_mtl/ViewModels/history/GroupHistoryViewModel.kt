package com.example.rnd_transit_mtl.ViewModels.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rnd_transit_mtl.data.group.GroupRepository
import com.example.rnd_transit_mtl.model.group.GroupSectionState
import com.example.rnd_transit_mtl.model.group.GroupUnavailableReason
import com.example.rnd_transit_mtl.model.group.groupSectionOf
import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.model.trip.Trip
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Who travelled on each group trip in History and saved trip details. Reads the
 * participants of every not-yet-loaded group trip in one request and keeps them for the
 * life of the screen. This is display data only; trips stay in TripsStore.
 *
 * @param repository Server access for groups.
 */
internal class GroupHistoryViewModel(
    private val repository: GroupRepository,
) : ViewModel() {
    private val mutableSections = MutableStateFlow<Map<GroupTripId, GroupSectionState>>(emptyMap())

    /** Section state per group trip that was asked for. */
    val sections: StateFlow<Map<GroupTripId, GroupSectionState>> = mutableSections.asStateFlow()

    /**
     * Loads the group trips among [trips] that aren't loaded or loading yet. Solo trips
     * make no request.
     *
     * @param trips Trips about to be shown.
     */
    fun load(trips: List<Trip>) {
        val known = mutableSections.value
        val ids = trips.mapNotNull { it.groupTripId }.filter { it !in known }.toSet()
        fetch(ids)
    }

    /** Loads again every group trip that couldn't be read. */
    fun retry() {
        val ids = mutableSections.value
            .filterValues { it is GroupSectionState.Unavailable }
            .keys
        fetch(ids)
    }

    private fun fetch(ids: Set<GroupTripId>) {
        if (ids.isEmpty()) return
        mutableSections.update { sections -> sections + ids.associateWith { GroupSectionState.Loading } }
        viewModelScope.launch {
            val loaded = try {
                val participants = repository.participants(ids)
                ids.associateWith { id -> groupSectionOf(id, participants[id].orEmpty()) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ids.associateWith { GroupSectionState.Unavailable(GroupUnavailableReason.Offline) }
            }
            mutableSections.update { it + loaded }
        }
    }
}

/**
 * The section to show for one trip.
 *
 * @param trip Trip being shown.
 * @param sections Loaded sections from [GroupHistoryViewModel.sections], or null when the
 * user has no account (and so no group details).
 */
internal fun groupSectionFor(trip: Trip, sections: Map<GroupTripId, GroupSectionState>?): GroupSectionState {
    val id = trip.groupTripId ?: return GroupSectionState.Solo
    if (sections == null) return GroupSectionState.Unavailable(GroupUnavailableReason.SignedOut)
    return sections[id] ?: GroupSectionState.Loading
}
