package com.example.rnd_transit_mtl.ui.global_ui_ellements.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.LifecycleStartEffect
import com.example.rnd_transit_mtl.ViewModels.compass.CompassHeading
import com.example.rnd_transit_mtl.data.location.BackgroundTracking
import com.example.rnd_transit_mtl.data.location.LOCATION_FIX_MAX_AGE_MILLIS
import com.example.rnd_transit_mtl.data.location.LocationAccuracyMonitor
import com.example.rnd_transit_mtl.data.location.LocationJumpFilter
import com.example.rnd_transit_mtl.data.location.LocationPermissionLevel
import com.example.rnd_transit_mtl.data.location.LocationRequestQueue
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.data.location.MovementHeading
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.geo.MontrealBrowsingBounds
import com.example.rnd_transit_mtl.model.geo.inMontrealServiceArea
import com.russhwolf.settings.Settings
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.withContext
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.location.SystemSettingsLauncher
import org.maplibre.spatialk.geojson.Position
import platform.CoreLocation.CLAccuracyAuthorization.CLAccuracyAuthorizationFullAccuracy
import platform.CoreLocation.CLHeading
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLDistanceFilterNone
import platform.CoreLocation.kCLHeadingFilterNone
import platform.CoreLocation.kCLLocationAccuracyBest
import platform.Foundation.NSError
import platform.Foundation.timeIntervalSince1970
import platform.darwin.NSObject
import kotlin.time.Clock

private const val CameraLongitudeKey = "planner_map_longitude"
private const val CameraLatitudeKey = "planner_map_latitude"
private const val CameraZoomKey = "planner_map_zoom"
private const val AccuracyDismissedKey = "planner_map_accuracy_dismissed"

