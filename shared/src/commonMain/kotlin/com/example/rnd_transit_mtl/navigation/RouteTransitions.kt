package com.example.rnd_transit_mtl.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import com.example.rnd_transit_mtl.ui.global_ui_ellements.transitions.GO_TRIP_TRANSITION_MILLIS

// Animation settings — milliseconds for lateral slides between the planner map and secondary tabs.
// Planner/trip handoff timing is defined in ui/global_ui_ellements/transitions/TripTransition.kt.
private const val PLANNER_TAB_SLIDE_DURATION_MILLIS = 480
private const val COMPASS_NAVIGATION_MILLIS = 480
internal const val PLANNER_MAP_CONTENT_KEY = "planner-map"
internal const val TRIP_MAP_CONTENT_KEY_PREFIX = "current-trip-map:"
internal val COMPASS_CONTENT_KEY = CompassScreenKey.toString()

/** Selects the coordinated map crossfade, tab slide, or standard horizontal slide transition. */
internal fun AnimatedContentTransitionScope<*>.routerTransition(
    from: Any?,
    to: Any?,
    sharedLiveMap: Boolean,
    hostedMap: Boolean,
    mobileCompass: Boolean,
    isPop: Boolean,
): ContentTransform = when {
    mobileCompass && (from == COMPASS_CONTENT_KEY || to == COMPASS_CONTENT_KEY) ->
        compassSlide(enteringCompass = to == COMPASS_CONTENT_KEY, isPop = isPop)

    isPlannerToTripTransition(from, to) || (sharedLiveMap && isPlannerMapTransition(from, to)) ->
        EnterTransition.None togetherWith ExitTransition.None

    isPlannerMapTransition(from, to) ->
        // Returning to the planner crossfades over the stationary map.
        (EnterTransition.None togetherWith fadeOut(tween(GO_TRIP_TRANSITION_MILLIS))).apply {
            targetContentZIndex = -1f
        }

    from == PLANNER_MAP_CONTENT_KEY || to == PLANNER_MAP_CONTENT_KEY ->
        plannerTabSlide(enteringPlanner = to == PLANNER_MAP_CONTENT_KEY, hostedMap = hostedMap)

    isPop ->
        slideInHorizontally(initialOffsetX = { -it }) togetherWith slideOutHorizontally(targetOffsetX = { it })

    else ->
        slideInHorizontally(initialOffsetX = { it }) togetherWith slideOutHorizontally(targetOffsetX = { -it })
}

/** Slides the opaque Compass over the parked route, then reverses when returning to it. */
private fun AnimatedContentTransitionScope<*>.compassSlide(enteringCompass: Boolean, isPop: Boolean): ContentTransform {
    val slide = tween<IntOffset>(COMPASS_NAVIGATION_MILLIS, easing = FastOutSlowInEasing)
    return if (enteringCompass) {
        slideInHorizontally(slide) { it } togetherWith
            if (isPop) slideOutHorizontally(slide) { -it } else ExitTransition.KeepUntilTransitionsFinished
    } else {
        val enter = if (isPop) EnterTransition.None else slideInHorizontally(slide) { -it }
        enter togetherWith slideOutHorizontally(slide) { it }
    }
}

private fun isPlannerMapTransition(initialKey: Any?, targetKey: Any?): Boolean =
    (initialKey == PLANNER_MAP_CONTENT_KEY &&
        targetKey is String && targetKey.startsWith(TRIP_MAP_CONTENT_KEY_PREFIX)) ||
        (targetKey == PLANNER_MAP_CONTENT_KEY &&
            initialKey is String && initialKey.startsWith(TRIP_MAP_CONTENT_KEY_PREFIX))

private fun isPlannerToTripTransition(initialKey: Any?, targetKey: Any?): Boolean =
    initialKey == PLANNER_MAP_CONTENT_KEY &&
        targetKey is String && targetKey.startsWith(TRIP_MAP_CONTENT_KEY_PREFIX)

private fun plannerTabSlide(enteringPlanner: Boolean, hostedMap: Boolean): ContentTransform {
    val slide = tween<IntOffset>(durationMillis = PLANNER_TAB_SLIDE_DURATION_MILLIS, easing = FastOutSlowInEasing)
    return if (enteringPlanner) {
        (EnterTransition.None togetherWith slideOutHorizontally(slide) { it }).apply {
            targetContentZIndex = -1f
        }
    } else {
        val exit = if (hostedMap) ExitTransition.None else slideOutHorizontally(slide) { -it }
        slideInHorizontally(slide) { it } togetherWith exit
    }
}
