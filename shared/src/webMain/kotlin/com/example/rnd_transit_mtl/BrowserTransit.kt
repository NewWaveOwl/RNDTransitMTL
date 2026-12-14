/*
 * Main author(s): Artiom (74%), Jimmy (21%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.movableContentOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import com.example.rnd_transit_mtl.View.compass.CompassDeepLink
import com.example.rnd_transit_mtl.View.compass.LocalCompassHeadings
import com.example.rnd_transit_mtl.View.compass.LocalBrowserCompassPermission
import com.example.rnd_transit_mtl.View.compass.browserCompassHeadings
import com.example.rnd_transit_mtl.View.compass.browserCompassPermissionRequest
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.example.rnd_transit_mtl.data.location.BrowserLocationStart
import com.example.rnd_transit_mtl.data.location.LocalBrowserLocationStart
import com.example.rnd_transit_mtl.data.location.ForegroundPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocalBrowserLocationPermissionHint
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.layout.LocalBrowserPlatform
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.state.trip.ActiveTripSessionStorage
import com.example.rnd_transit_mtl.state.trip.LocalActiveTripSessionStorage
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import kotlinx.coroutines.delay
import rnd_transit_mtl.shared.generated.resources.*
import kotlinx.browser.window

private typealias BrowserFix = (Double, Double, Double, Double, Double) -> Unit
private external fun rndIsPhoneBrowser(): Boolean
private external fun rndIsAppleMobileBrowser(): Boolean
private external fun rndNeedsLocationPrompt(onResult: (Boolean) -> Unit)
private external fun rndWatchLocation(onFix: BrowserFix, onError: (Int) -> Unit): Int
private external fun rndRefreshLocation(onFix: BrowserFix, onError: (Int) -> Unit)
private external fun rndClearLocation(watch: Int)
private external fun rndInstallPhoneBack(onBack: () -> Unit)
private external fun rndSetPhoneBackEnabled(enabled: Boolean)
private external fun rndRemovePhoneBack()
private external fun encodeURIComponent(value: String): String

private object BrowserActiveTripStorage : ActiveTripSessionStorage {
    override fun read(identity: String): String? =
        runCatching { window.sessionStorage.getItem("rndtransit.activeTrip.$identity") }.getOrNull()

    override fun write(identity: String, snapshot: String?) {
        runCatching {
            val key = "rndtransit.activeTrip.$identity"
            if (snapshot == null) window.sessionStorage.removeItem(key)
            else window.sessionStorage.setItem(key, snapshot)
        }
    }

    override fun persistHandoff(identity: String, snapshot: String): Boolean =
        runCatching { window.sessionStorage.setItem("rndtransit.activeTrip.$identity", snapshot) }.isSuccess
}

private class PhoneBrowserBackInput : NavigationEventInput() {
    override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
        rndSetPhoneBackEnabled(hasEnabledHandlers)
    }

    fun back() = dispatchOnBackCompleted()
}

internal expect val browserTransitMap: (@Composable (TransitMapData, Modifier) -> Unit)?

@Composable
fun BrowserApp(
    generationEndpoint: String,
    achievementPreviewsEnabled: Boolean = false,
    reduceMotion: Boolean = false,
    compassRemoteOrigin: String? = null,
    travelJournalOrigin: String? = null,
) {
    val location = remember { BrowserLocation() }
    val headings = remember { browserCompassHeadings() }
    val compassPermission = remember { browserCompassPermissionRequest() }
    val compassLaunch = remember { window.location.hash.substringBefore('?') }
    val remoteUrl = compassRemoteOrigin?.let { "${it.trimEnd('/')}/" }
    // Trip history only goes back to Travel Journal's own origin, never to CompassRemote.
    val journalUrl = travelJournalOrigin?.let { "${it.trimEnd('/')}/" }
    if (remoteUrl != null && (compassLaunch == "#/compass" || compassLaunch == "#/compass/confirm")) {
        CompositionLocalProvider(
            LocalBrowserPlatform provides true,
            LocalCompassHeadings provides headings,
            LocalBrowserCompassPermission provides compassPermission,
        ) {
            CompassDeepLink { heading ->
                val destination = if (compassLaunch == "#/compass/confirm") {
                    "${remoteUrl}#/callback?result=${heading ?: "unavailable"}"
                } else remoteUrl
                window.location.replace(destination)
            }
        }
        return
    }
    // Keep real phones on the shared Android layout even when the keyboard or
    // desktop-site mode changes their viewport. Narrow browser windows follow it too.
    val phoneDevice = remember { rndIsPhoneBrowser() }
    val compact = remember { window.matchMedia("(max-width: 599px)") }
    var narrow by remember { mutableStateOf(compact.matches) }
    DisposableEffect(compact) {
        val listener: (org.w3c.dom.events.Event) -> Unit = { narrow = compact.matches }
        compact.addEventListener("change", listener)
        onDispose { compact.removeEventListener("change", listener) }
    }
    val phoneBrowser = phoneDevice || narrow
    val locationStart = remember {
        mutableStateOf(
            if (phoneDevice || rndIsAppleMobileBrowser()) BrowserLocationStart.Automatic
            else BrowserLocationStart.Checking
        )
    }
    LaunchedEffect(locationStart) {
        if (locationStart.value == BrowserLocationStart.Checking) {
            rndNeedsLocationPrompt { ask ->
                locationStart.value = if (ask) BrowserLocationStart.Ask else BrowserLocationStart.Automatic
            }
        }
    }
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    DisposableEffect(phoneBrowser, dispatcher) {
        if (phoneBrowser && dispatcher != null) {
            val input = PhoneBrowserBackInput()
            rndInstallPhoneBack(input::back)
            dispatcher.addInput(input)
            onDispose {
                dispatcher.removeInput(input)
                rndRemovePhoneBack()
            }
        } else onDispose { }
    }
    val permissionHint = remember {
        if (rndIsAppleMobileBrowser()) {
            Res.string.location_hint_safari
        } else {
            Res.string.location_hint_browser
        }
    }
    val mapRenderer = browserTransitMap
    val renderer: (@Composable (TransitMapData, Modifier) -> Unit)? = remember(mapRenderer) {
        mapRenderer?.let { map ->
            val tripMap = movableContentOf { data: TransitMapData, modifier: Modifier -> map(data, modifier) }
            val render: @Composable (TransitMapData, Modifier) -> Unit = { data, modifier ->
                if (data.sharedTripFlow) tripMap(data, modifier) else map(data, modifier)
            }
            render
        }
    }
    LifecycleStartEffect(location) {
        location.resume()
        onStopOrDispose { location.pause() }
    }
    LaunchedEffect(location) {
        while (true) {
            delay(500)
            location.session.expireRequests()
        }
    }
    CompositionLocalProvider(
        LocalBrowserPlatform provides true,
        LocalBrowserLayout provides !phoneBrowser,
        LocalBrowserLocationStart provides locationStart,
        LocalPlannerLocation provides location.session,
        LocalCompassHeadings provides headings,
        LocalBrowserCompassPermission provides compassPermission,
        LocalBrowserLocationPermissionHint provides permissionHint,
        LocalActiveTripSessionStorage provides BrowserActiveTripStorage,
        LocalTransitMap provides renderer,
    ) {
        App(
            generationEndpoint = generationEndpoint,
            achievementPreviewsEnabled = achievementPreviewsEnabled,
            reduceMotion = reduceMotion,
            onHistoryResult = if (journalUrl != null && compassLaunch == "#/history/confirm") {
                { data ->
                    window.location.replace(
                        if (data == null) journalUrl else "${journalUrl}#/callback?result=${encodeURIComponent(data)}"
                    )
                }
            } else null,
            onCompassTripHeading = if (remoteUrl != null && compassLaunch == "#/compass/trip") {
                { heading -> window.location.replace("${remoteUrl}#/callback?result=${heading ?: "unavailable"}") }
            } else null,
        )
    }
}

private class BrowserLocation {
    private var resumed = false
    private var requested = false
    private var generation = 0
    private var watch: Int? = null
    val session = ForegroundPlannerLocation(::request)

    fun resume() {
        resumed = true
        if (requested) startWatch()
    }

    fun pause() {
        resumed = false
        generation++
        watch?.let(::rndClearLocation)
        watch = null
        session.pause()
    }

    private fun request() {
        requested = true
        if (!resumed) return
        if (watch == null) startWatch()
        else {
            val attempt = generation
            rndRefreshLocation(onFix(attempt), onError(attempt))
        }
    }

    private fun startWatch() {
        val attempt = ++generation
        watch = rndWatchLocation(onFix(attempt), onError(attempt)).takeIf { it >= 0 }
    }

    private fun onFix(attempt: Int): BrowserFix = { latitude, longitude, accuracy, timestamp, speed ->
        if (resumed && generation == attempt) {
            session.receive(LocationUpdate.Fix(
                GeoPoint(latitude, longitude), accuracy, timestamp.toLong(),
                speed.takeIf { it.isFinite() && it >= 0 },
            ))
        }
    }

    private fun onError(attempt: Int): (Int) -> Unit = { code ->
        if (resumed && generation == attempt) {
            if (code == 1) {
                watch?.let(::rndClearLocation)
                watch = null
                session.receive(LocationUpdate.PermissionDenied)
            } else {
                session.receive(LocationUpdate.Unavailable)
            }
        }
    }
}
