package com.example.rnd_transit_mtl.ViewModels.together

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rnd_transit_mtl.data.group.GroupRepository
import com.example.rnd_transit_mtl.data.group.LocationSync
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.group.Group
import com.example.rnd_transit_mtl.model.group.MemberLocation
import com.example.rnd_transit_mtl.model.group.SentLocation
import com.example.rnd_transit_mtl.model.group.shouldSendLocation
import com.example.rnd_transit_mtl.model.ids.GroupId
import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.state.trip.TripsStore
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Whether the user's position is going to the group. */
enum class SharingStatus {
    /** Not on the group trip, so nothing is shared. */
    Off,

    /** On the group trip and sharing. */
    Sharing,

    /** On the group trip, but the user chose Stop sharing. */
    Stopped,

    /** On the group trip, but the last send failed; the next reading retries. */
    Unavailable,
}

/**
 * Live location state for the active group trip.
 *
 * @property sharing Whether the user's own position is going to the group.
 * @property locations Every shared position in the group, including the user's own.
 * @property reconnecting True while live updates are down and positions may be out of date.
 */
internal data class GroupLocationsUiState(
    val sharing: SharingStatus = SharingStatus.Off,
    val locations: List<MemberLocation> = emptyList(),
    val reconnecting: Boolean = false,
)

/**
 * Shares the user's position with their group while they are on the group trip (decisions
 * 90.Q2–Q3) and follows everyone else's. Account-scoped, next to [TogetherViewModel]; App
 * feeds it the group, trip changes and position readings, so nothing is sent from composition.
 *
 * @param repository Server access for groups.
 * @param tripsStore The app's trip store, to know whether the user is on the group trip.
 * @param now Device time in epoch milliseconds, for throttling.
 */
internal class GroupLocationsViewModel(
    private val repository: GroupRepository,
    private val tripsStore: TripsStore,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {
    private val mutableState = MutableStateFlow(GroupLocationsUiState())
    val state: StateFlow<GroupLocationsUiState> = mutableState.asStateFlow()

    private var group: Group? = null
    /** The group trip the user is on, or null. */
    private var onTrip: GroupTripId? = null
    /** The group trip for which the user chose Stop sharing. */
    private var stoppedFor: GroupTripId? = null
    private var lastSent: SentLocation? = null
    private var sending = false
    private var following: Job? = null

    /**
     * @param group The user's open group, or null once there is none.
     */
    fun onGroupChanged(group: Group?) {
        this.group = group
        refresh()
    }

    /** Call whenever the user's active trip changes. */
    fun onTripsChanged() = refresh()

    /**
     * A new reading of the user's position. Sent only while on the group trip and sharing,
     * and throttled by [shouldSendLocation].
     *
     * @param point Where the user is.
     * @param accuracyMeters GPS accuracy radius in metres, when known.
     * @param simulated True when the position comes from trip simulation.
     */
    fun onPosition(point: GeoPoint, accuracyMeters: Double?, simulated: Boolean) {
        val groupId = group?.id ?: return
        if (onTrip == null || stoppedFor == onTrip || sending) return
        val time = now()
        if (!shouldSendLocation(lastSent, point, time)) return
        // Throttle failures too, so an outage doesn't turn into a request per reading.
        lastSent = SentLocation(point, time)
        sending = true
        val trip = onTrip
        viewModelScope.launch {
            val status = try {
                repository.shareLocation(groupId, point, accuracyMeters, simulated)
                SharingStatus.Sharing
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                SharingStatus.Unavailable
            } finally {
                sending = false
            }
            if (stoppedFor == trip) {
                // The user stopped while this send was on its way, and it may have landed after
                // the stop's delete: delete again so the position doesn't come back.
                deleteSharedLocation(groupId)
            } else if (onTrip != null) {
                mutableState.update { it.copy(sharing = status) }
            }
        }
    }

    /** Stop sharing: the server deletes the user's position, and nothing more is sent this trip. */
    fun stopSharing() {
        val trip = onTrip ?: return
        val groupId = group?.id ?: return
        stoppedFor = trip
        mutableState.update { it.copy(sharing = SharingStatus.Stopped) }
        viewModelScope.launch { deleteSharedLocation(groupId) }
    }

    /** Best effort: if it fails, the old position simply turns stale for the others. */
    private suspend fun deleteSharedLocation(groupId: GroupId) {
        try {
            repository.stopSharingLocation(groupId)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
        }
    }

    /** Share again after Stop sharing; the next reading is sent at once. */
    fun resumeSharing() {
        if (onTrip == null) return
        stoppedFor = null
        lastSent = null
        mutableState.update { it.copy(sharing = SharingStatus.Sharing) }
    }

    /** Starts or ends sharing and following as the user joins or leaves the group trip. */
    private fun refresh() {
        val current = group
        val sharedId = current?.currentTripId
        val activeTrip = tripsStore.snapshot().activeTrip?.trip
        val nowOn = sharedId?.takeIf { activeTrip?.groupTripId == it }
        if (nowOn == onTrip) return
        onTrip = nowOn
        lastSent = null
        following?.cancel()
        following = null
        if (nowOn == null || current == null) {
            // The server deletes the position when the user finishes, leaves, or the group ends.
            mutableState.value = GroupLocationsUiState()
            return
        }
        val status = if (stoppedFor == nowOn) SharingStatus.Stopped else SharingStatus.Sharing
        mutableState.value = GroupLocationsUiState(sharing = status)
        following = viewModelScope.launch {
            repository.observeLocations(current.id).collect { sync ->
                when (sync) {
                    is LocationSync.Live -> mutableState.update { it.copy(locations = sync.locations, reconnecting = false) }
                    LocationSync.Reconnecting -> mutableState.update { it.copy(reconnecting = true) }
                }
            }
        }
    }
}

/**
 * Whether the user's real position must keep going to the group with the app in the
 * background: while sharing (or retrying) on the group trip, and not when it comes from trip
 * simulation, which needs no GPS.
 *
 * @param state Current location state.
 * @param simulationEnabled Whether trip simulation is on.
 */
internal fun needsBackgroundTracking(state: GroupLocationsUiState, simulationEnabled: Boolean): Boolean =
    !simulationEnabled && (state.sharing == SharingStatus.Sharing || state.sharing == SharingStatus.Unavailable)

/**
 * The signed-in user's live group locations, created once per account by App. Null for
 * guests and before sign-in.
 */
internal val LocalGroupLocations = staticCompositionLocalOf<GroupLocationsViewModel?> { null }
