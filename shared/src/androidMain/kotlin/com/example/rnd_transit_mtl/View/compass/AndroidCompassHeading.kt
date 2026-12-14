/*
 * Main author(s): Jimmy (99%)
 * AI-generated: ~75% (source: Jimmy ML4B AI usage summary; README ML3 contribution table)
 * Not counted as human-written code: AI level-up (compass #116) and mockup-based UI (#79), ~47% of the lines
 */

package com.example.rnd_transit_mtl.View.compass

import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.view.Surface
import android.view.View
import com.example.rnd_transit_mtl.ViewModels.compass.CompassHeading
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.geo.normalizeBearing
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

private val LowAccuracyThresholdRadians = (Math.PI / 6).toFloat()
private const val PreferredHeadingGraceNanos = 500_000_000L

internal enum class AndroidHeadingAccuracy {
    Accurate, Unknown, Low;

    fun priority(primary: Boolean): Int = when {
        this == Accurate && primary -> 3
        this == Accurate -> 2
        primary -> 1
        // An unknown fallback cannot hide a live primary sensor's warning.
        else -> 0
    }
}

internal fun androidHeadingAccuracy(errorRadians: Float?): AndroidHeadingAccuracy = when {
    errorRadians == null || errorRadians < 0f || !errorRadians.isFinite() -> AndroidHeadingAccuracy.Unknown
    errorRadians > LowAccuracyThresholdRadians -> AndroidHeadingAccuracy.Low
    else -> AndroidHeadingAccuracy.Accurate
}

/**
 * Listens for north-referenced rotation vectors while the flow is collected.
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
    if (manager == null) {
        close()
        return@callbackFlow
    }

    val rotationMatrix = FloatArray(9)
    val remappedMatrix = FloatArray(9)
    val orientation = FloatArray(3)
    val listener = object : SensorEventListener {
        private val lastSampleNanos = mutableMapOf<Int, Long>()
        private var lastAcceptedAtNanos = 0L
        private var lastPriority = 0
        private var declinationPoint: GeoPoint? = null
        private var declination = 0f

        override fun onSensorChanged(event: SensorEvent) {
            val sensorType = event.sensor.type
            val primary = sensorType == Sensor.TYPE_ROTATION_VECTOR
            // Android reports -1 when no heading error estimate is available.
            val accuracy = androidHeadingAccuracy(event.values.getOrNull(4))
            val priority = accuracy.priority(primary)
            val nowNanos = SystemClock.elapsedRealtimeNanos()
            val ageNanos = nowNanos - event.timestamp
            if (ageNanos !in 0..2_000_000_000L) return
            if (event.timestamp <= (lastSampleNanos[sensorType] ?: Long.MIN_VALUE)) return
            lastSampleNanos[sensorType] = event.timestamp
            if (priority < lastPriority && nowNanos - lastAcceptedAtNanos < PreferredHeadingGraceNanos) return
            val point = currentFix()?.point ?: return
            val displayRotation = view.display?.rotation ?: return

            // Sensor timestamps use elapsed realtime. Preserve the sample's age in UTC.
            val measuredAtMillis = System.currentTimeMillis() - ageNanos / 1_000_000L
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            if (!remapForDisplay(rotationMatrix, displayRotation, remappedMatrix)) return
            val azimuthRadians = SensorManager.getOrientation(remappedMatrix, orientation)[0]
            if (!azimuthRadians.isFinite()) return

            if (point != declinationPoint) {
                declination = GeomagneticField(
                    point.latitude.toFloat(),
                    point.longitude.toFloat(),
                    0f,
                    measuredAtMillis,
                ).declination
                declinationPoint = point
            }
            val trueHeading = normalizeBearing(Math.toDegrees(azimuthRadians.toDouble()) + declination)
            if (!trueHeading.isFinite()) return
            lastAcceptedAtNanos = nowNanos
            lastPriority = priority
            trySend(CompassHeading(trueHeading, measuredAtMillis, reliable = true, lowAccuracy = accuracy == AndroidHeadingAccuracy.Low))
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
    }

    // Geomagnetic rotation vectors can provide magnetic north on devices without a usable
    // gyroscope-backed rotation vector. Keep both registered so a quiet primary can recover.
    val registered = listOf(Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        .mapNotNull { manager.getDefaultSensor(it) }
        .map { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
        .any { it }
    if (!registered) {
        close()
        return@callbackFlow
    }
    awaitClose { manager.unregisterListener(listener) }
}.conflate()

/** Aligns the device's rotation matrix with the current display's X and Y axes. */
private fun remapForDisplay(
    rotationMatrix: FloatArray,
    displayRotation: Int,
    remappedMatrix: FloatArray,
): Boolean {
    val (xAxis, yAxis) = when (displayRotation) {
        Surface.ROTATION_0 -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
        Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
        Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
        else -> return false
    }
    return SensorManager.remapCoordinateSystem(rotationMatrix, xAxis, yAxis, remappedMatrix)
}
