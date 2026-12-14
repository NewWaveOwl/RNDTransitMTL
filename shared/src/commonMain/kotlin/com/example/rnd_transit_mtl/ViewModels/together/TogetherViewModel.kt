/*
 * Main author(s): Caio (98%)
 * AI-generated: 100% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~98% of the lines
 */

package com.example.rnd_transit_mtl.ViewModels.together

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rnd_transit_mtl.data.group.GroupFailure
import com.example.rnd_transit_mtl.data.group.GroupRepository
import com.example.rnd_transit_mtl.data.group.GroupSync
import com.example.rnd_transit_mtl.model.group.Group
import com.example.rnd_transit_mtl.model.group.GroupJoinCode
import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.model.trip.TripJourneyKind
import com.example.rnd_transit_mtl.state.trip.TripActionResult
import com.example.rnd_transit_mtl.state.trip.TripsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Whether live group updates are currently arriving. */
internal enum class GroupConnection { Live, Reconnecting }

/** The trip action the Together screen offers, given the group and the user's active trip. */
internal enum class TogetherTripAction {
    /** Nothing to offer: no group, or the host hasn't planned a trip yet. */
    None,

    /** The host has an active solo trip they can share with the group. */
    ShareActiveTrip,

    /** The host shared a trip and this member hasn't started it yet. */
    StartGroupTrip,

    /** The user is already on the group's current trip. */
    OnGroupTrip,

    /** The host shared a trip, but this member is on another trip and must finish it first. */
    FinishCurrentTripFirst,

    /** No trip shared yet; members wait for the host. */
    WaitForHost,

    /** The user finished the group trip; the group ends once everyone has. */
    WaitForOthersToFinish,
}

/**
 * Together screen state.
 *
 * @property loading True until the first check for an existing group finishes.
 * @property loadFailed True when the last check for an existing group failed, so the user
 * may be in a group that isn't shown; the screen offers a retry.
 * @property group The open group the user is in, or null.
 * @property joinFormOpen Whether the join-by-code field is shown.
 * @property codeInput Code typed so far, normalized to upper case without spaces.
 * @property busy True while a create, join, leave, share or start request runs.
 * @property message Error or notice to show once, such as an expired code or a group that ended.
 * @property connection Whether live updates are arriving.
 * @property openTrip A group trip that just started; the screen opens it, then calls
 * [TogetherViewModel.onTripOpened].
 * @property finishedTripId The group trip whose finish the server recorded for this user. It counts
 * as finished even when the ended trip was saved solo (a share that landed after the trip ended).
 */
internal data class TogetherUiState(
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val group: Group? = null,
    val joinFormOpen: Boolean = false,
    val codeInput: String = "",
    val busy: Boolean = false,
    val message: String? = null,
    val connection: GroupConnection = GroupConnection.Live,
    val openTrip: Trip? = null,
    val finishedTripId: GroupTripId? = null,
) {
    /** True when [codeInput] is a complete, valid code. */
    val codeValid: Boolean get() = GroupJoinCode.parseOrNull(codeInput) != null
}

/**
 * Decides which trip action to offer. Kept outside the ViewModel because the active trip
 * is owned by [TripsStore], the single source of truth, and read by the screen.
 *
 * @param state Current Together state.
 * @param userId The signed-in user.
 * @param activeTrip The user's active trip, or null.
 * @param pastTrips The user's completed and cancelled trips.
 */
internal fun togetherTripAction(
    state: TogetherUiState,
    userId: UserId,
    activeTrip: Trip?,
    pastTrips: List<Trip> = emptyList(),
): TogetherTripAction {
    val group = state.group ?: return TogetherTripAction.None
    val sharedId = group.currentTripId
    if (sharedId != null && activeTrip?.groupTripId == sharedId) return TogetherTripAction.OnGroupTrip
    if (sharedId != null && (state.finishedTripId == sharedId || pastTrips.any { it.groupTripId == sharedId })) {
        return TogetherTripAction.WaitForOthersToFinish
    }
    return if (group.isHost(userId)) {
        // One group trip at a time: the server refuses a new share while the group has one.
        val shareable = sharedId == null && activeTrip != null && activeTrip.groupTripId == null &&
            activeTrip.journey?.kind != TripJourneyKind.Return
        if (shareable) TogetherTripAction.ShareActiveTrip else TogetherTripAction.None
    } else when {
        sharedId == null -> TogetherTripAction.WaitForHost
        activeTrip != null -> TogetherTripAction.FinishCurrentTripFirst
        else -> TogetherTripAction.StartGroupTrip
    }
}

/** What the planner lets the user do while they are in a group. */
internal sealed interface PlannerGroupGate {
    /** Not in a group, or hosting it: plan and start trips as usual. */
    data object Open : PlannerGroupGate

