/*
 * Main author(s): Caio (98%)
 * AI-generated: ~95% (source: ML4B decision log M4B-A3; README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~88% of the lines
 */

package com.example.rnd_transit_mtl.data.location

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import rnd_transit_mtl.shared.generated.resources.*

/**
 * Keeps the app running as a location foreground service while the user shares their position
 * on a group trip (#90), so tracking continues with the screen off or another app open. It does
 * no tracking itself: the app's location session keeps collecting while it runs, and the
 * group-location pipeline keeps sending. The ongoing notification tells the user their location
 * is shared; tapping it opens the app, where Stop sharing is.
 */
class GroupTripLocationService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = notification(this)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: RuntimeException) {
            // Android refuses a location service without location permission, or from the background.
            // Sharing then continues only while the app is open.
            stopSelf()
        }
        // If Android kills the process, the trip state is gone too: don't restart on its own.
        return START_NOT_STICKY
    }

    internal companion object {
        private const val CHANNEL_ID = "group_trip_location"
        private const val NOTIFICATION_ID = 9_001

        /**
         * Starts the service, if the app has location permission.
         *
         * @param context Any context of the app.
         * @return True if the service was started; false if location permission is missing or Android
         * refused, so the caller retries later.
         */
        fun start(context: Context): Boolean {
            val permitted = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                .any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
            if (!permitted) return false
            val intent = Intent(context, GroupTripLocationService::class.java)
            return runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
                else context.startService(intent)
            }.isSuccess
        }

        /**
         * Stops the service; nothing happens if it isn't running.
         *
         * @param context Any context of the app.
         */
        fun stop(context: Context) {
            context.stopService(Intent(context, GroupTripLocationService::class.java))
        }

        private fun notification(context: Context): Notification {
            // Compose resources are read with a suspend call; these are small local reads.
            val (channelName, channelDescription, title, text) = runBlocking {
                listOf(
                    getString(Res.string.notify_channel),
                    getString(Res.string.notify_channel_description),
                    getString(Res.string.notify_title),
                    getString(Res.string.notify_text),
                )
            }
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                PendingIntent.getActivity(
                    context, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            }
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java)
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, channelName, NotificationManager.IMPORTANCE_LOW).apply {
                        description = channelDescription
                    },
                )
                Notification.Builder(context, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(context)
            }
            return builder
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle(title)
                .setContentText(text)
                .setOngoing(true)
                .setContentIntent(open)
                .build()
        }
    }
}

/**
 * Android [BackgroundTracking]: runs [GroupTripLocationService] and keeps the location session
 * collecting while the app is in the background. A start blocked by missing location permission is
 * retried through [onLocationPermissionChanged].
 *
 * @param context Application context.
 * @param setSessionTracking Tells the location session to keep collecting after the app stops.
 * @param askNotificationPermission Asks once for permission to show the ongoing notification
 * (Android 13+); the service runs either way.
 */
internal class AndroidBackgroundTracking(
    private val context: Context,
    setSessionTracking: (Boolean) -> Unit,
    private val askNotificationPermission: () -> Unit,
) : BackgroundTracking {
    private val controller = BackgroundTrackingController(
        startService = { GroupTripLocationService.start(context) },
        stopService = { GroupTripLocationService.stop(context) },
        onActiveChanged = { active ->
            setSessionTracking(active)
            if (active && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                askNotificationPermission()
            }
        },
    )

    override fun keepTracking(active: Boolean) = controller.keepTracking(active)

    /** Call when location permission may have changed: a start it blocked is retried. */
    fun onLocationPermissionChanged() = controller.retry()
}
