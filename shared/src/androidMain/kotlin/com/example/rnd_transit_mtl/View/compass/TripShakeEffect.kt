/*
 * Main author(s): Jimmy (95%)
 * AI-generated: 100% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (compass #118), ~95% of the lines
 */

package com.example.rnd_transit_mtl.View.compass

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
internal actual fun TripShakeEffect(detector: ShakeDetector, onShake: () -> Unit) {
    val context = LocalContext.current
    val currentOnShake by rememberUpdatedState(onShake)

    LifecycleResumeEffect(context, detector) {
        val manager = context.getSystemService(SensorManager::class.java)
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        var listening = true
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (!listening) return
                val (x, y, z) = event.values
                if (detector.sample(event.timestamp / 1_000_000, x.toDouble(), y.toDouble(), z.toDouble())) {
                    currentOnShake()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        val registered = sensor != null &&
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)

        onPauseOrDispose {
            listening = false
            if (registered) manager.unregisterListener(listener)
            detector.pause()
        }
    }
}
