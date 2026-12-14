/*
 * Main author(s): Artiom (79%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (live group trips #122; compass #118) and mockup-based UI (#79), ~5% of the lines
 */

package com.example.rnd_transit_mtl.navigation

import com.example.rnd_transit_mtl.data.preferences.LocalPendingPreferences
import com.example.rnd_transit_mtl.data.preferences.LocalPaceSpeeds
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import com.example.rnd_transit_mtl.View.profile.WebStatisticsScreen
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.rnd_transit_mtl.View.about.AboutScreen
import com.example.rnd_transit_mtl.View.authentication.AuthScreen
import com.example.rnd_transit_mtl.View.compass.ActiveCompassScreen
import com.example.rnd_transit_mtl.View.compass.CompassFeedbackHost
import com.example.rnd_transit_mtl.View.compass.CompassScreen
import com.example.rnd_transit_mtl.View.compass.ShakeDetector
import com.example.rnd_transit_mtl.View.compass.TripShakeEffect
import com.example.rnd_transit_mtl.View.current_trip.CurrentTripScreen
import com.example.rnd_transit_mtl.View.history.HistoryScreen
import com.example.rnd_transit_mtl.View.main.MainScreen
import com.example.rnd_transit_mtl.View.main.TransitOpeningScreen
import com.example.rnd_transit_mtl.View.main.rememberMainPlannerSession
import com.example.rnd_transit_mtl.View.profile.ProfileScreen
import com.example.rnd_transit_mtl.View.settings.SettingsScreen
import com.example.rnd_transit_mtl.View.trip_details.TripDetailsScreen
import com.example.rnd_transit_mtl.View.trip_review.TripReviewScreen
import com.example.rnd_transit_mtl.View.together.TogetherScreen
import com.example.rnd_transit_mtl.ViewModels.together.LocalTogetherViewModel
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.ViewModels.Accounts.ProfileViewModel
import com.example.rnd_transit_mtl.ViewModels.Settings.SettingsViewModel
import com.example.rnd_transit_mtl.ViewModels.authentication.AuthViewModel
import com.example.rnd_transit_mtl.data.accounts.LocalAccountRepository
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.authentication.LocalAccountSession
import com.example.rnd_transit_mtl.data.authentication.LocalAuthRepository
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.layout.LocalNavigationBarPadding
import com.example.rnd_transit_mtl.layout.LocalPhoneDirectionsLayout
import com.example.rnd_transit_mtl.layout.LocalPhoneScrollTopPadding
import com.example.rnd_transit_mtl.layout.navigationBarPadding
import com.example.rnd_transit_mtl.model.review.TripReviewMode
import com.example.rnd_transit_mtl.model.transport.TransportRoute
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalSharedTransitMapHost
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.transitions.GO_TRIP_TRANSITION_MILLIS

// Animation settings — milliseconds for lateral slides between the planner map and secondary tabs.
// Planner/trip handoff timing is defined in ui/global_ui_ellements/transitions/TripTransition.kt.
private const val PLANNER_TAB_SLIDE_DURATION_MILLIS = 480
private const val COMPASS_NAVIGATION_MILLIS = 480
private const val PLANNER_MAP_CONTENT_KEY = "planner-map"
private const val TRIP_MAP_CONTENT_KEY_PREFIX = "current-trip-map:"
private const val WHITE_PHONE_PAGE = "whitePhonePage"
private val whitePhonePage = mapOf(WHITE_PHONE_PAGE to true)
private const val SCROLL_UNDER_PHONE_NAVIGATION = "scrollUnderPhoneNavigation"
private val scrollingPhonePage = whitePhonePage + (SCROLL_UNDER_PHONE_NAVIGATION to true)
private val COMPASS_CONTENT_KEY = CompassScreenKey.toString()

internal val LocalTripShakeEffect = compositionLocalOf<@Composable (ShakeDetector, () -> Unit) -> Unit> {
    { detector, onShake -> TripShakeEffect(detector, onShake) }
}

