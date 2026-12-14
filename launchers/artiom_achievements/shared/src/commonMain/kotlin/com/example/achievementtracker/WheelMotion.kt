/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

package com.example.achievementtracker

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import kotlin.math.abs

// Compose samples each tween at elapsed frame time, including time lost to dropped frames.
// A swipe already has momentum, so it should decelerate immediately on release.
internal val wheelTap = tween<Float>(durationMillis = 820, easing = FastOutSlowInEasing)
internal val wheelSnap = tween<Float>(durationMillis = 700, easing = LinearOutSlowInEasing)

private fun smoothStep(value: Float): Float {
    val t = value.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal fun selectionWeight(offset: Float) = smoothStep(1f - abs(offset))

internal fun wheelScale(offset: Float) =
    .66f + .16f * smoothStep(2f - abs(offset)) + .36f * selectionWeight(offset)

// Move neighbouring icons outward to make space for the larger centre icon.
internal fun wheelShift(offset: Float) =
    .13f * offset.coerceIn(-1f, 1f) * smoothStep(2f - abs(offset))


// Measure in page widths from the middle of the viewport. Each tap belongs to the
// nearest painted icon, including its horizontal shift during an animation.
internal fun wheelTapOffset(touch: Float, fraction: Float): Int =
    (-3..3).minBy { index ->
        val offset = index - fraction
        abs(touch - offset - wheelShift(offset))
    }
