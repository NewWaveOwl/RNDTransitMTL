/*
 * Main author(s): Artiom (99%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: backend code, whole file
 */

package transit

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import java.util.zip.GZIPInputStream
import kotlin.math.PI
import kotlin.math.sqrt
import kotlin.random.Random

/** Outdoor polygons with mapped barriers and restricted areas removed. */
internal class WildAreas(collection: JsonElement) {
    private val regions = collection.field("features").items().map { feature ->
        PreparedGeometry(requireNotNull(feature.field("geometry")))
    }

    fun destinations(input: Request, random: Random = Random.Default, check: () -> Unit = {}): List<Point> {
        val origin = input.start
        val local = regions.filter { it.contains(origin, check) }
        if (local.isEmpty()) return emptyList()
        // A direct bearing is only an approximation. Leave time for walking around terrain.
        val radius = (input.minutes * 60 * input.speed * 0.55).coerceAtMost(1_000.0)
        val points = mutableListOf<Point>()
        repeat(96) {
            check()
            val point = destination(origin, radius * sqrt(random.nextDouble()), random.nextDouble(2 * PI))
            if (distance(origin, point) < 50 || !inServiceArea(point) ||
                input.excluded.any { distance(it, point) < 75 } || points.any { distance(it, point) < 40 }
            ) return@repeat
            if (local.any { it.containsSegment(origin, point, check) }) {
                points += point
                if (points.size == 8) return points
            }
        }
        return points
    }

    companion object {
        fun bundled(): WildAreas = WildAreas(
            checkNotNull(WildAreas::class.java.getResourceAsStream("/montreal-wild-areas.geojson.gz"))
                .let(::GZIPInputStream).bufferedReader().use { json.parseToJsonElement(it.readText()) },
        )
    }
}

/** Distinguish a missing street connection from an over-budget or otherwise unsuitable route. */
internal class OriginLink {
    private var linked = false
    private var unlinked = false
    private var rejectedByProvider = false
    val unavailable get() = unlinked && !linked
    val confirmedUnavailable get() = rejectedByProvider && !linked

    fun observe(connected: Boolean) {
        if (connected) linked = true else unlinked = true
    }

    fun observeErrors(plan: JsonObject) {
        if (plan.field("routingErrors").items().any {
            it.field("inputField").text() == "FROM" && it.field("code").text() in
                setOf("LOCATION_NOT_FOUND", "OUTSIDE_BOUNDS")
        }) {
            observe(false)
            if ((plan["edges"] as? JsonArray)?.isEmpty() == true) rejectedByProvider = true
        }
    }

    fun observeGeometry(itinerary: JsonElement, origin: Point, check: () -> Unit) {
        if (linked) return
        val geometry = itinerary.field("legs").items().firstOrNull().field("legGeometry")
        val encoded = geometry.field("points").text() ?: return
        val points = try { decodePolyline(encoded, check) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: IllegalArgumentException) { return }
        if (points.size >= 2 && points.size.toDouble() == geometry.field("length").number()) {
            observe(distance(origin, points.first()) <= 35)
        }
    }

    fun observeWalkingSeed(body: JsonObject, origin: Point, check: () -> Unit) {
        if (body["errors"].items().isNotEmpty()) return
        val plan = body.field("data").field("planConnection") as? JsonObject ?: return
        observeErrors(plan)
        for (edge in plan.field("edges").items()) {
            edge.field("node")?.let { observeGeometry(it, origin, check) }
        }
    }
}

internal suspend fun wildFallback(input: Request, result: JsonObject, link: OriginLink?, areas: WildAreas?): JsonObject {
    val disconnected = when (result.field("status").text()) {
        "no_trip" -> link?.unavailable == true
        "timeout" -> link?.confirmedUnavailable == true
        else -> false
    }
    if (!disconnected) return result
    val context = currentCoroutineContext()
    val destinations = areas?.destinations(input) { context.ensureActive() }.orEmpty()
    return JsonObject(result + obj(
        "status" to "no_trip",
        "message" to "No walking route from this start.",
        "reason" to "unlinked_walking_origin",
        "wildDestinations" to destinations.map(Point::toJson),
    ))
}
