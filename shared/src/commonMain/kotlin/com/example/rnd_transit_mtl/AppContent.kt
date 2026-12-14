package com.example.rnd_transit_mtl

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.example.rnd_transit_mtl.View.authentication.AuthScreen
import com.example.rnd_transit_mtl.View.compass.AutomaticCompassExchange
import com.example.rnd_transit_mtl.View.compass.BrowserCompassPermissionButton
import com.example.rnd_transit_mtl.View.compass.CompassShakePreference
import com.example.rnd_transit_mtl.View.landing.WebEntryHeader
import com.example.rnd_transit_mtl.View.landing.WebLandingPage
import com.example.rnd_transit_mtl.View.profile.AchievementUnlockOverlay
import com.example.rnd_transit_mtl.View.profile.AchievementUnlockQueue
import com.example.rnd_transit_mtl.View.profile.requiredProfileBadges
import com.example.rnd_transit_mtl.ViewModels.authentication.AuthViewModel
import com.example.rnd_transit_mtl.data.authentication.AuthRepository
import com.example.rnd_transit_mtl.data.trips.AchievementRepository
import com.example.rnd_transit_mtl.data.trips.LocalCloudTrips
import com.example.rnd_transit_mtl.data.trips.LocalProfileAchievementCache
import com.example.rnd_transit_mtl.data.trips.LocalWildModeAchievement
import com.example.rnd_transit_mtl.data.trips.TripRepository
import com.example.rnd_transit_mtl.data.trips.tryCloudAction
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.layout.MainLayout
import com.example.rnd_transit_mtl.layout.aboveNavigationBar
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.navigation.Router
import com.example.rnd_transit_mtl.state.trip.LocalActiveTripSessionStorage
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.SessionTripsStores
import com.example.rnd_transit_mtl.state.trip.TripsStore
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalSharedTransitMapHost
import com.example.rnd_transit_mtl.ui.language.stringResource
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import rnd_transit_mtl.shared.generated.resources.*

/** Visible only after account restoration and navigation ownership agree. */
@Composable
internal fun BoxScope.AppContent(
    owner: String?,
    identity: String,
    sessionStores: SessionTripsStores,
    tripRepository: ((UserId) -> TripRepository)?,
    achievementRepository: AchievementRepository?,
    achievements: AchievementUnlockQueue,
    backStack: NavBackStack<NavKey>,
    transportData: TransportData?,
    loadingError: Boolean,
    compassShake: CompassShakePreference,
    transferStatus: StringResource?,
    retryTransfer: () -> Unit,
    reduceMotion: Boolean,
    onAchievementResult: ((String?) -> Unit)?,
    onHistoryResult: ((String?) -> Unit)?,
    onCompassTripHeading: ((Double?) -> Unit)?,
) {
    val tripsStore = LocalTripsStore.current
    val cloudTrips = LocalCloudTrips.current
    val activeTripStorage = LocalActiveTripSessionStorage.current
    val achievementCache = LocalProfileAchievementCache.current
    val wildAchievement = requireNotNull(LocalWildModeAchievement.current)
    if (onAchievementResult != null) {
        AchievementShare(
            guest = owner == null,
            progress = tripsStore.state.value.guestAchievements,
            wild = wildAchievement.earned,
            repository = remember(owner) { owner?.let { tripRepository?.invoke(UserId(it)) } },
            achievements = achievementRepository,
            respond = onAchievementResult,
        )
    }
    if (onHistoryResult != null) {
        HistoryShare(store = tripsStore, cloud = cloudTrips, respond = onHistoryResult)
    }
    var exchangeConfirmed by rememberSaveable { mutableStateOf(false) }
    var failedHandoffTrip by remember(tripsStore) { mutableStateOf<TripId?>(null) }
    CompassHandoff(
        onCompassTripHeading, exchangeConfirmed, failedHandoffTrip, tripsStore,
        onConfirmed = { exchangeConfirmed = true },
        persist = { active -> activeTripStorage != null &&
            sessionStores.persistHandoffTrip(identity, active, activeTripStorage) },
        onFailure = { failedHandoffTrip = it },
    )
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lifecycleState by lifecycle.currentStateAsState()
    val foreground = lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    LaunchedEffect(achievementCache, achievementCache?.revision, foreground) {
        if (achievementCache == null || !foreground) return@LaunchedEffect
        var retryDelay = 2_000L
        while (!tryCloudAction { achievementCache.refreshIfNeeded(requiredProfileBadges) }) {
            delay(retryDelay)
            retryDelay = (retryDelay * 2).coerceAtMost(30_000L)
        }
    }
    MainLayout(contentHandlesBarPadding = true) {
        Box(Modifier.fillMaxSize()) {
            Router(
                backStack = backStack,
                transportTypes = transportData?.types,
                transportRoutes = transportData?.routes,
                loadingError = loadingError,
                shakeToOpenCompass = compassShake.enabled,
                onShakeToOpenCompassChange = compassShake::updateEnabled,
                requestRandomCompassTrip = onCompassTripHeading != null && exchangeConfirmed &&
                    failedHandoffTrip == null,
            )

            SaveStatus(transferStatus, retryTransfer, failedHandoffTrip) { failedHandoffTrip = null }
        }
    }
    if (onCompassTripHeading != null && exchangeConfirmed) {
        Box(Modifier.align(Alignment.TopCenter)) {
            BrowserCompassPermissionButton(visible = true)
        }
    }
    AchievementUnlockOverlay(
        queue = achievements,
        stats = achievementCache?.rows.orEmpty(),
        foreground = foreground,
        reduceMotion = reduceMotion,
        modifier = Modifier.zIndex(3f),
    )
}

