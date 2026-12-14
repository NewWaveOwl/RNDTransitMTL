/*
 * Main author(s): Jimmy (90%)
 * AI-generated: ~90% (source: Jimmy ML4B AI usage summary; README ML3 contribution table)
 * Not counted as human-written code: AI level-up (compass #116), ~69% of the lines
 */

package com.example.rnd_transit_mtl.ViewModels.compass

import androidx.lifecycle.ViewModel
import com.example.rnd_transit_mtl.data.location.LOCATION_FIX_MAX_AGE_MILLIS
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.data.location.TRIP_ARRIVAL_TOLERANCE_METERS
import com.example.rnd_transit_mtl.data.location.TRIP_LOCATION_MAX_ACCURACY_METERS
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.geo.normalizeBearing
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Clock

private const val HeadingMaxAgeMillis = 2_000L
private const val FreshnessCheckIntervalMillis = 1_000L

/** A display-adjusted true-north azimuth and its measurement time in UTC milliseconds.
 *
 * A usable sample can still have a wide error estimate. Consumers opt in to those readings.
 */
internal data class CompassHeading(
    val degrees: Double,
    val timestampEpochMillis: Long,
    val reliable: Boolean,
    val lowAccuracy: Boolean = false,
)

internal fun CompassHeading?.freshDegrees(now: Long, allowLowAccuracy: Boolean = false): Double? = this?.takeIf {
    it.reliable && (allowLowAccuracy || !it.lowAccuracy) &&
        it.degrees.isFinite() && now - it.timestampEpochMillis in 0L..HeadingMaxAgeMillis
}?.degrees

internal fun compassFreshnessTicks(): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(FreshnessCheckIntervalMillis)
    }
}

/** Compass presentation for one active destination. */
internal sealed interface CompassState {
    data object NoActiveTrip : CompassState
    data object WaitingForLocation : CompassState
    data object PermissionRequired : CompassState
    data object LocationUnavailable : CompassState
    data object LocationStale : CompassState
    data object LowAccuracy : CompassState
    data class Arrived(val distanceMeters: Double) : CompassState

    /** North-up mode uses true north at the top of the dial. */
    data class Direction(
        val distanceMeters: Double,
        val pointerDegrees: Float,
        val northUp: Boolean,
        val lowHeadingAccuracy: Boolean = false,
    ) : CompassState
}

/**
 * Derives Compass state from current samples, including expiry when providers go quiet.
 *
 * @param nowEpochMillis UTC clock used for measurement age.
 */
internal class CompassViewModel(
    private val nowEpochMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {
    /**
     * Re-evaluates immediately on new samples and at regular intervals while collected.
     *
     * @param destination Saved destination for the current trip.
     * @param locations Latest position or provider status, including an initial value.
     * @param headings Latest reliable or unreliable heading, including an initial null if unavailable.
     */
    fun observe(
        destination: GeoPoint,
        locations: Flow<LocationUpdate?>,
        headings: Flow<CompassHeading?>,
        simulatedPositions: Flow<GeoPoint?> = flowOf(null),
    ): Flow<CompassState> {
        return combine(locations, headings, simulatedPositions, compassFreshnessTicks()) { location, heading, simulated, _ ->
            val now = nowEpochMillis()
            val deviceHeading = heading.freshDegrees(now, allowLowAccuracy = true)
            val lowHeadingAccuracy = deviceHeading != null && heading?.lowAccuracy == true
            if (simulated != null) directionFrom(simulated, destination, deviceHeading, lowHeadingAccuracy)
            else calculate(destination, location, deviceHeading, lowHeadingAccuracy, now)
        }.distinctUntilChanged()
    }

    private fun calculate(
        destination: GeoPoint,
        location: LocationUpdate?,
        deviceHeading: Double?,
        lowHeadingAccuracy: Boolean,
        now: Long,
    ): CompassState {
        when (location) {
            null -> return CompassState.WaitingForLocation
            LocationUpdate.PermissionDenied -> return CompassState.PermissionRequired
            LocationUpdate.Unavailable -> return CompassState.LocationUnavailable
            is LocationUpdate.Fix -> Unit
        }
        val measuredAt = location.timestampEpochMillis ?: return CompassState.WaitingForLocation
        val locationAge = now - measuredAt
        if (locationAge < 0) return CompassState.WaitingForLocation
        if (locationAge > LOCATION_FIX_MAX_AGE_MILLIS) return CompassState.LocationStale
        if (location.accuracyMeters > TRIP_LOCATION_MAX_ACCURACY_METERS) return CompassState.LowAccuracy

        return directionFrom(location.point, destination, deviceHeading, lowHeadingAccuracy)
    }

    private fun directionFrom(
        position: GeoPoint,
        destination: GeoPoint,
        deviceHeading: Double?,
        lowHeadingAccuracy: Boolean,
    ): CompassState {
        val distance = position.distanceMetersTo(destination)
        if (distance <= TRIP_ARRIVAL_TOLERANCE_METERS) return CompassState.Arrived(distance)

        val pointer = normalizeBearing(
            position.initialBearingDegreesTo(destination) - (deviceHeading ?: 0.0),
        ).toFloat()
        return CompassState.Direction(
            distance,
            pointer,
            northUp = deviceHeading == null,
            lowHeadingAccuracy = lowHeadingAccuracy,
        )
    }
}
