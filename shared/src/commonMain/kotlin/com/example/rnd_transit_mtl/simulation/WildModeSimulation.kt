package com.example.rnd_transit_mtl.simulation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.rnd_transit_mtl.data.generation.WildExploration
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.state.trip.TRIP_SIMULATION_DURATION_MILLIS
import kotlin.math.roundToInt

/** Plays the exploration's direction line without writing to the trip store. */
internal class WildModeSimulation {
    private val progress = Animatable(0f)
    var isPlaying by mutableStateOf(false)
        private set
    val label: String
        get() = when {
            isPlaying -> "Pause simulation"
            progress.value == 1f -> "Replay simulation"
            else -> "Simulate trip"
        }

    fun toggle() { isPlaying = !isPlaying }

    fun pause() { isPlaying = false }

    suspend fun play() {
        if (progress.value == 1f) progress.snapTo(0f)
        val remainingMillis = ((1f - progress.value) * TRIP_SIMULATION_DURATION_MILLIS).roundToInt()
        progress.animateTo(1f, tween(remainingMillis, easing = LinearEasing))
        pause()
    }

    fun position(exploration: WildExploration): GeoPoint {
        val start = exploration.origin.point
        val end = exploration.destination
        val fraction = progress.value
        return GeoPoint(
            start.latitude + (end.latitude - start.latitude) * fraction,
            start.longitude + (end.longitude - start.longitude) * fraction,
        )
    }
}