val LocalNavigator = compositionLocalOf<Navigator> {
    error("Navigator must be provided by App.")
}

/**
 * Renders destinations beneath the already-hoisted [MainLayout] and coordinates the shared map layer.
 * All outgoing-screen callbacks check the live stack top.
 *
 * @param backStack Observable Navigation 3 destination back stack.
 * @param transportTypes Loaded transport modes, or null while loading.
 * @param transportRoutes Loaded transport routes, or null while loading.
 * @param loadingError Whether loading the bundled transport catalogue failed.
 */
@Composable
fun Router(
    backStack: NavBackStack<NavKey>,
    transportTypes: List<TransportType>?,
    transportRoutes: List<TransportRoute>?,
    loadingError: Boolean,
    shakeToOpenCompass: Boolean,
    onShakeToOpenCompassChange: (Boolean) -> Unit,
    requestRandomCompassTrip: Boolean = false,
) {
    val navigator = LocalNavigator.current
    val mapHost = LocalSharedTransitMapHost.current
    val destination = navigator.current
    val barPadding = LocalNavigationBarPadding.current

    Box(Modifier.fillMaxSize()) {
        mapHost?.invoke(
            Modifier.matchParentSize().standardRouteInsets(barPadding, underTopBar = true),
            destination == MainScreenKey || destination is CurrentTripScreenKey,
        )
        DestinationDisplay(
            backStack, transportTypes, transportRoutes, loadingError,
            shakeToOpenCompass, onShakeToOpenCompassChange,
            requestRandomCompassTrip,
        )
    }
}

