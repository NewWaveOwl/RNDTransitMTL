/*
 * Main author(s): Caio (94%)
 * AI-generated: ~95% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~94% of the lines
 */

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
 * Who travelled on each group trip in History and saved trip details. Reads the participants
 * of every shown group trip in one request. A group trip can still gain participants after the
 * user finished it (PR #123 review), so each load refetches them; what's already shown stays on
 * screen while it reloads. This is display data only; trips stay in TripsStore.
 *
 * @param repository Server access for groups.
 */
internal class GroupHistoryViewModel(
    private val repository: GroupRepository,
) : ViewModel() {
    private val mutableSections = MutableStateFlow<Map<GroupTripId, GroupSectionState>>(emptyMap())

    /** Section state per group trip that was asked for. */
    val sections: StateFlow<Map<GroupTripId, GroupSectionState>> = mutableSections.asStateFlow()

    /** Group trips whose participants are being read right now. */
    private val inFlight = mutableSetOf<GroupTripId>()

    /**
     * Loads (or reloads) the participants of the group trips among [trips], in one request.
     * Solo trips make no request, and a trip already being read isn't requested twice.
     *
     * @param trips Trips about to be shown.
     */
    fun load(trips: List<Trip>) {
        fetch(trips.mapNotNull { it.groupTripId }.toSet())
    }

    /** Loads again every group trip that couldn't be read. */
    fun retry() {
        val ids = mutableSections.value
            .filterValues { it is GroupSectionState.Unavailable }
            .keys
        fetch(ids)
    }

    private fun fetch(requested: Set<GroupTripId>) {
        val ids = requested - inFlight
        if (ids.isEmpty()) return
        inFlight += ids
        // Only trips with nothing to show yet say Loading; the others keep their last list.
        mutableSections.update { sections ->
            sections + ids.filter { sections[it] !is GroupSectionState.Ready }.associateWith { GroupSectionState.Loading }
        }
        viewModelScope.launch {
            val loaded = try {
                val participants = repository.participants(ids)
                ids.associateWith { id -> groupSectionOf(id, participants[id].orEmpty()) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ids.associateWith { GroupSectionState.Unavailable(GroupUnavailableReason.Offline) }
            }
            inFlight -= ids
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
