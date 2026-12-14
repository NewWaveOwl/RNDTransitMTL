/*
 * Main author(s): Artiom (86%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.data.location

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Retains the last meaningful movement heading while stationary or inside GPS noise. */
internal class MovementHeading {
    var degrees by mutableStateOf(0f)
        private set
    private var anchor: LocationUpdate.Fix? = null

    fun receive(fix: LocationUpdate.Fix) {
        val previous = anchor
        if (previous == null) { anchor = fix; return }
        if (previous.point.distanceMetersTo(fix.point) < maxOf(3.0, minOf(15.0,
                maxOf(previous.accuracyMeters, fix.accuracyMeters)))) return
        degrees = previous.point.initialBearingDegreesTo(fix.point).toFloat()
        anchor = fix
    }
}