/** Hosts [NavDisplay] with destination-scoped ViewModel decorators and coordinated transitions. */
@Composable
private fun DestinationDisplay(
    backStack: NavBackStack<NavKey>,
    transportTypes: List<TransportType>?,
    transportRoutes: List<TransportRoute>?,
    loadingError: Boolean,
    shakeToOpenCompass: Boolean,
    onShakeToOpenCompassChange: (Boolean) -> Unit,
    requestRandomCompassTrip: Boolean,
) {
    val navigator = LocalNavigator.current
    val navigation = LocalTripNavigation.current
    val sharedLiveMap = LocalTransitMap.current != null
    val hostedMap = LocalSharedTransitMapHost.current != null
    val mobileCompass = !LocalBrowserLayout.current
    val onCompass = navigator.current == CompassScreenKey
    val plannerSession = rememberMainPlannerSession(
        isExplorationVisible = navigator.current == MainScreenKey || onCompass,
    )
    val tripsStore = LocalTripsStore.current
    val activeTripId = tripsStore.activeTrip?.id
    val canStartRandomTrip = activeTripId == null && tripsStore.pendingReviewTripId == null &&
        plannerSession.wildExploration == null
    var randomTripRequested by remember(navigator) { mutableStateOf(false) }
    var externalRequestConsumed by remember(navigator) { mutableStateOf(false) }

    LaunchedEffect(requestRandomCompassTrip, canStartRandomTrip) {
        if (requestRandomCompassTrip && canStartRandomTrip && !externalRequestConsumed) {
            navigator.open(CompassScreenKey)
        }
    }

    LaunchedEffect(onCompass, canStartRandomTrip, shakeToOpenCompass) {
        if (!onCompass || !canStartRandomTrip || !shakeToOpenCompass) randomTripRequested = false
    }
    val detector = remember(navigator, activeTripId) { ShakeDetector() }
    if (shakeToOpenCompass && (!onCompass || canStartRandomTrip)) {
        LocalTripShakeEffect.current(detector) onShake@{
            if (!shakeToOpenCompass || tripsStore.activeTrip?.id != activeTripId) return@onShake
            if (canStartRandomTrip && tripsStore.pendingReviewTripId == null) randomTripRequested = true
            navigator.open(CompassScreenKey)
        }
    }

    val routeInsets = remember {
        NavEntryDecorator<NavKey> { entry ->
            val bars = LocalNavigationBarPadding.current
            val phoneLayout = !LocalBrowserLayout.current
            val scrollUnderNavigation = phoneLayout && SCROLL_UNDER_PHONE_NAVIGATION in entry.metadata
            val scrollTopPadding = if (scrollUnderNavigation && bars != null) {
                val safeTop = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
                (bars.calculateTopPadding() - safeTop).coerceAtLeast(0.dp)
            } else 0.dp
            val insets = if (entry.contentKey == COMPASS_CONTENT_KEY && bars != null) {
                Modifier.navigationBarPadding(PaddingValues(bottom = bars.calculateBottomPadding()))
            } else {
                val directions = LocalPhoneDirectionsLayout.current
                val activeTrip = directions != null && entry.contentKey == TRIP_MAP_CONTENT_KEY_PREFIX + directions.tripId
                val routeInsets = Modifier.standardRouteInsets(
                    bars, underTopBar = activeTrip || scrollUnderNavigation || entry.contentKey == PLANNER_MAP_CONTENT_KEY,
                )
                if (activeTrip || scrollUnderNavigation) {
                    routeInsets.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                } else routeInsets
            }
            val surface = if (phoneLayout && WHITE_PHONE_PAGE in entry.metadata) {
                Modifier.background(Color.White)
            } else Modifier
            // The surface slides with the destination and covers the space outside its content insets.
            Box(Modifier.fillMaxSize().then(surface).then(insets)) {
                CompositionLocalProvider(LocalPhoneScrollTopPadding provides scrollTopPadding) {
                    entry.Content()
                }
            }
        }
    }

    NavDisplay(
        modifier = Modifier.fillMaxSize(),
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
            routeInsets,
        ),
        onBack = {
            if (mobileCompass && navigator.current == CompassScreenKey) {
                navigation.returnToPlanner()
            } else {
                navigation.back()
            }
        },
        entryProvider = entryProvider {
            entry<MainScreenKey>(clazzContentKey = { PLANNER_MAP_CONTENT_KEY }) {
                // Only the foreground destination can place the shared map during the handoff.
                if (sharedLiveMap && navigator.current is CurrentTripScreenKey) return@entry
                MainScreen(
                    transportTypes = transportTypes,
                    transportRoutes = transportRoutes,
                    loadingError = loadingError,
                    plannerSession = plannerSession,
                    isDestinationActive = navigator.current == MainScreenKey,
                    onOpenCurrentTrip = { trip ->
                        val current = navigator.current
                        val alreadyOpened = current is CurrentTripScreenKey && current.trip.id == trip.id
                        if (current == MainScreenKey || alreadyOpened) navigation.openCurrentTrip(trip) else false
                    },
                    onOpenCompletedTrip = { tripId ->
                        if (navigator.current == MainScreenKey) navigation.openCompletedTrip(tripId) else false
                    },
                )
            }

            entry<CurrentTripScreenKey>(
                clazzContentKey = { key -> TRIP_MAP_CONTENT_KEY_PREFIX + key.trip.id },
            ) { key ->
                if (sharedLiveMap && navigator.current == MainScreenKey) return@entry
                CurrentTripScreen(
                    trip = key.trip,
                    isDestinationActive = navigator.current == key,
                    onReviewRequested = { tripId ->
                        val current = navigator.current
                        val alreadyOpened =
                            current is TripReviewScreenKey &&
                                current.tripId == tripId &&
                                current.mode == TripReviewMode.INITIAL
                        if (tripId == key.trip.id && (current == key || alreadyOpened)) {
                            navigation.openInitialReview(tripId)
                        } else {
                            false
                        }
                    },
                    onLeave = { if (navigator.current == key) navigation.returnToPlanner() },
                    onReturnToPlanner = { if (navigator.current == key) navigation.returnToPlanner() },
                )
            }

            entry<PersonalStatisticsKey> { WebStatisticsScreen(leaderboard = false) }
            entry<LeaderboardKey> { WebStatisticsScreen(leaderboard = true) }
            entry<HistoryScreenKey>(metadata = scrollingPhonePage) {
                HistoryScreen(
                    isDestinationActive = navigator.current == HistoryScreenKey,
                    onOpenDetails = { tripId ->
                        if (navigator.current == HistoryScreenKey) navigation.openDetails(tripId)
                    },
                    onReview = { tripId ->
                        if (navigator.current == HistoryScreenKey) {
                            navigation.openReview(tripId = tripId, origin = ReviewOrigin.History)
                        }
                    },
                )
            }

            entry<TripDetailsScreenKey>(metadata = whitePhonePage) { key ->
                TripDetailsScreen(
                    tripId = key.tripId,
                    isDestinationActive = navigator.current == key,
                    onReturnToHistory = {
                        if (navigator.current == key) navigation.openSection(HistoryScreenKey)
                    },
                    onReview = { tripId ->
                        if (navigator.current == key && tripId == key.tripId) {
                            navigation.openReview(tripId = tripId, origin = ReviewOrigin.Details(key.tripId))
                        }
                    },
                )
            }

            entry<TripReviewScreenKey> { key ->
                val registerBack: RegisterReviewBackHandler = remember(navigation, key) {
                    { onBack -> navigation.registerReviewBackHandler(key = key, onBack = onBack) }
                }
                TripReviewScreen(
                    tripId = key.tripId,
                    mode = key.mode,
                    isDestinationActive = navigator.current == key,
                    onOpenHistory = { navigation.finishReview(key) },
                    onReturnToOrigin = { navigation.finishReview(key) },
                    registerBackHandler = registerBack,
                    onSystemBack = if (mobileCompass && key.mode == TripReviewMode.INITIAL) {
                        { if (navigator.current == key) navigation.returnToPlanner() }
                    } else null,
                )
            }

            entry<EmptyTripScreenKey> {
                com.example.rnd_transit_mtl.layout.WebEmptyTripContent {
                    navigation.returnToPlanner(preserveReviewDraft = true)
                }
            }

            entry<CompassScreenKey>(clazzContentKey = { COMPASS_CONTENT_KEY }) {
                val trips by LocalTripsStore.current.state
                val active = trips.activeTrip
                val completedId = trips.pendingReviewTripId
                val desktopLayout = LocalBrowserLayout.current
                val previousReview = navigator.findLast { it is TripReviewScreenKey } as? TripReviewScreenKey
                CompassFeedbackHost(
                    activeTripId = active?.trip?.id,
                    completedTripId = completedId,
                    visible = navigator.current == CompassScreenKey,
                ) {
                    if (desktopLayout && (active != null || completedId != null || previousReview != null)) {
                        val returnToReview: (() -> Unit)? = when {
                            completedId != null -> { { navigation.recoverPendingReview() } }
                            previousReview != null -> { { navigator.open(previousReview) } }
                            else -> null
                        }
                        com.example.rnd_transit_mtl.View.compass.WebCompassScreen(
                            trip = trips.activeTrip?.trip,
                            onReview = returnToReview,
                            onOpenMap = { navigation.returnToPlanner(preserveReviewDraft = true) },
                        )
                    } else if (active != null) {
                        ActiveCompassScreen(
                            active = active,
                            isDestinationActive = navigator.current == CompassScreenKey,
                            onOpenMap = {
                                if (navigator.current == CompassScreenKey) navigation.openCurrentTrip(active.trip)
                            },
                        )
                    } else if (completedId == null && transportTypes != null && transportRoutes != null) {
                        TransitOpeningScreen(
                            transportTypes = transportTypes,
                            transportRoutes = transportRoutes,
                            plannerSession = plannerSession,
                            isDestinationActive = navigator.current == CompassScreenKey,
                            consumeRandomTripRequest = when {
                                requestRandomCompassTrip && canStartRandomTrip && !externalRequestConsumed ->
                                    { { externalRequestConsumed = true } }
                                randomTripRequested && shakeToOpenCompass && canStartRandomTrip ->
                                    { { randomTripRequested = false } }
                                else -> null
                            },
                            onReturnToMap = {
                                if (navigator.current == CompassScreenKey) {
                                    navigation.returnToPlanner(preserveReviewDraft = desktopLayout)
                                }
                            },
                        )
                    } else CompassScreen(
                        completedTripAvailable = completedId != null,
                        onOpenMap = {
                            if (navigator.current == CompassScreenKey) {
                                if (completedId == null) navigation.returnToPlanner()
                                else navigation.openCompletedTrip(completedId)
                            }
                        },
                    )
                }
            }

            // Keep previously saved web routes working with the live group screen.
            entry<SharedScreenKey> { GroupDestination() }
            entry<TogetherScreenKey>(metadata = scrollingPhonePage) { GroupDestination() }

            entry<ProfileScreenKey>(metadata = scrollingPhonePage) {
                val accountRepository = LocalAccountRepository.current
                val authRepository = LocalAuthRepository.current
                // Guests have no account repository, so they get no ViewModel.
                val profileViewModel = accountRepository?.let {
                    viewModel { ProfileViewModel(it, authRepository) }
                }
                ProfileScreen(profileViewModel)
            }

            entry<AuthScreenKey> { key ->
                val repository = LocalAuthRepository.current
                val session = LocalAccountSession.current
                val isCurrent = navigator.current == key
                LaunchedEffect(session, isCurrent) {
                    if (session is AccountSession.SignedIn && navigator.current == key) {
                        navigator.pop()
                    }
                }
                val authViewModel = viewModel { AuthViewModel(repository) }
                AuthScreen(authViewModel, initiallyRegistering = key.register)
            }

            entry<AboutScreenKey>(metadata = scrollingPhonePage) {
                AboutScreen()
            }

            entry<SettingsScreenKey>(metadata = scrollingPhonePage) {
                val accountRepository = LocalAccountRepository.current
                val authRepository = LocalAuthRepository.current
                val paceSpeeds = LocalPaceSpeeds.current
                val pendingPreferences = LocalPendingPreferences.current
                // Guests have no account repository, so they get no ViewModel.
                val settingsViewModel = accountRepository?.let {
                    viewModel { SettingsViewModel(it, authRepository, paceSpeeds, pendingPreferences) }
                }
                SettingsScreen(settingsViewModel, shakeToOpenCompass, onShakeToOpenCompassChange)
            }
        },
        transitionSpec = {
            routerTransition(
                from = initialState.entries.lastOrNull()?.contentKey,
                to = targetState.entries.lastOrNull()?.contentKey,
                sharedLiveMap = sharedLiveMap,
                hostedMap = hostedMap,
                mobileCompass = mobileCompass,
                isPop = false,
            )
        },
        popTransitionSpec = {
            routerTransition(
                from = initialState.entries.lastOrNull()?.contentKey,
                to = targetState.entries.lastOrNull()?.contentKey,
                sharedLiveMap = sharedLiveMap,
                hostedMap = hostedMap,
                mobileCompass = mobileCompass,
                isPop = true,
            )
        },
        predictivePopTransitionSpec = {
            routerTransition(
                from = initialState.entries.lastOrNull()?.contentKey,
                to = targetState.entries.lastOrNull()?.contentKey,
                sharedLiveMap = sharedLiveMap,
                hostedMap = hostedMap,
                mobileCompass = mobileCompass,
                isPop = true,
            )
        },
    )
}

