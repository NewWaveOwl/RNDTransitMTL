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

/** The platform's background tracking, or null where there is none (desktop, web, tests). */
internal val LocalBackgroundTracking = staticCompositionLocalOf<BackgroundTracking?> { null }
