package com.example.rnd_transit_mtl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rnd_transit_mtl.ViewModels.together.GroupLocationFeed
import com.example.rnd_transit_mtl.ViewModels.together.GroupLocationsViewModel
import com.example.rnd_transit_mtl.ViewModels.together.TogetherViewModel
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.group.GroupRepository
import com.example.rnd_transit_mtl.data.trips.AchievementRepository
import com.example.rnd_transit_mtl.data.trips.CloudTrips
import com.example.rnd_transit_mtl.data.trips.GuestTripTransfers
import com.example.rnd_transit_mtl.data.trips.ProfileAchievementCache
import com.example.rnd_transit_mtl.data.trips.WildModeAchievement
import com.example.rnd_transit_mtl.data.trips.tryCloudAction
import com.example.rnd_transit_mtl.state.debug.DebugModeState
import com.example.rnd_transit_mtl.state.trip.TripsStore
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import rnd_transit_mtl.shared.generated.resources.*

/** The account owns both group models. Disposing it stops the live subscriptions together. */
internal class SessionGroups(
    val together: TogetherViewModel?,
    val locations: GroupLocationsViewModel?,
)

@Composable
internal fun rememberSessionGroups(
    accountGroups: GroupRepository?,
    tripsStore: TripsStore,
    debugMode: DebugModeState,
): SessionGroups {
    // One group state per account, shared by the Together tab and the planner.
    // Its store is cleared when the account changes, which stops live updates.
    val groupStateOwner = remember(accountGroups, tripsStore) {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(groupStateOwner) {
        onDispose { groupStateOwner.viewModelStore.clear() }
    }
    val togetherViewModel = accountGroups?.let { repository ->
        viewModel(viewModelStoreOwner = groupStateOwner) { TogetherViewModel(repository, tripsStore) }
    }
    // Live member positions on the group trip (#90), in the same per-account store.
    val groupLocations = accountGroups?.let { repository ->
        viewModel(viewModelStoreOwner = groupStateOwner) { GroupLocationsViewModel(repository, tripsStore) }
    }
    GroupLocationFeed(groupLocations, togetherViewModel, tripsStore, debugMode)
    // Each finished group trip is reported; the group ends once everyone has finished.
    LaunchedEffect(togetherViewModel, tripsStore) {
        val viewModel = togetherViewModel ?: return@LaunchedEffect
        snapshotFlow {
            val trips = tripsStore.state.value
            listOf(trips.activeTrip?.trip?.id, trips.activeTrip?.trip?.groupTripId) +
                trips.completedTrips.map { it.id } + trips.cancelledTrips.map { it.id }
        }.collect { viewModel.onTripsChanged() }
    }
    return SessionGroups(togetherViewModel, groupLocations)
}

/** Retry the same completion until the server acknowledges it or the account changes. */
@Composable
internal fun WildAwardSync(
    owner: String?,
    achievementRepository: AchievementRepository?,
    wildAchievement: WildModeAchievement,
    achievementCache: ProfileAchievementCache?,
) {
    val wildAwardPending = wildAchievement.needsSync
    LaunchedEffect(owner, achievementRepository, wildAwardPending, achievementCache) {
        if (owner == null || achievementRepository == null || !wildAwardPending) return@LaunchedEffect
        val sourceId = wildAchievement.completionSourceInSession?.value
        var retryDelay = 2_000L
        while (!tryCloudAction {
            if (achievementCache == null) {
                achievementRepository.recordWildModeCompletion(owner, sourceId)
            } else {
                achievementCache.recordProgress(sourceId) {
                    achievementRepository.recordWildModeCompletion(owner, sourceId)
                }
            }
        }) {
            delay(retryDelay)
            retryDelay = (retryDelay * 2).coerceAtMost(30_000L)
        }
        wildAchievement.acknowledgeSync()
    }
}

/** Transfer receipts are acknowledged individually so a retry can resume after a partial import. */
@Composable
internal fun GuestTransferEffect(
    signedIn: AccountSession.SignedIn?,
    cloudTrips: CloudTrips?,
    guestTransfers: GuestTripTransfers?,
    guestStore: TripsStore,
    transferRetry: Int,
    onStatus: (StringResource?) -> Unit,
) {
    LaunchedEffect(signedIn, cloudTrips, transferRetry) {
        if (signedIn == null || guestTransfers == null || cloudTrips == null) return@LaunchedEffect
        var retryDelay = 2_000L
        while (true) {
            val transferred = tryCloudAction {
                val pending = guestTransfers.forAccount(signedIn, guestStore)
                if (pending.isNotEmpty()) onStatus(Res.string.app_transferring)
                for (transfer in pending) {
                    cloudTrips.importGuestTrips(transfer)
                    guestTransfers.acknowledge(transfer)
                }
            }
            if (transferred) {
                onStatus(null)
                break
            }
            onStatus(Res.string.app_transfer_retry)
            delay(retryDelay)
            retryDelay = (retryDelay * 2).coerceAtMost(30_000L)
        }
    }
}
