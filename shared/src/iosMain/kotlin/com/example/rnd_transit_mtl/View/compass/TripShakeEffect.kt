/*
 * Main author(s): Jimmy (92%)
 * AI-generated: 100% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (compass #118), ~92% of the lines
 */

package com.example.rnd_transit_mtl.View.compass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreMotion.CMMotionManager
import platform.Foundation.NSOperationQueue

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun TripShakeEffect(detector: ShakeDetector, onShake: () -> Unit) {
    val manager = remember { CMMotionManager() }
    val currentOnShake by rememberUpdatedState(onShake)

    LifecycleResumeEffect(manager, detector) {
        var listening = true
        manager.deviceMotionUpdateInterval = 0.02
        manager.startDeviceMotionUpdatesToQueue(NSOperationQueue.mainQueue) { motion, _ ->
            if (listening && motion != null) {
                val timeMs = (motion.timestamp * 1_000).toLong()
                val shaken = motion.userAcceleration.useContents {
                    // Core Motion reports acceleration in g. The detector expects m/s².
                    detector.sample(timeMs, x * 9.81, y * 9.81, z * 9.81)
                }
                if (shaken) currentOnShake()
            }
        }

        onPauseOrDispose {
            listening = false
            manager.stopDeviceMotionUpdates()
            detector.pause()
        }
    }
}
