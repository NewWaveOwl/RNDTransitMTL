package com.example.rnd_transit_mtl.View.compass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rnd_transit_mtl.ViewModels.compass.compassFreshnessTicks
import com.example.rnd_transit_mtl.ViewModels.compass.freshDegrees
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.model.geo.normalizeBearing
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt
import kotlin.time.Clock

/** Shows the device compass for an external launch, independent of any active trip. */
@Composable
fun ExternalCompassScreen(onReturn: () -> Unit, returnHeading: ((String) -> Unit)? = null) {
    val headings = LocalCompassHeadings.current
    val sample by headings.collectAsStateWithLifecycle(initialValue = null)
    val clock = remember { compassFreshnessTicks().map { Clock.System.now().toEpochMilliseconds() } }
    val now by clock.collectAsStateWithLifecycle(initialValue = Clock.System.now().toEpochMilliseconds())
    val degrees = remember(sample, now) {
        sample.freshDegrees(Clock.System.now().toEpochMilliseconds())?.let(::normalizeBearing)
    }
    val permission = LocalBrowserCompassPermission.current
    val location = LocalPlannerLocation.current

    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("RND Transit MTL", style = MaterialTheme.typography.labelLarge)
                Text("Compass", style = MaterialTheme.typography.headlineMedium)
                CompassDial(degrees?.toFloat(), Modifier.size(220.dp))
                Text(degrees?.let { "${it.roundToInt() % 360}°" } ?: NoCompassHeading)
                if (permission != null) {
                    Button(onClick = permission) { Text("Enable compass") }
                } else if (degrees == null && location != null) {
                    Button(onClick = { location.request() }) { Text("Enable location") }
                }
                Button(onClick = {
                    if (returnHeading == null) {
                        onReturn()
                    } else {
                        val current = sample.freshDegrees(Clock.System.now().toEpochMilliseconds())
                        returnHeading(current?.let { normalizeBearing(it).toString() } ?: NoCompassHeading)
                    }
                }) {
                    Text(if (returnHeading == null) "Back" else "Return to CompassRemote")
                }
            }
        }
    }
}

private const val NoCompassHeading = "Compass heading is unavailable."
