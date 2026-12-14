/*
 * Main author(s): Artiom (49%), Jimmy (34%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (OTP routing #75; live group trips #122; compass #118), ~19% of the lines
 */

package com.example.rnd_transit_mtl

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.rememberNavBackStack
import com.example.rnd_transit_mtl.View.compass.CompassShakePreference
import com.example.rnd_transit_mtl.View.compass.CompassSoundPreference
import com.example.rnd_transit_mtl.View.compass.CompassTripFeedback
import com.example.rnd_transit_mtl.View.compass.LocalCompassSound
import com.example.rnd_transit_mtl.View.compass.LocalCompassSoundPreference
import com.example.rnd_transit_mtl.View.compass.LocalCompassTripFeedback
import com.example.rnd_transit_mtl.View.compass.rememberCompassSound
import com.example.rnd_transit_mtl.View.profile.AchievementUnlockQueue
import com.example.rnd_transit_mtl.View.profile.LocalAchievementPreviewQueue
import com.example.rnd_transit_mtl.ViewModels.together.LocalGroupLocations
import com.example.rnd_transit_mtl.ViewModels.together.LocalTogetherViewModel
import com.example.rnd_transit_mtl.data.accounts.AccountRepository
import com.example.rnd_transit_mtl.data.accounts.LocalAccountRepository
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.authentication.AuthRepository
import com.example.rnd_transit_mtl.data.authentication.LocalAccountSession
import com.example.rnd_transit_mtl.data.authentication.LocalAuthRepository
import com.example.rnd_transit_mtl.data.authentication.SupabaseAuthRepository
import com.example.rnd_transit_mtl.data.fake.FakeTransportRouteRepository
import com.example.rnd_transit_mtl.data.fake.FakeTransportTypeRepository
import com.example.rnd_transit_mtl.data.generation.LocalBackendTripGenerator
import com.example.rnd_transit_mtl.data.generation.rememberBackendTripGenerator
import com.example.rnd_transit_mtl.data.group.GroupRepository
import com.example.rnd_transit_mtl.data.group.LocalGroupRepository
import com.example.rnd_transit_mtl.data.group.SupabaseGroupRepository
import com.example.rnd_transit_mtl.data.preferences.LocalPaceSpeeds
import com.example.rnd_transit_mtl.data.preferences.LocalPendingPreferences
import com.example.rnd_transit_mtl.data.preferences.PaceSpeedPreference
import com.example.rnd_transit_mtl.data.preferences.PendingPreferences
import com.example.rnd_transit_mtl.data.preferences.applyAccountPreferences
import com.example.rnd_transit_mtl.data.supabase.SupabaseBackend
import com.example.rnd_transit_mtl.data.trips.AchievementRepository
import com.example.rnd_transit_mtl.data.trips.CloudTrips
import com.example.rnd_transit_mtl.data.trips.FIRST_WILD_MODE_BADGE
import com.example.rnd_transit_mtl.data.trips.FinalTripOutbox
import com.example.rnd_transit_mtl.data.trips.LocalCloudTrips
import com.example.rnd_transit_mtl.data.trips.LocalProfileAchievementCache
import com.example.rnd_transit_mtl.data.trips.LocalWildModeAchievement
import com.example.rnd_transit_mtl.data.trips.ProfileAchievementCache
import com.example.rnd_transit_mtl.data.trips.SupabaseAchievementRepository
import com.example.rnd_transit_mtl.data.trips.SupabaseTripRepository
import com.example.rnd_transit_mtl.data.trips.TripHistoryCache
import com.example.rnd_transit_mtl.data.trips.TripRepository
import com.example.rnd_transit_mtl.data.trips.WildModeAchievement
import com.example.rnd_transit_mtl.data.trips.tryCloudAction
import com.example.rnd_transit_mtl.layout.MainLayout
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.transport.TransportRoute
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.LocalTripNavigation
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.Navigator
import com.example.rnd_transit_mtl.navigation.TripNavigation
import com.example.rnd_transit_mtl.navigation.backStackConfig
import com.example.rnd_transit_mtl.state.debug.DebugModeState
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.state.refresh.rememberInactivityRefresh
import com.example.rnd_transit_mtl.state.trip.LocalActiveTripSessionStorage
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.SessionTripsStores
import com.example.rnd_transit_mtl.state.user.LocalNicknameSession
import com.example.rnd_transit_mtl.state.user.appNicknameSession
import com.example.rnd_transit_mtl.ui.global_ui_ellements.debug.DebugModeDialog
import com.example.rnd_transit_mtl.ui.global_ui_ellements.refresh.InactivityRefreshFeedback
import com.example.rnd_transit_mtl.ui.language.LanguagePreference
import com.example.rnd_transit_mtl.ui.language.ProvideAppLanguage
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.example.rnd_transit_mtl.ui.units.DistanceUnitPreference
import com.example.rnd_transit_mtl.ui.units.ProvideDistanceUnit
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.StringResource

internal data class TransportData(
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

    val activeTripStorage = LocalActiveTripSessionStorage.current
    val guest = rememberGuestSession(authRepository, sessionStores, activeTripStorage, tripRepository != null)
    val guestStore = guest.store
    val signupAuth = guest.signupAuth
    var continueAsGuest by guest.continueAsGuest
    val identity = rememberSessionIdentity(accountSession, sessionStores, activeTripStorage, guest)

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
            val achievements = remember { AchievementUnlockQueue() }
            SessionTripEffects(identity, owner, sessionStores, activeTripStorage, tripsStore, achievements)
            val achievementCache = remember(achievements, achievementRepository) {
                achievementRepository?.let { ProfileAchievementCache(identity, it, onUnlocked = achievements::earned) }
            }
            val wildAchievement = remember(achievements) {
                WildModeAchievement(identity, onUnlocked = {
                    if (identity == "guest") achievements.earned(setOf(FIRST_WILD_MODE_BADGE))
                })
            }
            WildAwardSync(owner, achievementRepository, wildAchievement, achievementCache)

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
            val groups = rememberSessionGroups(accountGroups, tripsStore, debugMode)
            var transferStatus by remember(owner) { mutableStateOf<StringResource?>(null) }
            var transferRetry by remember(owner) { mutableStateOf(0) }
            val signedIn = accountSession.value as? AccountSession.SignedIn
            GuestTransferEffect(signedIn, cloudTrips, guest.transfers, guestStore, transferRetry) {
                transferStatus = it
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
                LocalTogetherViewModel provides groups.together,
                LocalGroupLocations provides groups.locations,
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
                        AppContent(
                            owner, identity, sessionStores, tripRepository, achievementRepository,
                            achievements, backStack, transportData, loadingError, compassShake,
                            transferStatus, { transferRetry++ }, reduceMotion,
                            onAchievementResult, onHistoryResult, onCompassTripHeading,
                        )
                    }
                    InactivityRefreshFeedback(inactivityRefresh)
                }
                DebugModeDialog(debugMode)
            }
        }
    } } }
}
