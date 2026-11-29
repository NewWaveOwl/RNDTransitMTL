package com.example.rnd_transit_mtl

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.rnd_transit_mtl.data.trips.LocalCloudTrips
import com.example.rnd_transit_mtl.data.trips.SupabaseTripRepository
import com.example.rnd_transit_mtl.data.trips.TripRepository
import com.example.rnd_transit_mtl.data.group.GroupRepository
import com.example.rnd_transit_mtl.data.group.LocalGroupRepository
import com.example.rnd_transit_mtl.data.group.SupabaseGroupRepository
import com.example.rnd_transit_mtl.data.trips.tryCloudAction
import com.example.rnd_transit_mtl.layout.MainLayout
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.transport.TransportRoute
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.LocalTripNavigation
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.Navigator
import com.example.rnd_transit_mtl.navigation.Router
import com.example.rnd_transit_mtl.navigation.TripNavigation
import com.example.rnd_transit_mtl.navigation.backStackConfig
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.debug.DebugModeState
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.state.trip.SessionTripsStores
import com.example.rnd_transit_mtl.state.user.LocalNicknameSession
import com.example.rnd_transit_mtl.state.user.appNicknameSession
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalSharedTransitMapHost
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.example.rnd_transit_mtl.ui.global_ui_ellements.debug.DebugModeDialog
import kotlinx.coroutines.CancellationException
import com.example.rnd_transit_mtl.data.accounts.AccountRepository
import com.example.rnd_transit_mtl.data.accounts.LocalAccountRepository
import com.example.rnd_transit_mtl.state.refresh.rememberInactivityRefresh
import com.example.rnd_transit_mtl.ui.global_ui_ellements.refresh.InactivityRefreshFeedback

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
    generationEndpoint: String? = null
) {
    App(
        authRepository = remember { SupabaseAuthRepository() },
        generationEndpoint = generationEndpoint,
        tripRepository = { SupabaseTripRepository(it) },
        groupRepository = { SupabaseGroupRepository(it) },
    )
}

@Composable
internal fun App(
    authRepository: AuthRepository,
    generationEndpoint: String? = null,
    tripRepository: ((UserId) -> TripRepository)? = null,
    groupRepository: ((UserId) -> GroupRepository)? = null,
) {
    val backendGenerator = rememberBackendTripGenerator(generationEndpoint)
    val debugMode = rememberSaveable(saver = DebugModeState.Saver) { DebugModeState() }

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

    var continueAsGuest by rememberSaveable {
        mutableStateOf(false)
    }

    val outbox = remember(tripRepository != null) {
        tripRepository?.let { FinalTripOutbox() }
    }

    val sessionStores = rememberSaveable(
        saver = SessionTripsStores.Saver
    ) {
        SessionTripsStores()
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
        when (accountSession.value) {
            is AccountSession.SignedIn -> {

                sessionStores.clearAccountStores(except = signedIdentity)
                continueAsGuest = false
//                val owner  = (accountSession.value as AccountSession.SignedIn).userId





            }

            AccountSession.Guest -> {
                sessionStores.clearAccountStores()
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

    RNDTransitTheme {
        key(identity) {
            val backStack = rememberNavBackStack(
                backStackConfig,
                MainScreenKey
            )
            val navigator = remember(backStack) {
                Navigator(backStack)
            }
            val tripsStore = remember(sessionStores, identity) {
                sessionStores.forIdentity(identity)
            }

            val owner = (accountSession.value as? AccountSession.SignedIn)
                ?.userId

            val cloudTrips = remember(owner, tripsStore, tripRepository, outbox) {
                if (owner == null || tripRepository == null) {
                    null
                } else {
                    outbox?.bind(owner, tripsStore)
                    CloudTrips(
                        tripRepository(UserId(owner)),
                        tripsStore
                    )
                }
            }

            val accountRepository = remember(owner) {
                owner?.let { AccountRepository(UserId(it)) }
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

            CompositionLocalProvider(
                LocalDebugModeState provides debugMode,
                LocalBackendTripGenerator provides backendGenerator,
                LocalNavigator provides navigator,
                LocalTripsStore provides tripsStore,
                LocalCloudTrips provides cloudTrips,
                LocalTripNavigation provides tripNavigation,
                LocalNicknameSession provides appNicknameSession,
                LocalAuthRepository provides authRepository,
                LocalAccountSession provides accountSession.value,
                LocalAccountRepository provides accountRepository,
                LocalTogetherViewModel provides togetherViewModel,
                LocalGroupLocations provides groupLocations,
                LocalGroupRepository provides accountGroups,
            ) {
                Box(Modifier.fillMaxSize()) {
                val showAccountScreen =
                    accountSession.value !is AccountSession.SignedIn &&
                        !continueAsGuest

                if (
                    accountSession.value == AccountSession.Restoring ||
                    showAccountScreen ||
                    navigationOwner != identity
                ) {
                    val mapHost = LocalSharedTransitMapHost.current

                    Box(Modifier.fillMaxSize()) {
                        mapHost?.invoke(
                            Modifier.matchParentSize(),
                            false
                        )

                        when {
                            accountSession.value == AccountSession.Restoring -> {
                                androidx.compose.material3.CircularProgressIndicator()
                            }

                            showAccountScreen -> {
                                val authViewModel = viewModel {
                                    AuthViewModel(authRepository)
                                }

                                MainLayout(showTopBar = false) {
                                    AuthScreen(
                                        authViewModel,
                                        onContinueAsGuest = {
                                            continueAsGuest = true
                                            appNicknameSession.signIn("Guest")
                                        }
                                    )
                                }
                            }

                            else -> Unit
                        }
                    }
                } else {
                    MainLayout {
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
                            )

                            // Save status must not reserve a strip below the shared header.
                            if (cloudTrips != null && pending.isNotEmpty() && saveFailed) {
                                Snackbar(
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
                                    action = {
                                        TextButton(onClick = { retry++ }) { Text("Retry") }
                                    }
                                ) {
                                    Text("Trip saved on this device. Cloud sync failed.")
                                }
                            }
                        }
                    }
                }
                InactivityRefreshFeedback(inactivityRefresh)
                }
                DebugModeDialog(debugMode)
            }
        }
    }
}
