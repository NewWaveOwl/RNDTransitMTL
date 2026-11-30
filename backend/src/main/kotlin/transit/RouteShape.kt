package transit

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.time.Instant
import kotlin.math.sqrt

private const val ROUTE_SHAPE_WEIGHT = 0.40
internal const val PUZZLED_DETOUR_LIMIT = 3

/** Leave more of the user's time for the route itself as the preference moves toward Puzzled. */
internal val Request.puzzledDestinationScale: Double
    get() = 1.0 - 0.5 * routeShapeBias.coerceAtLeast(0.0)

internal fun itineraryLines(itinerary: JsonElement?, check: () -> Unit): List<List<Point>> =
    itinerary.field("legs").items().map {
        decodePolyline(it.field("legGeometry").field("points").text()!!, check)
    }

/** Compare each independently routed section to its own straight line, even on closed loops. */
internal fun shapeAdjustment(bias: Double, sections: List<List<List<Point>>>, check: () -> Unit): Double {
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
    return bias * ROUTE_SHAPE_WEIGHT * winding
}

/** A hidden street waypoint shapes one outward section without adding an exploration stop. */
internal suspend fun puzzledDetour(
    input: Request,
    direct: JsonObject,
    budgetSeconds: Long,
    side: Int,
    zones: FareZones,
    outwardPath: OutwardRoute,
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
    val speed = if (streetMode == "bike") input.bikeSpeedKmh / 3.6 else input.speed
    val secondsPerMetre = maxOf(1 / speed + 0.06, directSeconds / chord)
    val viaLength = chord + extra / secondsPerMetre
    val offset = (sqrt(viaLength * viaLength - chord * chord) / 2).coerceAtMost(chord * 0.95)
    val departure = Instant.parse(direct["departure"].text())
    val section = input.copy(origin = origin, destination = target, minutes = ((budgetSeconds + 59) / 60).toInt(),
        compareModes = false, roundTrip = false, interestZoneCount = 1)
    val context = currentCoroutineContext()
    val check = { context.ensureActive() }
    val before = shapeAdjustment(input.routeShapeBias, listOf(routeLines(direct, check)), check)
    for (direction in listOf(side, -side)) {
        val waypoint = returnOffset(from, end, offset * direction)
        if (!inServiceArea(waypoint)) continue
        val hidden = obj("label" to "Routing point", "point" to waypoint.toJson())
        val first = plan(section.copy(destination = hidden, modes = listOf(streetMode), zones = emptyMap(), lines = emptyList()),
            departure)
        if (first["status"].text() != "success") continue
        val firstSeconds = first["elapsedSeconds"].number()!!.toLong()
        val remaining = budgetSeconds - firstSeconds
        if (remaining <= 0) continue
        val second = plan(section.copy(origin = hidden, minutes = ((remaining + 59) / 60).toInt()), departure.plusSeconds(firstSeconds))
        if (second["status"].text() != "success") continue
        val total = firstSeconds + second["elapsedSeconds"].number()!!.toLong()
        if (total <= directSeconds || total > budgetSeconds) continue

        val combined = combineRouteSections(first, second, origin, target)
        val itinerary = routeItinerary(combined)
        // Validate the stitched geometry and the full wait since departure across both sections.
        if (elapsed(itinerary, departure) == null ||
            !accepts(itinerary, section, end, zones, null, outwardPath = outwardPath, check = check)) continue
        val after = shapeAdjustment(input.routeShapeBias, listOf(routeLines(combined, check)), check)
        if (after > before) return JsonObject(direct + combined)
    }
    return null
}
