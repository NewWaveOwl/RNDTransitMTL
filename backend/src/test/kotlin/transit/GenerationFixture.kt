package transit

import java.time.Instant
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import org.junit.Assert.*

/** Builds deterministic OTP replies around the same origin, clock and fare zones. */
abstract class GenerationFixture {
    internal val start=Point(45.5,-73.6)
    internal val end=Point(45.51,-73.6)
    internal val now=Instant.parse("2026-11-13T15:00:00Z")
    internal fun input(pace: String="Amble", modes: List<String> = listOf("walk"))=obj("origin" to obj("label" to "Confirmed pin","point" to start.toJson()),"plannedMinutes" to 30,"modes" to modes,"walkingPreference" to pace,
        "zonesByTransport" to if("bus" in modes) mapOf("bus" to listOf("A")) else emptyMap<String,Any>())
    internal fun zones()=FareZones(obj("type" to "FeatureCollection","features" to listOf("A","B","C","D").map { zone -> obj("properties" to obj("zone" to zone),"geometry" to obj("type" to "Polygon","coordinates" to listOf(listOf(listOf(-74,45),listOf(-73,45),listOf(-73,46),listOf(-74,46),listOf(-74,45))))) }))
    internal fun encode(points: List<Point>): String {
        var lat=0; var lon=0
        fun delta(n: Int): String { var v=if(n<0) (n shl 1).inv() else n shl 1; return buildString { while(v>=32) { append(((32 or (v and 31))+63).toChar()); v=v ushr 5 }; append((v+63).toChar()) } }
        return points.joinToString("") { val a=kotlin.math.round(it.latitude*1e5).toInt(); val b=kotlin.math.round(it.longitude*1e5).toInt(); val s=delta(a-lat)+delta(b-lon); lat=a;lon=b;s }
    }
    internal fun response(minutes: Double=20.0, meters: Double=1000.0, mode: String="WALK", points: List<Point> = listOf(start,end)): JsonObject {
        val arrival = now.plusMillis((minutes * 60000).toLong())
        val leg=obj("mode" to mode,"distance" to meters,"duration" to 600,
            "route" to obj("gtfsId" to "STM:55"),
            "start" to obj("scheduledTime" to arrival.minusSeconds(600).toString()),
            "end" to obj("scheduledTime" to arrival.toString()),
            "legGeometry" to obj("length" to points.size,"points" to encode(points)))
        return planResponse(leg)
    }
    internal fun planResponse(vararg legs: JsonObject, duration: Long = 600): JsonObject {
        val itinerary=obj("duration" to duration,"legs" to legs.toList())
        val plan=obj("routingErrors" to emptyList<Any>(),"edges" to listOf(obj("node" to itinerary)))
        return obj("data" to obj("planConnection" to plan))
    }
    internal fun generator(route: suspend (JsonObject)->JsonObject) = Generator(emptyList(),zones(),route,{now},{listOf(end)})
}
