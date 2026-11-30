package transit

import kotlinx.serialization.json.JsonElement

private const val ROUTE_SHAPE_WEIGHT = 0.40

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
