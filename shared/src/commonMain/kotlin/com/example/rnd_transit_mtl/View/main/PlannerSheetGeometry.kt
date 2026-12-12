package com.example.rnd_transit_mtl.View.main

import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.Saver
import com.example.rnd_transit_mtl.View.main.components.PlannerDragStripHeight

// Layout settings — Figma reference coordinates (800 px reference height) and short-window cap.
// Drag-strip height is defined in View/main/components/PlannerSheetDragHandle.kt.
private const val PlannerReferenceViewportHeight = 800f
private const val PlannerMainSheetTop = 400f
private const val PlannerPreferencesSheetTop = 100f
private const val PlannerShortWindowTopFraction = 0.3f
private const val PlannerGoCollapsedGap = 10f
private const val PlannerGoPreferencesGap = 12f
private const val PlannerMinimumFlingDpPerSecond = 180f
private const val PlannerMaximumFlingDpPerSecond = 1400f
private const val PlannerFlingTravelSeconds = 0.105f

internal const val PLANNER_SHEET_ANIMATION_DURATION_MILLIS = 420
internal const val PLANNER_SHEET_FLING_MILLIS = 330

internal fun plannerSheetFlingTarget(
    expansion: Float,
    rangePx: Float,
    velocityPxPerSecond: Float,
    density: Float,
): Float {
    if (rangePx <= 0f || kotlin.math.abs(velocityPxPerSecond) < PlannerMinimumFlingDpPerSecond * density) {
        return expansion
    }
    val maxVelocity = PlannerMaximumFlingDpPerSecond * density
    val travel = velocityPxPerSecond.coerceIn(-maxVelocity, maxVelocity) * PlannerFlingTravelSeconds
    return (expansion - travel / rangePx).coerceIn(0f, 1f)
}

/** Main is the initial overview. Routes remains readable in saved planner state from older builds. */
internal enum class PlannerSheetPosition { Main, Routes, Preferences, Collapsed }

internal val PlannerSheetExpansionSaver = Saver<MutableFloatState, Any>(
    save = { it.floatValue },
    restore = { saved ->
        mutableFloatStateOf(when (saved) {
            is Float -> saved
            PlannerSheetPosition.Preferences -> 1f
            PlannerSheetPosition.Collapsed -> 0f
            else -> Float.NaN
        })
    },
)

/**
 * Pixel positions of the initial overview and the two gesture endpoints.
 *
 * @property collapsed Bottom stop offset in pixels leaving the drag handle visible.
 * @property main Initial planner overview offset in pixels.
 * @property preferences Top expanded stop offset in pixels.
 * @property scalePx Pixels per Figma reference unit, including density and responsive width scaling.
 */
internal data class PlannerSheetGeometry(
    val collapsed: Float,
    val main: Float,
    val preferences: Float,
    val scalePx: Float,
) {
    /**
     * Interpolates the Figma spacing so GO follows the handle continuously.
     *
     * @param offset Current sheet-handle offset in pixels.
     * @return Vertical gap in pixels between GO and the sheet handle.
     */
    fun goGap(offset: Float): Float {
        val fraction = ((offset - preferences) / (collapsed - preferences).coerceAtLeast(1f)).coerceIn(0f, 1f)
        return (PlannerGoPreferencesGap + (PlannerGoCollapsedGap - PlannerGoPreferencesGap) * fraction) * scalePx
    }
}

/**
 * Fits the handle positions in the safe viewport, preserving usable space on short windows.
 *
 * @param heightPx Available viewport height in pixels.
 * @param scalePx Pixels per Figma reference unit, including density and responsive width scaling.
 * @param topInsetPx Space above planner controls for system UI.
 * @return Calculated sheet stop anchors and scale factor.
 */
internal fun plannerSheetGeometry(heightPx: Float, scalePx: Float, topInsetPx: Float = 0f): PlannerSheetGeometry {
    val top = topInsetPx + (PlannerPreferencesSheetTop * scalePx)
        .coerceAtMost((heightPx - topInsetPx) * PlannerShortWindowTopFraction)
    // Leave the handle visible at the bottom so the preferences can be reopened.
    val remaining = (heightPx - top).coerceAtLeast(1f)
    val main = top + remaining * (
        (PlannerMainSheetTop - PlannerPreferencesSheetTop) /
            (PlannerReferenceViewportHeight - PlannerPreferencesSheetTop)
    )
    return PlannerSheetGeometry(
        collapsed = (heightPx - PlannerDragStripHeight.value * scalePx).coerceAtLeast(main),
        main = main,
        preferences = top,
        scalePx = scalePx,
    )
}