    /**
     * A member waiting for the host to share the next trip; starting a trip is blocked.
     *
     * @property hostName The host's display name.
     */
    data class WaitForHost(val hostName: String) : PlannerGroupGate

    /**
     * The host shared a trip this member hasn't taken yet; they join it from Together.
     *
     * @property hostName The host's display name.
     */
    data class JoinSharedTrip(val hostName: String) : PlannerGroupGate

    /** The user finished the group trip; nobody starts another until everyone has finished. */
    data object WaitForOthersToFinish : PlannerGroupGate
}

/**
 * Decides whether the planner may start a trip. Only the host plans trips for a group;
 * members follow the trip the host shares, and once someone finishes it they wait for
 * the rest of the group (the host can end the group by leaving).
 *
 * @param group The open group the user is in, or null.
 * @param userId The signed-in user, or null for a guest.
 * @param pastTrips The user's completed and cancelled trips, so a group trip they already
 * took isn't offered again.
 * @param finishedTripId The group trip whose finish the server recorded for this user
 * ([TogetherUiState.finishedTripId]); it counts even when the ended trip was saved solo.
 */
internal fun plannerGroupGate(
    group: Group?,
    userId: UserId?,
    pastTrips: List<Trip>,
    finishedTripId: GroupTripId? = null,
): PlannerGroupGate {
    if (group == null || userId == null) return PlannerGroupGate.Open
    val sharedId = group.currentTripId
    if (sharedId != null && (finishedTripId == sharedId || pastTrips.any { it.groupTripId == sharedId })) {
        return PlannerGroupGate.WaitForOthersToFinish
    }
    if (group.isHost(userId)) return PlannerGroupGate.Open
    val hostName = group.host?.displayName ?: "the host"
    return if (sharedId == null) {
        PlannerGroupGate.WaitForHost(hostName)
    } else {
        PlannerGroupGate.JoinSharedTrip(hostName)
    }
}

/**
 * Owns the signed-in user's group: finding, creating, joining and leaving it, following it
 * live, sharing or starting the group trip, and reporting when the user finishes that trip
 * (the server ends the group once everyone has).
 *
 * @param repository Server access for groups.
 * @param tripsStore The app's trip store; group trips start and link here.
 */
