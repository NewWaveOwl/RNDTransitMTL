/*
 * Main author(s): Jimmy (89%)
 * AI-generated: ~50% (source: Jimmy ML4B AI usage summary; README ML3 contribution table)
 */

package com.example.rnd_transit_mtl.View.compass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.rnd_transit_mtl.ViewModels.compass.CompassFeedbackTracker
import com.example.rnd_transit_mtl.ViewModels.compass.CompassState
import com.example.rnd_transit_mtl.model.ids.TripId
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.mapNotNull

private const val CompassSoundKey = "compassSoundEnabled"

internal class CompassSoundPreference(private val settings: Settings = Settings()) {
    var enabled by mutableStateOf(settings.getBoolean(CompassSoundKey, defaultValue = true))
        private set

    fun updateEnabled(enabled: Boolean) {
        settings.putBoolean(CompassSoundKey, enabled)
        this.enabled = enabled
    }
}

internal val LocalCompassSoundPreference = staticCompositionLocalOf<CompassSoundPreference?> { null }
internal val LocalCompassSound = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
internal expect fun rememberCompassSound(): () -> Unit

internal class CompassTripFeedback(val tripId: TripId) {
    val tracker = CompassFeedbackTracker()
}

internal val LocalCompassTripFeedback = staticCompositionLocalOf<CompassTripFeedback?> { null }

internal class CompassFeedbackPresentation {
    val pulse = Animatable(0f)
    var guidance by mutableStateOf<CompassState?>(null)
}

internal val LocalCompassFeedbackPresentation = staticCompositionLocalOf<CompassFeedbackPresentation?> { null }
internal val LocalShowCompassArrivalDial = staticCompositionLocalOf { false }

@Composable
internal fun CompassFeedbackHost(
    activeTripId: TripId?,
    completedTripId: TripId?,
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    val trip = LocalCompassTripFeedback.current
    val presentation = remember(trip) { CompassFeedbackPresentation() }
    var showedActiveTrip by remember(trip) { mutableStateOf(false) }
    SideEffect {
        if (!visible) showedActiveTrip = false
        else if (trip != null && trip.tripId == activeTripId) showedActiveTrip = true
    }
    // Route tracking can commit completion before the last location reaches the dial.
    val justCompleted = showedActiveTrip && trip != null && trip.tripId == completedTripId && activeTripId == null
    val guidance by rememberUpdatedState(
        when {
            justCompleted -> CompassState.Arrived(0.0)
            activeTripId != null -> presentation.guidance
            else -> null
        },
    )
    val soundEnabled by rememberUpdatedState(LocalCompassSoundPreference.current?.enabled == true)
    val playSound by rememberUpdatedState(LocalCompassSound.current)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(trip, visible, lifecycle) {
        presentation.pulse.snapTo(0f)
        if (trip == null || !visible) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            presentation.pulse.snapTo(0f)
            snapshotFlow { guidance }
                .mapNotNull { state -> state?.let(trip.tracker::update) }
                .collectLatest {
                    if (soundEnabled) runCatching { playSound() }
                    presentation.pulse.snapTo(0f)
                    presentation.pulse.animateTo(0f, keyframes {
                        durationMillis = 500
                        1f at 130
                    })
                }
        }
    }
    CompositionLocalProvider(
        LocalCompassFeedbackPresentation provides presentation,
        LocalShowCompassArrivalDial provides justCompleted,
        content = content,
    )
}

@Composable
internal fun ReportCompassFeedbackState(state: CompassState) {
    val presentation = LocalCompassFeedbackPresentation.current ?: return
    SideEffect { presentation.guidance = state }
}
