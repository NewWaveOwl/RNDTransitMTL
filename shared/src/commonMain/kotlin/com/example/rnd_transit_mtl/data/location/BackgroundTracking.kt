/*
 * Main author(s): Caio (98%)
 * AI-generated: 100% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~98% of the lines
 */

package com.example.rnd_transit_mtl.data.location

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Keeps the platform reading the user's position while the app is in the background, so a
 * group trip's location sharing continues with the screen off (#90). On Android this runs a
 * location foreground service with an ongoing notification; other platforms provide none.
 */
internal fun interface BackgroundTracking {
    /**
     * @param active True while the user's position must keep going to the group.
     */
    fun keepTracking(active: Boolean)
}

/**
 * Starts the platform's background service while tracking is wanted, and retries a start that was
 * blocked, for example because location permission was only granted later in the trip
 * (PR #124 review). Platform-independent so it can be tested.
 *
 * @param startService Tries to start the service; returns true if it started.
 * @param stopService Stops the service.
 * @param onActiveChanged Told whenever tracking is turned on or off.
 */
internal class BackgroundTrackingController(
    private val startService: () -> Boolean,
    private val stopService: () -> Unit,
    private val onActiveChanged: (Boolean) -> Unit = {},
) : BackgroundTracking {
    private var active = false
    private var running = false

    override fun keepTracking(active: Boolean) {
        if (active == this.active) return
        this.active = active
        onActiveChanged(active)
        if (active) {
            running = startService()
        } else {
            stopService()
            running = false
        }
    }

    /** Starts the service if tracking is wanted but an earlier start was blocked. */
    fun retry() {
        if (active && !running) running = startService()
    }
}

/** The platform's background tracking, or null where there is none (desktop, web, tests). */
internal val LocalBackgroundTracking = staticCompositionLocalOf<BackgroundTracking?> { null }