internal class TogetherViewModel(
    private val repository: GroupRepository,
    private val tripsStore: TripsStore,
) : ViewModel() {
    private val mutableState = MutableStateFlow(TogetherUiState())
    val state: StateFlow<TogetherUiState> = mutableState.asStateFlow()
    private var following: Job? = null
    private var finishing = false
    /** The group trip this user was last seen on, so cancelling it without saving counts as finishing. */
    private var onSharedTrip: GroupTripId? = null
    /** The group trip whose finish the server has recorded. */
    private var reportedFinish: GroupTripId? = null

    init {
        reload()
    }

    /** Looks for the user's open group again, for example after a failed first load. */
    fun reload() {
        viewModelScope.launch {
            mutableState.update { it.copy(loading = true, loadFailed = false) }
            var failed = true
            val group = attempt { repository.currentGroup().also { failed = false } }
            mutableState.update { it.copy(loading = false, loadFailed = failed) }
            group?.let(::follow)
        }
    }

    /** Creates a group hosted by the user. */
    fun create() = runAction { follow(repository.createGroup()) }

    /** Shows or hides the join-by-code field. */
    fun toggleJoinForm() = mutableState.update { it.copy(joinFormOpen = !it.joinFormOpen, codeInput = "") }

    /**
     * @param text Code as typed; spaces are dropped, letters upper-cased, and it is capped at
     * [GroupJoinCode.LENGTH] characters.
     */
    fun onCodeChange(text: String) = mutableState.update {
        it.copy(codeInput = text.filterNot(Char::isWhitespace).uppercase().take(GroupJoinCode.LENGTH))
    }

    /** Joins the group whose code was typed. Does nothing until the code is valid. */
    fun join() {
        val code = GroupJoinCode.parseOrNull(mutableState.value.codeInput) ?: return
        runAction {
            val group = repository.joinGroup(code)
            mutableState.update { it.copy(joinFormOpen = false, codeInput = "") }
            follow(group)
        }
    }

    /** Leaves the group. When the host leaves, the group ends for everyone. */
    fun leave() {
        val group = mutableState.value.group ?: return
        runAction {
            // Stop first, so the host's own leave isn't reported back as "the host left".
            stopFollowing()
            try {
                repository.leaveGroup(group.id)
            } catch (failure: Exception) {
                if (failure !is CancellationException) follow(group)
                throw failure
            }
            mutableState.update { it.copy(group = null, connection = GroupConnection.Live) }
        }
    }

    /**
     * Shares the host's active trip with the group and links it to the shared trip.
     *
     * @param trip The host's active trip.
     */
    fun shareActiveTrip(trip: Trip) {
        val group = mutableState.value.group ?: return
        runAction {
            val sharedId = repository.shareTrip(group.id, trip)
            // The server already counts the host as a participant, even if the local trip ended while
            // the request was on its way (PR #122 review). Remember it either way, so that ending is
            // reported and the group doesn't wait for a host who has finished.
            onSharedTrip = sharedId
            val linked = tripsStore.attachGroupTrip(trip.id, sharedId)
            if (linked != TripActionResult.Applied) {
                mutableState.update {
                    it.copy(message = "Shared, but your trip ended before it could be linked. It's saved as a solo trip.")
                }
            }
            mutableState.update { state ->
                state.copy(group = state.group?.copy(currentTripId = sharedId))
            }
            onTripsChanged()
        }
    }

    /** Starts the user's own copy of the group's current trip. */
    fun startGroupTrip() {
        val sharedId = mutableState.value.group?.currentTripId ?: return
        runAction {
            val trip = repository.startGroupTrip(sharedId)
            when (val result = tripsStore.start(trip)) {
                TripActionResult.Applied -> {
                    onSharedTrip = sharedId
                    mutableState.update { it.copy(openTrip = trip) }
                }
                is TripActionResult.InvalidInput -> mutableState.update { it.copy(message = result.message) }
                else -> mutableState.update { it.copy(message = "Finish your current trip before starting the group trip.") }
            }
        }
    }

    /**
     * Tells the server when the user has finished (completed or cancelled) their copy of the
     * group's current trip; the server ends the group once everyone has. Call whenever the
     * user's trips change. It also runs on every group update, so a finish made offline is
     * reported when the app next reaches the server.
     */
    fun onTripsChanged() {
        val group = mutableState.value.group ?: return
        val sharedId = group.currentTripId ?: return
        val trips = tripsStore.snapshot()
        if (trips.activeTrip?.trip?.groupTripId == sharedId) {
            onSharedTrip = sharedId
            return
        }
        val finished = onSharedTrip == sharedId ||
            (trips.completedTrips + trips.cancelledTrips).any { it.groupTripId == sharedId }
        if (!finished || finishing || reportedFinish == sharedId) return
        finishing = true
        viewModelScope.launch {
            try {
                attempt {
                    repository.finishGroupTrip(sharedId)
                    reportedFinish = sharedId
                    mutableState.update { it.copy(finishedTripId = sharedId) }
                }
            } finally {
                finishing = false
            }
        }
    }

    /** Call after the screen has opened [TogetherUiState.openTrip]. */
    fun onTripOpened() = mutableState.update { it.copy(openTrip = null) }

    /** Call after [TogetherUiState.message] has been shown. */
    fun dismissMessage() = mutableState.update { it.copy(message = null) }

    private fun follow(group: Group) {
        stopFollowing()
        mutableState.update { it.copy(group = group, connection = GroupConnection.Live) }
        following = viewModelScope.launch {
            repository.observeGroup(group.id).collect { sync ->
                when (sync) {
                    is GroupSync.Live -> {
                        mutableState.update { it.copy(group = sync.group, connection = GroupConnection.Live) }
                        onTripsChanged()
                    }
                    GroupSync.Reconnecting -> mutableState.update { it.copy(connection = GroupConnection.Reconnecting) }
                    // Trips already started keep going; only the group is gone.
                    GroupSync.Closed -> endGroup(GROUP_ENDED_MESSAGE)
                    GroupSync.TripDone -> endGroup(GROUP_TRIP_DONE_MESSAGE)
                }
            }
        }
        onTripsChanged()
    }

    /** Clears the group and stops following it, then shows why it ended. */
    private fun endGroup(message: String) {
        stopFollowing()
        mutableState.update { it.copy(group = null, connection = GroupConnection.Live, message = message) }
    }

    private fun stopFollowing() {
        following?.cancel()
        following = null
    }

    /** Runs one user action at a time; duplicate taps while busy are ignored. */
    private fun runAction(action: suspend () -> Unit) {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try {
                attempt { action() }
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    /** Runs a server call, showing its failure message instead of throwing. */
    private suspend fun <T> attempt(call: suspend () -> T): T? = try {
        call()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: GroupFailure) {
        mutableState.update { it.copy(message = failure.message) }
        // The server knows a group this screen doesn't show (for example after a failed
        // first load), so look for it again instead of leaving the user stuck outside it.
        if (failure is GroupFailure.AlreadyInGroup) reload()
        null
    } catch (_: Exception) {
        mutableState.update { it.copy(message = GroupFailure.Unexpected().message) }
        null
    }

    internal companion object {
        const val GROUP_ENDED_MESSAGE = "The host left, so the group has ended. Your trip continues."
        const val GROUP_TRIP_DONE_MESSAGE =
            "Everyone finished the group trip, so the group has ended. Your trip is in your History."
    }
}