@Composable
private fun Modifier.standardRouteInsets(padding: PaddingValues?, underTopBar: Boolean = false): Modifier =
    if (padding == null) this else {
        val routePadding = if (underTopBar) PaddingValues(bottom = padding.calculateBottomPadding()) else padding
        navigationBarPadding(routePadding).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    }

/** Selects the coordinated map crossfade, tab slide, or standard horizontal slide transition. */
private fun AnimatedContentTransitionScope<*>.routerTransition(
    from: Any?,
    to: Any?,
    sharedLiveMap: Boolean,
    hostedMap: Boolean,
    mobileCompass: Boolean,
    isPop: Boolean,
): ContentTransform = when {
    mobileCompass && (from == COMPASS_CONTENT_KEY || to == COMPASS_CONTENT_KEY) ->
        compassSlide(enteringCompass = to == COMPASS_CONTENT_KEY, isPop = isPop)

    isPlannerToTripTransition(from, to) || (sharedLiveMap && isPlannerMapTransition(from, to)) ->
        EnterTransition.None togetherWith ExitTransition.None

    isPlannerMapTransition(from, to) ->
        // Returning to the planner crossfades over the stationary map.
        (EnterTransition.None togetherWith fadeOut(tween(GO_TRIP_TRANSITION_MILLIS))).apply {
            targetContentZIndex = -1f
        }

    from == PLANNER_MAP_CONTENT_KEY || to == PLANNER_MAP_CONTENT_KEY ->
        plannerTabSlide(enteringPlanner = to == PLANNER_MAP_CONTENT_KEY, hostedMap = hostedMap)

    isPop ->
        slideInHorizontally(initialOffsetX = { -it }) togetherWith slideOutHorizontally(targetOffsetX = { it })

    else ->
        slideInHorizontally(initialOffsetX = { it }) togetherWith slideOutHorizontally(targetOffsetX = { -it })
}

