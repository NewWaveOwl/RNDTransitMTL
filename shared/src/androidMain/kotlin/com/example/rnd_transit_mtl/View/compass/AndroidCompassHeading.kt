package com.example.rnd_transit_mtl.View.compass

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.view.View
import com.example.rnd_transit_mtl.ViewModels.compass.CompassHeading
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/**
 * Listens for rotation-vector samples while Compass collects the flow.
 *
 * @param view View used to resolve the sensor service and the current display rotation.
 * @param currentFix Latest accepted fix from the shared Android map session.
 */
internal fun androidCompassHeadings(
    view: View,
    currentFix: () -> LocationUpdate.Fix?,
): Flow<CompassHeading?> = callbackFlow {
    trySend(null)
    val manager = view.context.getSystemService(SensorManager::class.java)
    val sensor = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    if (manager == null || sensor == null) {
        close()
        return@callbackFlow
    }

    val rotationMatrix = FloatArray(9)
    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val fix = currentFix()
            val displayRotation = view.display?.rotation
            if (event.accuracy < SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM ||
                fix == null || displayRotation == null
            ) {
                trySend(null)
                return
            }

            // Sensor timestamps use elapsed realtime. Preserve the sample's age in UTC.
            val ageNanos = SystemClock.elapsedRealtimeNanos() - event.timestamp
            if (ageNanos < 0) {
                trySend(null)
                return
            }
            val measuredAtMillis = System.currentTimeMillis() - ageNanos / 1_000_000L
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            val heading = trueNorthHeadingDegrees(rotationMatrix, displayRotation, fix.point, measuredAtMillis)
            trySend(heading?.let { CompassHeading(it, measuredAtMillis, reliable = true) })
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
            if (accuracy < SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM) trySend(null)
        }
    }

    if (!manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)) {
        close()
        return@callbackFlow
    }
    awaitClose { manager.unregisterListener(listener) }
}.conflate()

/**
 * Converts a rotation-vector matrix to the display's true-north heading in degrees.
 *
 * @param rotationMatrix Device-relative 3x3 rotation matrix.
 * @param displayRotation Current display rotation as a Surface.ROTATION_* value.
 * @param location Coordinates from the app's accepted location fix.
 * @param measuredAtMillis Heading measurement time in UTC milliseconds.
 * @return Heading clockwise from true north in [0, 360), or null if unavailable.
 */
@Suppress("UNUSED_PARAMETER")
private fun trueNorthHeadingDegrees(
    rotationMatrix: FloatArray,
    displayRotation: Int,
    location: GeoPoint,
    measuredAtMillis: Long,
): Double? {
    // TODO: Remap for display rotation, extract magnetic azimuth, then add local declination.
    // See docs/CompassBehavior.md for the axis pairs and expected result.
    return null
}
