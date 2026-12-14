/*
 * Main author(s): Artiom (73%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl

import android.animation.ValueAnimator
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.rnd_transit_mtl.View.compass.CompassDeepLink
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.ProvideAndroidTransitMap

private const val TabletMinimumWidthDp = 600
private const val TrackerPackage = "com.example.achievementtracker"
private const val JournalPackage = "com.example.launcherapp_a4"

/**
 * Android entry activity for the shared transit application.
 */
class MainActivity : ComponentActivity() {
    private fun isTrustedTracker(): Boolean = isTrustedCaller(TrackerPackage)

    /** Trip history goes only to the Travel Journal launcher, signed with this app's certificate. */
    private fun isTrustedJournal(): Boolean = isTrustedCaller(JournalPackage)

    private fun isTrustedCaller(expectedPackage: String): Boolean =
        callingPackage == expectedPackage &&
            packageManager.checkSignatures(packageName, expectedPackage) == PackageManager.SIGNATURE_MATCH

    /**
     * Enables edge-to-edge display and hosts the shared application.
     *
     * @param savedInstanceState Previously saved activity state, or null for a new activity.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (resources.configuration.smallestScreenWidthDp in 1 until TabletMinimumWidthDp) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }

        val trackerRequest = intent.action == Intent.ACTION_VIEW &&
            intent.dataString == "rndtransit://achievements/history?sendResult=true"
        if (trackerRequest && !isTrustedTracker()) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        val historyRequest = intent.action == Intent.ACTION_VIEW &&
            intent.dataString == "rndtransit://launch/history/confirm"
        if (historyRequest && !isTrustedJournal()) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        val showStartup = !trackerRequest && !historyRequest && savedInstanceState == null &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled())
        val metadata = packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA).metaData
        val generationEndpoint = metadata?.getString("com.example.rnd_transit_mtl.GENERATION_ENDPOINT")
            ?.takeIf { it.isNotBlank() }
        val generationRequiresAuth = metadata?.getBoolean("com.example.rnd_transit_mtl.GENERATION_REQUIRES_AUTH", true)
            ?: true
        val compassLaunch = intent.data?.takeIf {
            intent.action == Intent.ACTION_VIEW && it.scheme == "rndtransit" && it.host == "launch"
        }?.path?.takeIf { it == "/compass" || it == "/compass/confirm" || it == "/compass/trip" }
        setContent {
            var mapReady by remember { mutableStateOf(false) }
            ProvideAndroidTransitMap(
                styleUrl = getString(R.string.map_style_url),
                onMapReady = { mapReady = true }
            ) {
                if (compassLaunch != null && compassLaunch != "/compass/trip") {
                    CompassDeepLink { heading ->
                        if (compassLaunch == "/compass/confirm") returnCompassHeading(heading)
                        else finish()
                    }
                } else Box(Modifier.fillMaxSize()) {
                    App(
                        generationEndpoint = generationEndpoint,
                        generationRequiresAuth = generationRequiresAuth,
                        achievementPreviewsEnabled = BuildConfig.DEBUG,
                        onAchievementResult = if (!trackerRequest) null else { data ->
                            if (data != null && isTrustedTracker()) {
                                setResult(RESULT_OK, Intent().putExtra("resultData", data))
                            }
                            finish()
                        },
                        onHistoryResult = if (!historyRequest) null else { data ->
                            if (data != null && isTrustedJournal()) {
                                setResult(RESULT_OK, Intent().putExtra("resultData", data))
                            }
                            finish()
                        },
                        onCompassTripHeading = if (compassLaunch == "/compass/trip") ::returnCompassHeading else null,
                    )
                    if (showStartup && compassLaunch == null) AnimatedStartupOverlay(readyToReveal = { mapReady })
                }
            }
        }
    }

    private fun returnCompassHeading(heading: Double?) {
        val result = heading?.toString() ?: "No compass heading was returned."
        setResult(RESULT_OK, Intent().putExtra("resultData", result))
        finish()
    }
}

/**
 * Previews the shared application inside Android Studio.
 */
@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