/** Owns one Core Location manager for the planner, active trip, and compass. */
@OptIn(ExperimentalForeignApi::class)
internal class IosPlannerMapSession(
    private val settings: Settings = Settings(),
) : MobileMapSession, BackgroundTracking {
    private val manager = CLLocationManager().apply {
        desiredAccuracy = kCLLocationAccuracyBest
        distanceFilter = kCLDistanceFilterNone
        headingFilter = kCLHeadingFilterNone
        pausesLocationUpdatesAutomatically = false
    }
    // Core Location holds its delegate weakly. The session keeps it for the life of the manager.
    private val locationDelegate = object : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) = updateTracking()

        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            if (tracking) didUpdateLocations.filterIsInstance<CLLocation>().forEach(::receiveLocation)
        }

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            if (tracking) latestUpdate = LocationUpdate.Unavailable
        }

        override fun locationManager(manager: CLLocationManager, didUpdateHeading: CLHeading) {
            if (headingActive) receiveHeading(didUpdateHeading)
        }
    }
    private val settingsLauncher = SystemSettingsLauncher()
    private val requests = LocationRequestQueue(collectingInitially = false)
    private var foreground = false
    private var background = false
    private var tracking = false
    private var servicesEnabled = true
    private var headingWanted = false
    private var headingActive = false
    private var latestUpdate by mutableStateOf<LocationUpdate?>(null)
    private val headingSamples = MutableSharedFlow<CompassHeading?>(replay = 1, extraBufferCapacity = 1)
    val headings = headingSamples.asSharedFlow()
    val headingSubscribers = headingSamples.subscriptionCount

    override var camera: CameraPosition? = restoreCamera()
        private set
    override var autoCenterPending = true
    override var recenter by mutableIntStateOf(0)
    override var fix by mutableStateOf<LocationUpdate.Fix?>(null)
        private set
    override var uncertaintyMeters by mutableStateOf<Double?>(null)
        private set
    override val movementHeading = MovementHeading()
    override val jumpFilter = LocationJumpFilter()
    override val accuracyMonitor = LocationAccuracyMonitor(
        dismissedAtMillis = settings.getLongOrNull(AccuracyDismissedKey),
        onDismiss = { settings.putLong(AccuracyDismissedKey, it) },
    )
    override val containsPoint: (GeoPoint) -> Boolean = ::inMontrealServiceArea
    override val currentUpdate: LocationUpdate? get() = latestUpdate
    override val automaticOriginUpdates = snapshotFlow {
        when (val update = latestUpdate) {
            is LocationUpdate.Fix -> fix
            else -> update
        }
    }.filterNotNull()
    override val trackingUpdates = snapshotFlow { latestUpdate }.filterNotNull()

    fun resume() {
        foreground = true
        manager.delegate = locationDelegate
        updateTracking()
    }

    fun pause() {
        foreground = false
        updateTracking()
        if (!background) {
            latestUpdate = null
            requests.denyAccess()
            accuracyMonitor.pause()
        }
    }

    fun close() {
        background = false
        pause()
        manager.delegate = null
    }

    fun setServicesEnabled(enabled: Boolean) {
        servicesEnabled = enabled
        updateTracking()
    }

    fun setHeadingWanted(wanted: Boolean) {
        headingWanted = wanted
        updateHeading()
    }

    override fun keepTracking(active: Boolean) {
        background = active
        updateTracking()
    }

    override fun request(onResult: ((LocationUpdate.Fix?) -> Unit)?) {
        autoCenterPending = false
        requests.add(now(), onResult ?: { result ->
            if (result != null && containsPoint(result.point)) recenter++
        })
        if (foreground && servicesEnabled && permission() == LocationPermissionLevel.Unknown) {
            manager.requestWhenInUseAuthorization()
        }
        updateTracking()
    }

    fun expireRequests() = requests.expire(now())

    override fun openAppLocationSettings(): Boolean = settingsLauncher.openApplicationSettings()

    private fun receiveLocation(location: CLLocation) {
        val measuredAt = (location.timestamp.timeIntervalSince1970 * 1_000).toLong()
        val time = now()
        if (time - measuredAt !in 0L..LOCATION_FIX_MAX_AGE_MILLIS) return
        val accuracy = location.horizontalAccuracy
        if (!accuracy.isFinite() || accuracy < 0.0) return
        val point = location.coordinate.useContents {
            if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return@useContents null
            GeoPoint(latitude, longitude)
        } ?: return
        val update = LocationUpdate.Fix(
            point, accuracy, measuredAt, location.speed.takeIf { it.isFinite() && it >= 0.0 },
        )
        val result = jumpFilter.evaluate(update, time) ?: return
        accuracyMonitor.receive(update)
        fix = result.trustedFix
        uncertaintyMeters = fix?.let { maxOf(accuracy, it.accuracyMeters) + it.point.distanceMetersTo(point) }
        if (result.accepted) result.trustedFix?.let {
            movementHeading.receive(it)
            requests.receive(it, time)
        }
        latestUpdate = update
    }

    private fun receiveHeading(sample: CLHeading) {
        val heading = sample.trueHeading
        val accuracy = sample.headingAccuracy
        headingSamples.tryEmit(
            if (heading in 0.0..360.0 && accuracy in 0.0..30.0) {
                CompassHeading(heading % 360, (sample.timestamp.timeIntervalSince1970 * 1_000).toLong(), true)
            } else null,
        )
    }

    private fun permission(): LocationPermissionLevel = when (manager.authorizationStatus) {
        kCLAuthorizationStatusNotDetermined -> LocationPermissionLevel.Unknown
        kCLAuthorizationStatusAuthorizedAlways, kCLAuthorizationStatusAuthorizedWhenInUse ->
            if (manager.accuracyAuthorization == CLAccuracyAuthorizationFullAccuracy) LocationPermissionLevel.Precise
            else LocationPermissionLevel.Approximate
        else -> LocationPermissionLevel.Denied
    }

    private fun updateTracking() {
        val permission = permission()
        val granted = permission == LocationPermissionLevel.Precise || permission == LocationPermissionLevel.Approximate
        val shouldTrack = (foreground || background && tracking) && granted && servicesEnabled
        accuracyMonitor.updateAccess(permission, servicesEnabled)
        requests.setCollecting(shouldTrack, now())
        when {
            !servicesEnabled -> {
                latestUpdate = LocationUpdate.Unavailable
                requests.denyAccess()
            }
            permission == LocationPermissionLevel.Denied -> {
                latestUpdate = LocationUpdate.PermissionDenied
                requests.denyAccess()
            }
            shouldTrack && !tracking -> latestUpdate = null
        }
        val allowBackground = background && shouldTrack
        if (manager.allowsBackgroundLocationUpdates != allowBackground) {
            manager.allowsBackgroundLocationUpdates = allowBackground
            manager.showsBackgroundLocationIndicator = allowBackground
        }
        if (shouldTrack != tracking) {
            tracking = shouldTrack
            if (tracking) manager.startUpdatingLocation() else manager.stopUpdatingLocation()
        }
        updateHeading()
    }

    private fun updateHeading() {
        val shouldReadHeading = foreground && tracking && headingWanted && CLLocationManager.headingAvailable()
        if (headingActive == shouldReadHeading) return
        headingActive = shouldReadHeading
        if (headingActive) manager.startUpdatingHeading()
        else {
            manager.stopUpdatingHeading()
            headingSamples.tryEmit(null)
        }
    }

    override fun saveCamera(position: CameraPosition) {
        if (camera?.center == position.center && camera?.zoom == position.zoom) return
        camera = position
        settings.putDouble(CameraLongitudeKey, position.center.longitude)
        settings.putDouble(CameraLatitudeKey, position.center.latitude)
        settings.putDouble(CameraZoomKey, position.zoom)
    }

    private fun restoreCamera(): CameraPosition? {
        val longitude = settings.getDoubleOrNull(CameraLongitudeKey) ?: return null
        val latitude = settings.getDoubleOrNull(CameraLatitudeKey) ?: return null
        val zoom = settings.getDoubleOrNull(CameraZoomKey) ?: return null
        val bounds = MontrealBrowsingBounds
        if (longitude !in bounds.west..bounds.east || latitude !in bounds.south..bounds.north || zoom !in 0.0..20.0) {
            return null
        }
        return CameraPosition(center = Position(longitude, latitude), zoom = zoom)
    }

    private fun now() = Clock.System.now().toEpochMilliseconds()
}

@OptIn(ExperimentalForeignApi::class)
@Composable
internal fun rememberIosPlannerMapSession(): IosPlannerMapSession {
    val session = remember { IosPlannerMapSession() }
    var started by remember { mutableStateOf(false) }
    LifecycleStartEffect(session) {
        session.resume()
        started = true
        onStopOrDispose {
            started = false
            session.pause()
        }
    }
    LaunchedEffect(session, started) {
        if (started) {
            while (true) {
                val enabled = withContext(Dispatchers.Default) { CLLocationManager.locationServicesEnabled() }
                session.setServicesEnabled(enabled)
                session.expireRequests()
                delay(1_000)
            }
        }
    }
    LaunchedEffect(session) {
        session.headingSubscribers.collect { session.setHeadingWanted(it > 0) }
    }
    DisposableEffect(session) {
        onDispose { session.close() }
    }
    return session
}