/** Slides the opaque Compass over the parked route, then reverses when returning to it. */
private fun AnimatedContentTransitionScope<*>.compassSlide(enteringCompass: Boolean, isPop: Boolean): ContentTransform {
    val slide = tween<IntOffset>(COMPASS_NAVIGATION_MILLIS, easing = FastOutSlowInEasing)
    return if (enteringCompass) {
        slideInHorizontally(slide) { it } togetherWith
            if (isPop) slideOutHorizontally(slide) { -it } else ExitTransition.KeepUntilTransitionsFinished
    } else {
        val enter = if (isPop) EnterTransition.None else slideInHorizontally(slide) { -it }
        enter togetherWith slideOutHorizontally(slide) { it }
    }
}

private fun isPlannerMapTransition(initialKey: Any?, targetKey: Any?): Boolean =
    (initialKey == PLANNER_MAP_CONTENT_KEY &&
        targetKey is String && targetKey.startsWith(TRIP_MAP_CONTENT_KEY_PREFIX)) ||
        (targetKey == PLANNER_MAP_CONTENT_KEY &&
            initialKey is String && initialKey.startsWith(TRIP_MAP_CONTENT_KEY_PREFIX))

private fun isPlannerToTripTransition(initialKey: Any?, targetKey: Any?): Boolean =
    initialKey == PLANNER_MAP_CONTENT_KEY &&
        targetKey is String && targetKey.startsWith(TRIP_MAP_CONTENT_KEY_PREFIX)

private fun plannerTabSlide(enteringPlanner: Boolean, hostedMap: Boolean): ContentTransform {
    val slide = tween<IntOffset>(durationMillis = PLANNER_TAB_SLIDE_DURATION_MILLIS, easing = FastOutSlowInEasing)
    return if (enteringPlanner) {
        (EnterTransition.None togetherWith slideOutHorizontally(slide) { it }).apply {
            targetContentZIndex = -1f
        }
    } else {
        val exit = if (hostedMap) ExitTransition.None else slideOutHorizontally(slide) { -it }
        slideInHorizontally(slide) { it } togetherWith exit
    }
}

@Composable
private fun GroupDestination() {
    val navigator = LocalNavigator.current
    val navigation = LocalTripNavigation.current
    val userId = (LocalAccountSession.current as? AccountSession.SignedIn)?.userId?.let(::UserId)
    // Guests have no group state; the screen shows them the sign-in invitation.
    TogetherScreen(
        viewModel = LocalTogetherViewModel.current,
        currentUserId = userId,
        onSignIn = { navigator.open(AuthScreenKey()) },
        onOpenTrip = { trip -> navigation.openCurrentTrip(trip) },
    )
}
