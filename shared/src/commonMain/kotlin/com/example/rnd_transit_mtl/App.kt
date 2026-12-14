/*
 * Main author(s): Artiom (49%), Jimmy (34%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (OTP routing #75; live group trips #122; compass #118), ~19% of the lines
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.data.preferences.applyAccountPreferences
import com.example.rnd_transit_mtl.data.preferences.LocalPendingPreferences
import com.example.rnd_transit_mtl.data.preferences.PendingPreferences
import com.example.rnd_transit_mtl.data.supabase.SupabaseBackend
import com.example.rnd_transit_mtl.data.trips.AchievementRepository
import com.example.rnd_transit_mtl.data.trips.FIRST_WILD_MODE_BADGE
import com.example.rnd_transit_mtl.data.trips.LocalProfileAchievementCache
import com.example.rnd_transit_mtl.data.trips.LocalWildModeAchievement
import com.example.rnd_transit_mtl.data.trips.ProfileAchievementCache
import com.example.rnd_transit_mtl.data.trips.SupabaseAchievementRepository
import com.example.rnd_transit_mtl.data.trips.WildModeAchievement
import com.example.rnd_transit_mtl.View.landing.WebLandingPage
import com.example.rnd_transit_mtl.View.landing.WebEntryHeader
import com.example.rnd_transit_mtl.View.profile.AchievementUnlockOverlay
import com.example.rnd_transit_mtl.View.profile.AchievementUnlockQueue
import com.example.rnd_transit_mtl.View.profile.LocalAchievementPreviewQueue
import com.example.rnd_transit_mtl.View.profile.requiredProfileBadges
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.LifecycleStartEffect
import com.example.rnd_transit_mtl.View.compass.AutomaticCompassExchange
import com.example.rnd_transit_mtl.View.compass.BrowserCompassPermissionButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rnd_transit_mtl.ViewModels.together.GroupLocationFeed
import com.example.rnd_transit_mtl.ViewModels.together.GroupLocationsViewModel
import com.example.rnd_transit_mtl.ViewModels.together.LocalGroupLocations
import com.example.rnd_transit_mtl.ViewModels.together.LocalTogetherViewModel
import com.example.rnd_transit_mtl.ViewModels.together.TogetherViewModel
import androidx.navigation3.runtime.rememberNavBackStack
import com.example.rnd_transit_mtl.View.authentication.AuthScreen
import com.example.rnd_transit_mtl.ViewModels.authentication.AuthViewModel
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.authentication.AuthRepository
import com.example.rnd_transit_mtl.data.authentication.LocalAccountSession
import com.example.rnd_transit_mtl.data.authentication.LocalAuthRepository
import com.example.rnd_transit_mtl.data.authentication.SupabaseAuthRepository
import com.example.rnd_transit_mtl.data.fake.FakeTransportRouteRepository
import com.example.rnd_transit_mtl.data.fake.FakeTransportTypeRepository
import com.example.rnd_transit_mtl.data.generation.LocalBackendTripGenerator
import com.example.rnd_transit_mtl.data.generation.rememberBackendTripGenerator
import com.example.rnd_transit_mtl.data.trips.CloudTrips
import com.example.rnd_transit_mtl.data.trips.FinalTripOutbox
import com.example.rnd_transit_mtl.data.trips.GuestTripTransfers
import com.example.rnd_transit_mtl.data.trips.LocalCloudTrips
import com.example.rnd_transit_mtl.data.trips.SupabaseTripRepository
import com.example.rnd_transit_mtl.data.trips.TripHistoryCache
import com.example.rnd_transit_mtl.data.trips.TripRepository
import com.example.rnd_transit_mtl.data.group.GroupRepository
import com.example.rnd_transit_mtl.data.group.LocalGroupRepository
import com.example.rnd_transit_mtl.data.group.SupabaseGroupRepository
import com.example.rnd_transit_mtl.data.trips.tryCloudAction
import com.example.rnd_transit_mtl.layout.MainLayout
import com.example.rnd_transit_mtl.layout.aboveNavigationBar
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.transport.TransportRoute
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.View.compass.CompassShakePreference
import com.example.rnd_transit_mtl.View.compass.CompassSoundPreference
import com.example.rnd_transit_mtl.View.compass.CompassTripFeedback
import com.example.rnd_transit_mtl.View.compass.LocalCompassSound
import com.example.rnd_transit_mtl.View.compass.LocalCompassSoundPreference
import com.example.rnd_transit_mtl.View.compass.LocalCompassTripFeedback
import com.example.rnd_transit_mtl.View.compass.rememberCompassSound
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.LocalTripNavigation
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.Navigator
import com.example.rnd_transit_mtl.navigation.Router
import com.example.rnd_transit_mtl.navigation.TripNavigation
import com.example.rnd_transit_mtl.navigation.backStackConfig
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.LocalActiveTripSessionStorage
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.state.debug.DebugModeState
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.state.trip.SessionTripsStores
import com.example.rnd_transit_mtl.state.user.LocalNicknameSession
import com.example.rnd_transit_mtl.state.user.appNicknameSession
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalSharedTransitMapHost
import com.example.rnd_transit_mtl.ui.language.ProvideAppLanguage
import com.example.rnd_transit_mtl.ui.language.LanguagePreference
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.example.rnd_transit_mtl.ui.global_ui_ellements.debug.DebugModeDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import com.example.rnd_transit_mtl.data.accounts.AccountRepository
import com.example.rnd_transit_mtl.data.accounts.LocalAccountRepository
import com.example.rnd_transit_mtl.state.refresh.rememberInactivityRefresh
import com.example.rnd_transit_mtl.ui.global_ui_ellements.refresh.InactivityRefreshFeedback
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import com.example.rnd_transit_mtl.ui.units.DistanceUnitPreference
import com.example.rnd_transit_mtl.data.preferences.LocalPaceSpeeds
import com.example.rnd_transit_mtl.data.preferences.PaceSpeedPreference
import com.example.rnd_transit_mtl.ui.units.ProvideDistanceUnit

private data class TransportData(
    val types: List<TransportType>,
    val routes: List<TransportRoute>
)

/**
 * Restores the account session and scopes navigation and trip data to the active identity.
 *
 * TripNavigation is recreated from those restored objects. Its temporary
 * callbacks are not part of saved state.
 *
 * MainLayout remains outside NavDisplay's destination transitions.
 */
