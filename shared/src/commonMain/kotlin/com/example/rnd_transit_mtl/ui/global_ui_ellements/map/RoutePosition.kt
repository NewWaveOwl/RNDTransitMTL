/*
 * Main author(s): Artiom (67%), Caio (33%)
 * AI-generated: ~65% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~31% of the lines
 */

package com.example.rnd_transit_mtl.ui.global_ui_ellements.map

import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.trip.Trip

/**
 * Interpolates a geographic position along route [segments] at normalized [progress] (`0f..1f`).
 *
 * @param segments Consecutive WGS84 [GeoPoint] pairs (`latitude`, `longitude`) forming the route geometry.
 * @param distances Precomputed segment lengths in metres matching [segments] by index.
 * @param progress Normalized fraction along the total route length, clamped to `0f..1f`.
 * @return Interpolated WGS84 [GeoPoint] in decimal degrees, or null when [segments] is empty.
 */
internal fun positionAlongRoute(
    segments: List<Pair<GeoPoint, GeoPoint>>,
    distances: List<Double>,
    progress: Float,
): GeoPoint? {
    if (segments.isEmpty()) return null
    val fraction = progress.coerceIn(0f, 1f)
    if (fraction == 0f) return segments.first().first
    if (fraction == 1f) return segments.last().second
    var remaining = distances.sum() * fraction
    for ((index, segment) in segments.withIndex()) {
        val distance = distances[index]
        if (distance > 0.0 && remaining <= distance) {
            val (start, end) = segment
            val t = remaining / distance
            return GeoPoint(
                start.latitude + (end.latitude - start.latitude) * t,
                start.longitude + (end.longitude - start.longitude) * t,
            )
        }
        remaining -= distance
    }
    return segments.last().second
}

/**
 * Where trip simulation places the user at [progress] along this trip's route, the same
 * point the Android map draws. Shared with the group while simulating (#90).
 *
 * @param progress Normalized fraction along the route, clamped to `0f..1f`.
 * @return The simulated position, or null for a route without geometry.
 */
internal fun Trip.simulatedPosition(progress: Float): GeoPoint? {
    val segments = legs.flatMap { it.geometry.zipWithNext() }
    return positionAlongRoute(segments, segments.map { (from, to) -> from.distanceMetersTo(to) }, progress)
}
