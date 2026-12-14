/*
 * Main author(s): Artiom (99%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: backend code, whole file
 */

package transit

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.time.Instant
import kotlin.math.sqrt

private const val ROUTE_SHAPE_WEIGHT = 0.40
internal const val PUZZLED_DETOUR_LIMIT = 3
private fun strongPuzzled(bias: Double) = (2 * bias - 1).coerceAtLeast(0.0)

/** Leave more of the user's time for the route itself as the preference moves toward Puzzled. */
internal val Request.puzzledDestinationScale: Double
    get() = 1.0 - 0.5 * routeShapeBias.coerceAtLeast(0.0)

internal fun itineraryLines(itinerary: JsonElement?, check: () -> Unit): List<List<Point>> =
    itinerary.field("legs").items().map {
        decodePolyline(it.field("legGeometry").field("points").text()!!, check)
    }

/** Compare each independently routed section to its own straight line, even on closed loops. */
internal fun shapeAdjustment(
    bias: Double, sections: List<List<List<Point>>>, check: () -> Unit, budgetUsed: Double = 0.0,
): Double {
    var routedMeters = 0.0
    var directMeters = 0.0
    for (section in sections) {
        directMeters += distance(section.first().first(), section.last().last())
        for (line in section) {
            for (index in 1 until line.size) {
                check()
                routedMeters += distance(line[index - 1], line[index])
            }
        }
    }
    if (routedMeters <= 0.0) return 0.0
    val winding = (1 - directMeters / routedMeters).coerceIn(0.0, 1.0)
    val weight = ROUTE_SHAPE_WEIGHT + 0.85 * strongPuzzled(bias) * budgetUsed
    return bias * weight * winding
}

/** Hidden street waypoints shape an outward section without adding exploration stops. */
internal suspend fun puzzledDetour(
    input: Request,
    direct: JsonObject,
    budgetSeconds: Long,
    side: Int,
    zones: FareZones,
    outwardPath: OutwardRoute,
    timeoutMillis: Long,
    roadPreference: MainRoads?,
    plan: suspend (Request, Instant) -> JsonObject,
): JsonObject? {
    if (input.routeShapeBias <= 0.0) return null
    // Only add a dedicated street detour when the user selected that mode.
    val streetMode = if ("walk" in input.modes) "walk" else if ("bike" in input.modes) "bike" else return null
    val directSeconds = direct["elapsedSeconds"].number()!!.toLong()
    val extra = (budgetSeconds - directSeconds) * input.routeShapeBias * 0.75
    if (extra < 25) return null
    val origin = direct.getValue("origin").jsonObject
    val target = direct.getValue("destination").jsonObject
    val from = point(origin["point"])
    val end = point(target["point"])
    val chord = distance(from, end)
    if (chord < 70) return null
    val strength = strongPuzzled(input.routeShapeBias)
    val speed = if (streetMode == "bike") input.bikeSpeedKmh / 3.6 else input.speed
    val secondsPerMetre = maxOf(1 / speed + 0.06, directSeconds / chord)
    fun offset(extraSeconds: Double): Double {
        val length = chord + extraSeconds / secondsPerMetre
        return sqrt(length * length - chord * chord) / 2
    }
    val usualWidth = offset(extra).coerceAtMost(chord * 0.95)
    val wide = offset(extra * (1 + 0.24 * strength)).coerceAtMost(chord * (0.95 + strength))
    val departure = Instant.parse(direct["departure"].text())
    val section = input.copy(origin = origin, destination = target, minutes = ((budgetSeconds + 59) / 60).toInt(),
        compareModes = false, roundTrip = false, interestZoneCount = 1)
    val context = currentCoroutineContext()
    val check = { context.ensureActive() }
    val before = shapeAdjustment(input.routeShapeBias, listOf(routeLines(direct, check)), check)
    val directions = listOf(side, -side)
    val patterns = buildList {
        if (strength > 0) {
            // Two points on opposite sides create an S-shaped route through the street network.
            for (scale in listOf(1.0, 0.75)) for (direction in directions) {
                val width = wide * scale * direction / 2
                add(listOf(returnOffset(from, end, width, 0.25), returnOffset(from, end, -width, 0.75)))
            }
            for (direction in directions) add(listOf(returnOffset(from, end, wide * direction)))
        }
        for (direction in directions) add(listOf(returnOffset(from, end, usualWidth * direction)))
    }
    var best: JsonObject? = null
    var bestScore = Double.NEGATIVE_INFINITY
    withTimeoutOrNull(timeoutMillis) {
        val check = { coroutineContext.ensureActive() }
        for (waypoints in patterns) {
            if (!waypoints.all(::inServiceArea)) continue
            val combined = try {
                routeThroughWaypoints(section, target, waypoints, streetMode, budgetSeconds, departure, plan)
            } catch (_: ProviderError) {
                break
            } ?: continue
            val total = combined["elapsedSeconds"].number()!!
            if (total <= directSeconds) continue
            val itinerary = routeItinerary(combined)
            // Validate the full wait and reject any repeated outbound segments across the joins.
            if (elapsed(itinerary, departure) == null ||
                !accepts(itinerary, section, end, zones, null, outwardPath = outwardPath, check = check)) continue
            val lines = listOf(routeLines(combined, check))
            if (shapeAdjustment(input.routeShapeBias, lines, check) <= before) continue
            val ratio = total / budgetSeconds
            val score = ratio + shapeAdjustment(input.routeShapeBias, lines, check, ratio) -
                (roadPreference?.penalty(listOf(itinerary), check) ?: 0.0)
            // The more winding pattern takes precedence when the routed scores are effectively tied.
            if (score > bestScore + 0.005) {
                best = JsonObject(direct + combined)
                bestScore = score
            }
            if (strength == 0.0) break
        }
    }
    return best
}

private suspend fun routeThroughWaypoints(
    section: Request, target: JsonObject, waypoints: List<Point>, streetMode: String, budgetSeconds: Long,
    departure: Instant, plan: suspend (Request, Instant) -> JsonObject,
): JsonObject? {
    val street = section.copy(modes = listOf(streetMode), zones = emptyMap(), lines = emptyList())
    val stops = waypoints.map { obj("label" to "Routing point", "point" to it.toJson()) } + target
    var origin = section.origin
    var elapsed = 0L
    var combined: JsonObject? = null
    for ((index, stop) in stops.withIndex()) {
        val remaining = budgetSeconds - elapsed
        if (remaining <= 0) return null
        val request = if (index == stops.lastIndex) section else street
        val part = plan(request.copy(origin = origin, destination = stop, minutes = ((remaining + 59) / 60).toInt()),
            departure.plusSeconds(elapsed))
        if (part["status"].text() != "success") return null
        elapsed += part["elapsedSeconds"].number()!!.toLong()
        if (elapsed > budgetSeconds) return null
        combined = combined?.let { combineRouteSections(it, part, section.origin, stop) } ?: part
        origin = stop
    }
    return combined
}
