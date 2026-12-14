/*
 * Main author(s): Artiom (90%)
 * AI-generated: ~50% (source: README ML3 contribution table)
 */

package com.example.rnd_transit_mtl.model.geo

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

internal val MontrealCenter = GeoPoint(latitude = 45.5019, longitude = -73.5673)

// Farthest CMM vertex from MontrealCenter in Québec's SDA 1:20,000 layer 4 (V2026-10).
// https://servicescarto.mern.gouv.qc.ca/pes/rest/services/Territoire/SDA_WMS/MapServer/4
private val farthestCmmPoint = GeoPoint(latitude = 45.98474970, longitude = -73.18629259)
private val montrealServiceRadiusMeters = MontrealCenter.distanceMetersTo(farthestCmmPoint) + 5_000.0

internal val MontrealBrowsingBounds = run {
    val angularRadius = montrealServiceRadiusMeters / GeoPoint.EARTH_RADIUS_METERS
    val latitudeOffset = angularRadius * 180.0 / PI
    val centerLatitude = MontrealCenter.latitude * PI / 180.0
    val longitudeOffset = asin(sin(angularRadius) / cos(centerLatitude)) * 180.0 / PI
    GeoBounds(
        north = MontrealCenter.latitude + latitudeOffset,
        south = MontrealCenter.latitude - latitudeOffset,
        west = MontrealCenter.longitude - longitudeOffset,
        east = MontrealCenter.longitude + longitudeOffset
    )
}

internal fun inMontrealServiceArea(point: GeoPoint): Boolean =
    MontrealCenter.distanceMetersTo(point) <= montrealServiceRadiusMeters