/** Return a heading only after the receiving app can reopen the active trip. */
@Composable
private fun CompassHandoff(
    onCompassTripHeading: ((Double?) -> Unit)?,
    exchangeConfirmed: Boolean,
    failedHandoffTrip: TripId?,
    tripsStore: TripsStore,
    onConfirmed: () -> Unit,
    persist: (com.example.rnd_transit_mtl.state.trip.ActiveTripState) -> Boolean,
    onFailure: (TripId) -> Unit,
) {
    if (onCompassTripHeading != null && !exchangeConfirmed) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { onCompassTripHeading(null) },
            title = { Text(stringResource(Res.string.compassremote_title)) },
            text = {
                Text(stringResource(if (tripsStore.activeTrip == null) {
                    Res.string.compassremote_start_trip
                } else {
                    Res.string.compassremote_keep_trip
                }))
            },
            confirmButton = {
                TextButton(onClick = onConfirmed) { Text(stringResource(Res.string.action_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { onCompassTripHeading(null) }) { Text(stringResource(Res.string.action_cancel)) }
            },
        )
    }
    if (onCompassTripHeading != null && exchangeConfirmed && failedHandoffTrip == null) {
        AutomaticCompassExchange(tripsStore) { heading ->
            val active = tripsStore.state.value.activeTrip
            if (active == null) {
                onCompassTripHeading(null)
            } else if (persist(active)) {
                onCompassTripHeading(heading)
            } else {
                onFailure(active.trip.id)
            }
        }
    }
}

/** A failed handoff takes precedence over import and background sync notices. */
@Composable
private fun BoxScope.SaveStatus(
    transferStatus: StringResource?,
    retryTransfer: () -> Unit,
    failedHandoffTrip: TripId?,
    retryHandoff: () -> Unit,
) {
    val tripsStore = LocalTripsStore.current
    val cloudTrips = LocalCloudTrips.current
    val pending =
        tripsStore.state.value.pendingFinalTripIds

    var retry by remember {
        mutableStateOf(0)
    }
    var saveFailed by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(cloudTrips, pending, retry) {
        if (
            cloudTrips != null &&
            pending.isNotEmpty()
        ) {
            saveFailed = false
            saveFailed = !tryCloudAction {
                cloudTrips.flushFinalTrips()
            }
        }
    }

    // Save status must not reserve a strip below the shared header.
    val guestStatus = transferStatus
    if (failedHandoffTrip != null && failedHandoffTrip == tripsStore.activeTrip?.id) {
        Snackbar(
            modifier = Modifier.align(Alignment.BottomCenter).aboveNavigationBar().padding(12.dp),
            action = {
                TextButton(onClick = {
                    if (failedHandoffTrip == tripsStore.activeTrip?.id) retryHandoff()
                }) { Text(stringResource(Res.string.action_retry)) }
            },
        ) {
            Text(stringResource(Res.string.compassremote_save_failed))
        }
    } else if (guestStatus != null) {
        Snackbar(
            modifier = Modifier.align(Alignment.BottomCenter).aboveNavigationBar().padding(12.dp),
            action = {
                TextButton(onClick = retryTransfer) { Text(stringResource(Res.string.action_retry)) }
            }
        ) {
            Text(stringResource(guestStatus))
        }
    } else if (cloudTrips != null && pending.isNotEmpty() && saveFailed) {
        Snackbar(
            modifier = Modifier.align(Alignment.BottomCenter).aboveNavigationBar().padding(12.dp),
            action = {
                TextButton(onClick = { retry++ }) { Text(stringResource(Res.string.action_retry)) }
            }
        ) {
            Text(stringResource(Res.string.app_sync_failed))
        }
    }
}

/** Hosts the parked shared map alongside the session-restoring indicator or authentication screen. */
@Composable
internal fun AppSessionGate(
    isRestoring: Boolean,
    showAccountScreen: Boolean,
    authRepository: AuthRepository,
    onContinueAsGuest: () -> Unit,
) {
    val mapHost = LocalSharedTransitMapHost.current
    Box(Modifier.fillMaxSize()) {
        mapHost?.invoke(Modifier.matchParentSize(), false)
        when {
            isRestoring -> CircularProgressIndicator()
            showAccountScreen -> {
                val authViewModel = viewModel { AuthViewModel(authRepository) }
                if (LocalBrowserLayout.current) {
                    var showLogin by rememberSaveable { mutableStateOf(false) }
                    if (showLogin) {
                        val authState by authViewModel.state.collectAsStateWithLifecycle()
                        Column(Modifier.fillMaxSize()) {
                            WebEntryHeader(stringResource(Res.string.nav_back), onAction = { showLogin = false }, enabled = !authState.submitting)
                            Box(Modifier.fillMaxWidth().weight(1f)) {
                                AuthScreen(authViewModel, onContinueAsGuest = onContinueAsGuest)
                            }
                        }
                    } else {
                        WebLandingPage(onSignIn = { showLogin = true }, onContinueAsGuest = onContinueAsGuest)
                    }
                } else MainLayout(showTopBar = false) {
                    AuthScreen(authViewModel, onContinueAsGuest = onContinueAsGuest)
                }
            }
            else -> Unit
        }
    }
}
