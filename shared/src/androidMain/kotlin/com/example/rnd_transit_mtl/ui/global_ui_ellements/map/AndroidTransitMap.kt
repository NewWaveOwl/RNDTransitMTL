package com.example.rnd_transit_mtl.ui.global_ui_ellements.map

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.rnd_transit_mtl.data.location.AndroidBackgroundTracking
import com.example.rnd_transit_mtl.data.location.LocalBackgroundTracking
import android.net.ConnectivityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.UiComposable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import com.example.rnd_transit_mtl.View.compass.androidCompassHeadings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.shareIn
import org.maplibre.compose.map.AndroidRenderMode
import org.maplibre.compose.map.MapUiOptions

// Texture rendering lets the retained map respect clipping and opacity when parked.
private val SharedMapUiOptions = MapUiOptions(MapUiOptions.Standard) { renderMode = AndroidRenderMode.Texture }

/**
 * Supplies the live Android MapLibre renderer and shared planner location session.
 *
 * @param styleUrl MapLibre style URL; can be overridden by the Android host.
 * @param onMapReady Called once the shared map style and viewport have rendered their first frame.
 * @param content Application content rendered with [LocalTransitMap] and [LocalPlannerLocation] provided.
 */
@Composable
@UiComposable
fun ProvideAndroidTransitMap(
    styleUrl: String,
    onMapReady: () -> Unit = {},
    content: @Composable @UiComposable () -> Unit,
) {
    if (LocalInspectionMode.current) {
        content()
    } else {
        val session = rememberAndroidPlannerMapSession()
        val view = LocalView.current
        val scope = rememberCoroutineScope()
        val compassHeadings = remember(view, session, scope) {
            androidCompassHeadings(view) { session.fix }
                .shareIn(scope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), replay = 1)
        }
        // Group trips keep sharing the position with the screen off (#90).
        val context = LocalContext.current.applicationContext
        val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
        val backgroundTracking = remember(session, context) {
            AndroidBackgroundTracking(
                context = context,
                setSessionTracking = { session.keepTrackingInBackground = it },
                askNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
            )
        }
        // Location permission granted mid-trip: start the background service a missing permission blocked.
        LaunchedEffect(backgroundTracking, session.permitted) {
            if (session.permitted) backgroundTracking.onLocationPermissionChanged()
        }
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        CompositionLocalProvider(LocalBackgroundTracking provides backgroundTracking) {
            ProvideMobileTransitMap(
                styleUrl = styleUrl,
                session = session,
                compassHeadings = compassHeadings,
                uiOptions = SharedMapUiOptions,
                hasNetwork = { connectivity.activeNetwork != null },
                onMapReady = onMapReady,
                content = content,
            )
        }
    }
}
