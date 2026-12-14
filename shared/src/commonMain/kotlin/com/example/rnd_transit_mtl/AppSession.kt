package com.example.rnd_transit_mtl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.LifecycleStartEffect
import com.example.rnd_transit_mtl.View.profile.AchievementUnlockQueue
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.authentication.AuthRepository
import com.example.rnd_transit_mtl.data.trips.GuestTripTransfers
import com.example.rnd_transit_mtl.data.trips.TripHistoryCache
import com.example.rnd_transit_mtl.state.trip.ActiveTripSessionStorage
import com.example.rnd_transit_mtl.state.trip.SessionTripsStores
import com.example.rnd_transit_mtl.state.trip.TripsStore

/** Guest history stays available across account changes until the server confirms the import. */
internal class GuestSession(
    val store: TripsStore,
    val transfers: GuestTripTransfers?,
    val signupAuth: AuthRepository,
    val continueAsGuest: MutableState<Boolean>,
)

@Composable
internal fun rememberGuestSession(
    authRepository: AuthRepository,
    sessionStores: SessionTripsStores,
    activeTripStorage: ActiveTripSessionStorage?,
    cloudEnabled: Boolean,
): GuestSession {
    val guestTransfers = remember(cloudEnabled) {
        if (cloudEnabled) GuestTripTransfers() else null
    }
    val guestStore = remember(guestTransfers, sessionStores, activeTripStorage) {
        sessionStores.forIdentity("guest", activeTripStorage).also { guestTransfers?.restoreGuest(it) }
    }
    val continueAsGuest = rememberSaveable {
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
    return GuestSession(guestStore, guestTransfers, signupAuth, continueAsGuest)
}

/** Keep the last identity while authentication is restoring so navigation survives recreation. */
@Composable
internal fun rememberSessionIdentity(
    accountSession: State<AccountSession>,
    sessionStores: SessionTripsStores,
    activeTripStorage: ActiveTripSessionStorage?,
    guest: GuestSession,
): String {
    var continueAsGuest by guest.continueAsGuest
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
            }

            AccountSession.Guest -> {
                TripHistoryCache.clearInactive()
                sessionStores.clearAccountStores(null, activeTripStorage)
                lastSignedIdentity = null
            }

            else -> Unit
        }
    }

    return when {
        accountSession.value is AccountSession.SignedIn -> signedIdentity!!
        continueAsGuest -> "guest"
        accountSession.value == AccountSession.Guest -> "guest"
        else -> lastSignedIdentity ?: "guest"
    }
}

/** Bind persistence and achievement callbacks only for the current store. */
@Composable
internal fun SessionTripEffects(
    identity: String,
    owner: String?,
    sessionStores: SessionTripsStores,
    activeTripStorage: ActiveTripSessionStorage?,
    tripsStore: TripsStore,
    achievements: AchievementUnlockQueue,
) {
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
    DisposableEffect(tripsStore, achievements) {
        tripsStore.onGuestAchievementsEarned = achievements::earned
        onDispose { tripsStore.onGuestAchievementsEarned = null }
    }
}
