/*
 * Main author(s): Jimmy (93%)
 * AI-generated: ~50% (source: Jimmy ML4B AI usage summary)
 */

@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.example.rnd_transit_mtl.View.compass

import com.example.rnd_transit_mtl.ViewModels.compass.CompassHeading
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlin.js.JsAny
import kotlin.time.Clock

internal fun browserCompassHeadings(): Flow<CompassHeading?> = callbackFlow<CompassHeading?> {
    trySend(null)
    val stop = watchBrowserCompass { degrees ->
        trySend(CompassHeading(degrees, Clock.System.now().toEpochMilliseconds(), reliable = true))
    }
    awaitClose { stopBrowserCompass(stop) }
}.buffer(Channel.CONFLATED)

internal fun browserCompassPermissionRequest(): (() -> Unit)? =
    if (browserCompassNeedsPermission()) ::requestBrowserCompassPermission else null

@JsFun("""() => window.DeviceOrientationEvent != null && typeof window.DeviceOrientationEvent.requestPermission === "function" """)
private external fun browserCompassNeedsPermission(): Boolean

@JsFun("() => { window.DeviceOrientationEvent.requestPermission().catch(() => {}); }")
private external fun requestBrowserCompassPermission()

@JsFun("""
(onHeading) => {
    const orientationEvent = window.DeviceOrientationEvent;
    if (!orientationEvent) return () => {};

    function onOrientation(event) {
        const compass = event.webkitCompassHeading;
        const heading = Number.isFinite(compass) && compass >= 0 &&
            !(event.webkitCompassAccuracy < 0)
            ? compass
            : event.absolute && Number.isFinite(event.alpha) ? -event.alpha : null;
        if (heading === null) return;
        const orientation = window.screen.orientation;
        const screenAngle = orientation != null && orientation.angle != null
            ? orientation.angle : (window.orientation != null ? window.orientation : 0);
        onHeading(heading + screenAngle);
    }

    window.addEventListener("deviceorientationabsolute", onOrientation);
    window.addEventListener("deviceorientation", onOrientation);

    return () => {
        window.removeEventListener("deviceorientationabsolute", onOrientation);
        window.removeEventListener("deviceorientation", onOrientation);
    };
}
""")
private external fun watchBrowserCompass(onHeading: (Double) -> Unit): JsAny

@JsFun("(stop) => stop()")
private external fun stopBrowserCompass(stop: JsAny)