@Composable
fun App(
    generationEndpoint: String? = null,
    generationRequiresAuth: Boolean = true,
    achievementPreviewsEnabled: Boolean = false,
    reduceMotion: Boolean = false,
    onAchievementResult: ((String?) -> Unit)? = null,
    onHistoryResult: ((String?) -> Unit)? = null,
    onCompassTripHeading: ((Double?) -> Unit)? = null,
) {
    App(
        authRepository = remember { SupabaseAuthRepository() },
        generationEndpoint = generationEndpoint,
        tripRepository = { SupabaseTripRepository(it) },
        groupRepository = { SupabaseGroupRepository(it) },
        generationRequiresAuth = generationRequiresAuth,
        achievementRepository = remember { SupabaseAchievementRepository(SupabaseBackend.client) },
        achievementPreviewsEnabled = achievementPreviewsEnabled,
        onAchievementResult = onAchievementResult,
        onHistoryResult = onHistoryResult,
        reduceMotion = reduceMotion,
        onCompassTripHeading = onCompassTripHeading,
    )
}

@Composable
internal fun App(
    authRepository: AuthRepository,
    generationEndpoint: String? = null,
    tripRepository: ((UserId) -> TripRepository)? = null,
    groupRepository: ((UserId) -> GroupRepository)? = null,
    generationRequiresAuth: Boolean = true,
    achievementRepository: AchievementRepository? = null,
    achievementPreviewsEnabled: Boolean = false,
    reduceMotion: Boolean = false,
    onAchievementResult: ((String?) -> Unit)? = null,
    onHistoryResult: ((String?) -> Unit)? = null,
    onCompassTripHeading: ((Double?) -> Unit)? = null,
) {
    val backendGenerator = rememberBackendTripGenerator(generationEndpoint, generationRequiresAuth)
    val debugMode = rememberSaveable(saver = DebugModeState.Saver) { DebugModeState() }
    val compassShake = remember { CompassShakePreference() }
    // Built before any text is composed: it applies the saved language.
    val language = remember { LanguagePreference() }
    val distanceUnit = remember { DistanceUnitPreference() }
    val compassSound = remember { CompassSoundPreference() }
    val playCompassSound = if (compassSound.enabled) rememberCompassSound() else ({})

    var transportData by remember {
        mutableStateOf<TransportData?>(null)
    }
    var loadingError by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        try {
            transportData = TransportData(
                types = FakeTransportTypeRepository().getTransportTypes(),
                routes = FakeTransportRouteRepository().getTransportRoutes()
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            loadingError = true
        }
    }

    val accountSession = authRepository.session.collectAsStateWithLifecycle(
        initialValue = AccountSession.Restoring,
    )

    val outbox = remember(tripRepository != null) {
        tripRepository?.let { FinalTripOutbox() }
    }

    val sessionStores = rememberSaveable(
        saver = SessionTripsStores.Saver
    ) {
        SessionTripsStores()
    }

    val guestTransfers = remember(tripRepository != null) {
        tripRepository?.let { GuestTripTransfers() }
    }
    val activeTripStorage = LocalActiveTripSessionStorage.current
    val guestStore = remember(guestTransfers, sessionStores, activeTripStorage) {
        sessionStores.forIdentity("guest", activeTripStorage).also { guestTransfers?.restoreGuest(it) }
    }
    var continueAsGuest by rememberSaveable {
        mutableStateOf(guestStore.activeTrip != null)
    }
    LaunchedEffect(guestStore, activeTripStorage) {
        if (activeTripStorage != null) sessionStores.saveActiveTrip("guest", guestStore, activeTripStorage)
    }
    LaunchedEffect(guestTransfers, guestStore) {
        if (guestTransfers != null) {
            snapshotFlow {
                val snapshot = guestStore.state.value
                Triple(snapshot.completedTrips, snapshot.cancelledTrips, snapshot.guestAchievements)
            }.collect {
                guestTransfers.saveGuest(guestStore)
            }
        }
    }
    val signupAuth = remember(authRepository, guestTransfers, guestStore) {
        object : AuthRepository by authRepository {
            override suspend fun signUp(email: String, password: String): Boolean {
                if (guestTransfers == null) return authRepository.signUp(email, password)
                return guestTransfers.signUp(email, guestStore) { token ->
                    authRepository.signUp(email, password, token)
                }
            }
        }
    }

    var lastSignedIdentity by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val signedIdentity = (accountSession.value as? AccountSession.SignedIn)
        ?.let { "account:${it.userId}" }

    if (signedIdentity != null) {
        lastSignedIdentity = signedIdentity
    }

    LaunchedEffect(accountSession.value) {
        when (val session = accountSession.value) {
            is AccountSession.SignedIn -> {
                TripHistoryCache.clearInactive(session.userId)
                sessionStores.clearAccountStores(signedIdentity, activeTripStorage)
                continueAsGuest = false
//                val owner  = (accountSession.value as AccountSession.SignedIn).userId





            }

            AccountSession.Guest -> {
                TripHistoryCache.clearInactive()
                sessionStores.clearAccountStores(null, activeTripStorage)
                lastSignedIdentity = null
            }

            else -> Unit
        }
    }

    val identity = when {
        accountSession.value is AccountSession.SignedIn -> signedIdentity!!
        continueAsGuest -> "guest"
        accountSession.value == AccountSession.Guest -> "guest"
        else -> lastSignedIdentity ?: "guest"
    }

    var navigationOwner by rememberSaveable {
        mutableStateOf(identity)
    }

    ProvideAppLanguage(language) { ProvideDistanceUnit(distanceUnit) { RNDTransitTheme {
        key(identity) {
            val backStack = rememberNavBackStack(
                backStackConfig,
                MainScreenKey
            )
            val navigator = remember(backStack) {
                Navigator(backStack)
            }
            // Speeds, unit, language and unsynced preferences belong to this account (or the guest).
            // While the session is still being restored, the last values used on this device stay.
            val sessionKnown = accountSession.value != AccountSession.Restoring
            LaunchedEffect(identity, sessionKnown) {
                if (sessionKnown) {
                    distanceUnit.useOwner(identity)
                    language.useOwner(identity)
                }
            }
            val paceSpeeds = remember(identity) { PaceSpeedPreference(identity) }
            val pendingPreferences = remember(identity) { PendingPreferences(identity) }
            val tripsStore = remember(sessionStores, identity) {
                if (identity == "guest") guestStore else sessionStores.forIdentity(identity, activeTripStorage)
            }

            val owner = (accountSession.value as? AccountSession.SignedIn)
                ?.userId
            if (activeTripStorage != null) {
                LifecycleStartEffect(identity, tripsStore) {
                    sessionStores.recoverActiveTrip(identity, tripsStore, activeTripStorage)
                    onStopOrDispose {}
                }
            }
            LaunchedEffect(owner, tripsStore, activeTripStorage) {
                if (owner != null && activeTripStorage != null) {
                    sessionStores.saveActiveTrip(identity, tripsStore, activeTripStorage)
                }
            }
            val achievements = remember { AchievementUnlockQueue() }
            DisposableEffect(tripsStore, achievements) {
                tripsStore.onGuestAchievementsEarned = achievements::earned
                onDispose { tripsStore.onGuestAchievementsEarned = null }
            }
            val achievementCache = remember(achievements, achievementRepository) {
                achievementRepository?.let { ProfileAchievementCache(identity, it, onUnlocked = achievements::earned) }
            }
            val wildAchievement = remember(achievements) {
                WildModeAchievement(identity, onUnlocked = {
                    if (identity == "guest") achievements.earned(setOf(FIRST_WILD_MODE_BADGE))
                })
            }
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

            val historyCache = remember(owner, tripRepository) {
                if (owner == null || tripRepository == null) null else TripHistoryCache(owner) {
                    (accountSession.value as? AccountSession.SignedIn)?.userId == owner
                }
            }
            val cloudTrips = remember(owner, tripsStore, tripRepository, outbox, achievementCache, historyCache) {
                if (owner == null || tripRepository == null) {
                    null
                } else {
                    outbox?.bind(owner, tripsStore)
                    CloudTrips(
                        tripRepository(UserId(owner)),
                        tripsStore,
                        historyCache = historyCache,
                        achievementCache = achievementCache,
                    )
                }
            }

            val accountRepository = remember(owner, historyCache) {
                owner?.let { AccountRepository(UserId(it), onAccountDeleted = { historyCache?.clear() }) }
            }

            // Groups need an account; guests get none.
            val accountGroups = remember(owner, groupRepository) {
                owner?.let { groupRepository?.invoke(UserId(it)) }
            }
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
            var transferStatus by remember(owner) { mutableStateOf<StringResource?>(null) }
            var transferRetry by remember(owner) { mutableStateOf(0) }
            val signedIn = accountSession.value as? AccountSession.SignedIn
            LaunchedEffect(signedIn, cloudTrips, transferRetry) {
                if (signedIn == null || guestTransfers == null || cloudTrips == null) return@LaunchedEffect
                var retryDelay = 2_000L
                while (true) {
                    val transferred = tryCloudAction {
                        val pending = guestTransfers.forAccount(signedIn, guestStore)
                        if (pending.isNotEmpty()) transferStatus = Res.string.app_transferring
                        for (transfer in pending) {
                            cloudTrips.importGuestTrips(transfer)
                            guestTransfers.acknowledge(transfer)
                        }
                    }
                    if (transferred) {
                        transferStatus = null
                        break
                    }
                    transferStatus = Res.string.app_transfer_retry
                    delay(retryDelay)
                    retryDelay = (retryDelay * 2).coerceAtMost(30_000L)
                }
            }

            val inactivityRefresh = rememberInactivityRefresh(identity) {
                val catalogueOk = tryCloudAction {
                    val refreshed = TransportData(
                        FakeTransportTypeRepository().getTransportTypes(),
                        FakeTransportRouteRepository().getTransportRoutes(),
                    )
                    transportData = refreshed
                    loadingError = false
                }
                val accountOk = tryCloudAction { accountRepository?.refreshAccount() }
                val historyOk = tryCloudAction { cloudTrips?.refreshAfterIdle() }
                check(catalogueOk && accountOk && historyOk) { "App data refresh failed." }
            }

            LaunchedEffect(accountRepository) {
                try {
                    accountRepository?.ensureAccount()
                    // The account's unit, language and speeds replace this device's, once per
                    // sign-in so later refreshes don't undo unsaved changes. Preferences
                    // whose save failed on this device win until a save succeeds.
                    accountRepository?.loadedAccount?.value?.let { loaded ->
                        applyAccountPreferences(loaded.preferences, pendingPreferences, distanceUnit, language, paceSpeeds)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Offline or server error: the row is created on the next sign-in.
                }
            }

            val tripNavigation = remember(navigator, tripsStore) {
                TripNavigation(navigator, tripsStore)
            }

            LaunchedEffect(identity, backStack) {
                if (navigationOwner != identity) {
                    backStack.clear()
                    backStack.add(MainScreenKey)
                    navigationOwner = identity
                }
            }

            val feedbackTripId = tripsStore.activeTrip?.id ?: tripsStore.state.value.pendingReviewTripId
            val compassFeedback = remember(tripsStore, feedbackTripId) { feedbackTripId?.let(::CompassTripFeedback) }
            CompositionLocalProvider(
                LocalCompassSoundPreference provides compassSound,
                LocalPaceSpeeds provides paceSpeeds,
                LocalPendingPreferences provides pendingPreferences.takeIf { identity != "guest" },
                LocalCompassSound provides playCompassSound,
                LocalCompassTripFeedback provides compassFeedback,
                LocalDebugModeState provides debugMode,
                LocalBackendTripGenerator provides backendGenerator,
                LocalNavigator provides navigator,
                LocalTripsStore provides tripsStore,
                LocalCloudTrips provides cloudTrips,
                LocalProfileAchievementCache provides achievementCache,
                LocalAchievementPreviewQueue provides achievements.takeIf { achievementPreviewsEnabled },
                LocalWildModeAchievement provides wildAchievement,
                LocalTripNavigation provides tripNavigation,
                LocalNicknameSession provides appNicknameSession,
                LocalAuthRepository provides signupAuth,
                LocalAccountSession provides accountSession.value,
                LocalAccountRepository provides accountRepository,
                LocalTogetherViewModel provides togetherViewModel,
                LocalGroupLocations provides groupLocations,
                LocalGroupRepository provides accountGroups,
            ) {
                Box(Modifier.fillMaxSize()) {
                val showAccountScreen =
                    accountSession.value !is AccountSession.SignedIn &&
                        !continueAsGuest && tripsStore.activeTrip == null

                if (
                    accountSession.value == AccountSession.Restoring ||
                    showAccountScreen ||
                    navigationOwner != identity
                ) {
                    AppSessionGate(
                        isRestoring = accountSession.value == AccountSession.Restoring,
                        showAccountScreen = showAccountScreen,
                        authRepository = signupAuth,
                        onContinueAsGuest = {
                            continueAsGuest = true
                            appNicknameSession.signIn("Guest")
                        },
                    )
                } else {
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
                                TextButton(onClick = { exchangeConfirmed = true }) { Text(stringResource(Res.string.action_continue)) }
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
                            } else if (activeTripStorage != null &&
                                sessionStores.persistHandoffTrip(identity, active, activeTripStorage)
                            ) {
                                onCompassTripHeading(heading)
                            } else {
                                failedHandoffTrip = active.trip.id
                            }
                        }
                    }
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

                            // Save status must not reserve a strip below the shared header.
                            val guestStatus = transferStatus
                            if (failedHandoffTrip != null && failedHandoffTrip == tripsStore.activeTrip?.id) {
                                Snackbar(
                                    modifier = Modifier.align(Alignment.BottomCenter).aboveNavigationBar().padding(12.dp),
                                    action = {
                                        TextButton(onClick = {
                                            if (failedHandoffTrip == tripsStore.activeTrip?.id) failedHandoffTrip = null
                                        }) { Text(stringResource(Res.string.action_retry)) }
                                    },
                                ) {
                                    Text(stringResource(Res.string.compassremote_save_failed))
                                }
                            } else if (guestStatus != null) {
                                Snackbar(
                                    modifier = Modifier.align(Alignment.BottomCenter).aboveNavigationBar().padding(12.dp),
                                    action = {
                                        TextButton(onClick = { transferRetry++ }) { Text(stringResource(Res.string.action_retry)) }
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
                InactivityRefreshFeedback(inactivityRefresh)
                }
                DebugModeDialog(debugMode)
            }
        }
    } } }
}

/** Hosts the parked shared map alongside the session-restoring indicator or authentication screen. */
@Composable
private fun AppSessionGate(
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
