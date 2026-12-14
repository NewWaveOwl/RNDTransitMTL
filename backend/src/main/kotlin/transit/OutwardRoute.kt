/*
 * Main author(s): Artiom (100%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: backend code, whole file
 */

package transit

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

private const val METRES_PER_DEGREE = 111_195.08
private const val POLYLINE_TOLERANCE_METRES = 1.25
private const val MINIMUM_SHARED_METRES = 40.0

/** Compares decoded OTP geometry across segments and legs, in either direction. */
internal class OutwardRoute(private val origin: Point) {
    private val metresPerLongitude = METRES_PER_DEGREE * cos(Math.toRadians(origin.latitude))
    private val travelled = mutableListOf<Segment>()

    fun allows(lines: List<List<Point>>, check: () -> Unit): Boolean {
        val candidate = mutableListOf<Segment>()
        for (segment in segments(lines)) {
            check()
            if (travelled.hasOverlap(segment, check) || candidate.hasOverlap(segment, check)) return false
            candidate += segment
        }
        return true
    }

    fun record(lines: List<List<Point>>, check: () -> Unit) {
        for (segment in segments(lines)) {
            check()
            travelled += segment
        }
    }

    private fun segments(lines: List<List<Point>>): Sequence<Segment> = lines.asSequence().flatMap { line ->
        line.asSequence().zipWithNext { a, b ->
            Segment(
                (a.longitude - origin.longitude) * metresPerLongitude,
                (a.latitude - origin.latitude) * METRES_PER_DEGREE,
                (b.longitude - origin.longitude) * metresPerLongitude,
                (b.latitude - origin.latitude) * METRES_PER_DEGREE,
            )
        }.filter { it.length > 0 }
    }

    private fun List<Segment>.hasOverlap(segment: Segment, check: () -> Unit): Boolean {
        for (index in indices) {
            if (index % 128 == 0) check()
            if (this[index].overlaps(segment)) return true
        }
        return false
    }
}

private data class Segment(val ax: Double, val ay: Double, val bx: Double, val by: Double) {
    val length = hypot(bx - ax, by - ay)
    private val east = (bx - ax) / length
    private val north = (by - ay) / length
    private val left = min(ax, bx)
    private val right = max(ax, bx)
    private val bottom = min(ay, by)
    private val top = max(ay, by)

    fun overlaps(other: Segment): Boolean {
        val tolerance = POLYLINE_TOLERANCE_METRES
        if (right + tolerance < other.left || other.right + tolerance < left ||
            top + tolerance < other.bottom || other.top + tolerance < bottom) return false
        if (abs(east * other.north - north * other.east) > 0.10) return false

        val from = (other.ax - ax) * east + (other.ay - ay) * north
        val to = (other.bx - ax) * east + (other.by - ay) * north
        val overlapStart = max(0.0, min(from, to))
        val overlapEnd = min(length, max(from, to))
        if (overlapEnd - overlapStart < MINIMUM_SHARED_METRES) return false

        val fromOffset = (other.ay - ay) * east - (other.ax - ax) * north
        val toOffset = (other.by - ay) * east - (other.bx - ax) * north
        val slope = (toOffset - fromOffset) / (to - from)
        val startOffset = fromOffset + (overlapStart - from) * slope
        val endOffset = fromOffset + (overlapEnd - from) * slope
        // A crossing switches sides. Nearby parallel geometry only overlaps within polyline precision.
        return startOffset * endOffset >= -1e-9 && abs(startOffset) <= tolerance && abs(endOffset) <= tolerance
    }
}
