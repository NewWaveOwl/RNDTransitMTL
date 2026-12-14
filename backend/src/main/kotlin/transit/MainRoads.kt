/*
 * Main author(s): Artiom (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: backend code, whole file
 */

package transit

import kotlinx.serialization.json.JsonElement
import java.io.DataInputStream
import java.util.zip.GZIPInputStream
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot

private const val CELL_METRES = 100.0
private const val CORRIDOR_METRES = 18.0
private const val SAMPLE_METRES = 15.0
private const val MIN_PARALLEL_ALIGNMENT = 0.85
private const val MAIN_ROAD_WEIGHT = 1.25

/** Matches outdoor travel along mapped arterials while leaving crossings unpenalized. */
internal class MainRoads(roads: Sequence<Pair<Point, Point>>) {
    private val cells = buildMap<Long, MutableList<Segment>> {
        for ((from, to) in roads) {
            val segment = Segment(from, to)
            if (segment.length == 0.0) continue
            val left = cell(minOf(segment.x, segment.endX) - CORRIDOR_METRES)
            val right = cell(maxOf(segment.x, segment.endX) + CORRIDOR_METRES)
            val bottom = cell(minOf(segment.y, segment.endY) - CORRIDOR_METRES)
            val top = cell(maxOf(segment.y, segment.endY) + CORRIDOR_METRES)
            for (x in left..right) for (y in bottom..top) getOrPut(cellId(x, y), ::mutableListOf).add(segment)
        }
    }

    fun penalty(itineraries: Iterable<JsonElement>, check: () -> Unit): Double =
        MAIN_ROAD_WEIGHT * share(itineraries, check)

    fun share(itineraries: Iterable<JsonElement>, check: () -> Unit = {}): Double {
        var metres = 0.0
        var alongMainRoads = 0.0
        for (itinerary in itineraries) for (leg in itinerary.field("legs").items()) {
            val mode = leg.field("mode").text()
            if (mode != "WALK" && mode != "BICYCLE") continue
            val points = decodePolyline(leg.field("legGeometry").field("points").text()!!, check)
            for (index in 1 until points.size) {
                check()
                val travel = Segment(points[index - 1], points[index])
                if (travel.length == 0.0) continue
                metres += travel.length
                val samples = ceil(travel.length / SAMPLE_METRES).toInt()
                val sampleLength = travel.length / samples
                for (sample in 0 until samples) {
                    if (sample % 64 == 0) check()
                    val offset = sampleLength * (sample + 0.5)
                    val x = travel.x + offset * travel.east
                    val y = travel.y + offset * travel.north
                    if (cells[cellId(cell(x), cell(y))]?.any { road ->
                            abs(road.east * travel.east + road.north * travel.north) >= MIN_PARALLEL_ALIGNMENT &&
                                road.distanceFrom(x, y) <= CORRIDOR_METRES
                        } == true) alongMainRoads += sampleLength
                }
            }
        }
        return if (metres > 0) (alongMainRoads / metres).coerceIn(0.0, 1.0) else 0.0
    }

    private class Segment(from: Point, to: Point) {
        // Local metre projection for comparing nearby segments in the Montréal service area.
        val x = (from.longitude + 73.5) * 77_940
        val y = (from.latitude - 45.5) * 111_195
        val endX = (to.longitude + 73.5) * 77_940
        val endY = (to.latitude - 45.5) * 111_195
        val length = hypot(endX - x, endY - y)
        val east = if (length > 0) (endX - x) / length else 0.0
        val north = if (length > 0) (endY - y) / length else 0.0

        fun distanceFrom(px: Double, py: Double): Double {
            val along = ((px - x) * east + (py - y) * north).coerceIn(0.0, length)
            return hypot(px - x - along * east, py - y - along * north)
        }
    }

    companion object {
        private fun cell(metres: Double) = floor(metres / CELL_METRES).toInt()
        private fun cellId(x: Int, y: Int) = (x.toLong() shl 32) or (y.toLong() and 0xffffffffL)

        fun bundled(): MainRoads {
            val input = checkNotNull(MainRoads::class.java.getResourceAsStream("/montreal-main-roads.bin.gz"))
            return DataInputStream(GZIPInputStream(input).buffered()).use { data ->
                val count = data.readInt()
                require(count > 0) { "The main road index is empty." }
                fun readPoint() = Point(data.readInt() / 1_000_000.0, data.readInt() / 1_000_000.0)
                MainRoads(generateSequence { readPoint() to readPoint() }.take(count))
            }
        }
    }
}
