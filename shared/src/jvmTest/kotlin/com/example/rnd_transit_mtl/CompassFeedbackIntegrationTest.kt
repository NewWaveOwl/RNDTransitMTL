/*
 * Main author(s): Jimmy (87%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.rnd_transit_mtl.View.compass.CompassDial
import com.example.rnd_transit_mtl.View.compass.CompassFeedbackHost
import com.example.rnd_transit_mtl.View.compass.CompassSoundPreference
import com.example.rnd_transit_mtl.View.compass.CompassTripFeedback
import com.example.rnd_transit_mtl.View.compass.LocalCompassFeedbackPresentation
import com.example.rnd_transit_mtl.View.compass.LocalCompassSound
import com.example.rnd_transit_mtl.View.compass.LocalCompassSoundPreference
import com.example.rnd_transit_mtl.View.compass.LocalCompassTripFeedback
import com.example.rnd_transit_mtl.View.compass.ReportCompassFeedbackState
import com.example.rnd_transit_mtl.ViewModels.compass.CompassState
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.russhwolf.settings.PropertiesSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import java.io.File
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class CompassFeedbackIntegrationTest {
    @Test
    fun activeCompassPulsesWithSoundAndPulsesSilentlyAfterMuting() = runBlocking(Dispatchers.Main) {
        val tripId = TripId("feedback-trip")
        val feedback = CompassTripFeedback(tripId)
        val settings = PropertiesSettings(Properties())
        val preference = CompassSoundPreference(settings)
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this).apply {
                currentState = Lifecycle.State.RESUMED
            }
        }
        var guidance by mutableStateOf(CompassState.Direction(150.0, 90f, northUp = false))
        var active by mutableStateOf(true)
        var soundCount = 0
        var pulse = 0f
        val scene = ImageComposeScene(412, 412) {
            CompositionLocalProvider(
                LocalLifecycleOwner provides owner,
                LocalCompassTripFeedback provides feedback,
                LocalCompassSoundPreference provides preference,
                LocalCompassSound provides { soundCount++ },
            ) {
                CompassFeedbackHost(
                    activeTripId = tripId.takeIf { active },
                    completedTripId = tripId.takeUnless { active },
                    visible = true,
                ) {
                    if (active) ReportCompassFeedbackState(guidance)
                    pulse = LocalCompassFeedbackPresentation.current?.pulse?.value ?: 0f
                    Box(Modifier.fillMaxSize().background(TransitComplementary), contentAlignment = Alignment.Center) {
                        CompassDial(
                            directionDegrees = guidance.pointerDegrees.takeIf { active },
                            modifier = Modifier.size(340.dp),
                            northUp = false,
                        )
                    }
                }
            }
        }
        try {
            var frame = 0L
            suspend fun render(evidenceName: String? = null): Float {
                var peak = 0f
                var captured = false
                repeat(42) {
                    yield()
                    frame += 16_000_000L
                    scene.render(frame).use { image ->
                        peak = maxOf(peak, pulse)
                        if (evidenceName != null && !captured && pulse >= 0.85f) {
                            val evidence = File("build/compass-feedback-evidence", evidenceName)
                            evidence.parentFile.mkdirs()
                            image.encodeToData()!!.use { evidence.writeBytes(it.bytes) }
                            captured = true
                        }
                    }
                }
                return peak
            }

            assertEquals(0f, render())
            assertEquals(0, soundCount)
            guidance = guidance.copy(pointerDegrees = 0f)
            assertTrue(render("alignment-pulse.png") >= 0.85f)
            assertEquals(1, soundCount)

            preference.updateEnabled(false)
            assertFalse(CompassSoundPreference(settings).enabled)
            guidance = guidance.copy(distanceMeters = 115.0)
            assertTrue(render("muted-approach-pulse.png") >= 0.85f)
            assertEquals(1, soundCount)

            active = false
            assertTrue(render("muted-arrival-pulse.png") >= 0.85f)
            assertEquals(1, soundCount)
            assertEquals(0f, render())
        } finally {
            scene.close()
        }
    }
}
