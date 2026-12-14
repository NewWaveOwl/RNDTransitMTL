/*
 * Main author(s): Artiom (99%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.ui.global_ui_ellements.trip

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val MinimumFlingDpPerSecond = 180f
private const val MaximumFlingDpPerSecond = 1400f
private const val FlingTravelSeconds = 0.105f
private val FlingAnimation = tween<Float>(330, easing = CubicBezierEasing(0.18f, 0.57f, 0.45f, 1f))

internal fun tripSheetFlingTarget(
    expansion: Float,
    rangePx: Float,
    velocityPxPerSecond: Float,
    density: Float,
): Float {
    if (rangePx <= 0f || !velocityPxPerSecond.isFinite() ||
        abs(velocityPxPerSecond) < MinimumFlingDpPerSecond * density
    ) return expansion

    val maxVelocity = MaximumFlingDpPerSecond * density
    val travel = velocityPxPerSecond.coerceIn(-maxVelocity, maxVelocity) * FlingTravelSeconds
    return (expansion - travel / rangePx).coerceIn(0f, 1f)
}

@Composable
internal fun rememberTripSheetMotion(enabled: Boolean, rangePx: Float): TripSheetMotion {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    val motion = remember(scope, enabled, rangePx, density) {
        TripSheetMotion(scope, enabled, rangePx, density)
    }
    DisposableEffect(motion) { onDispose { motion.stop() } }
    return motion
}

internal class TripSheetMotion(
    private val scope: CoroutineScope,
    private val enabled: Boolean,
    private val rangePx: Float,
    private val density: Float,
) {
    private var animation: Job? = null

    fun stop() {
        animation?.cancel()
        animation = null
    }

    fun fling(start: Float, velocity: Float, setExpansion: (Float) -> Unit) {
        if (!enabled || scope.coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return
        val target = tripSheetFlingTarget(start, rangePx, velocity, density)
        if (target != start) moveTo(start, target, FlingAnimation, setExpansion)
    }

    fun moveTo(start: Float, target: Float, spec: AnimationSpec<Float>, setExpansion: (Float) -> Unit) {
        stop()
        animation = scope.launch {
            animate(start, target, animationSpec = spec) { value, _ -> setExpansion(value) }
        }
    }
}
