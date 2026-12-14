/*
 * Main author(s): Artiom (99%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package transit

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import kotlin.math.PI

/** Opt-in check against the running OTP graph, e.g. through an SSH local port forward.
 * RND_LIVE_OTP_URL must point to /otp/gtfs/v1. No user coordinates or credentials are used.
 */
class LiveJourneySmokeTest {
    private fun zones() = FareZones(obj("type" to "FeatureCollection", "features" to listOf("A", "B", "C", "D").map {
        obj("properties" to obj("zone" to it), "geometry" to obj("type" to "Polygon", "coordinates" to
            listOf(listOf(listOf(-74,45),listOf(-73,45),listOf(-73,46),listOf(-74,46),listOf(-74,45)))))
    }))

    @Test fun walkingReturnsAndRepeatedLoopsUseRealProviderGeometry() = runBlocking {
        val endpoint = System.getenv("RND_LIVE_OTP_URL")
        assumeTrue("Set RND_LIVE_OTP_URL to run the live graph check", !endpoint.isNullOrBlank())
        val zones = zones()
        val home = obj("label" to "Montreal smoke start", "point" to Point(45.5019, -73.5673).toJson())
        val away = obj("label" to "Montreal smoke return", "point" to Point(45.505, -73.57).toJson())
        Upstream().use { upstream ->
            val catalogue = upstream.json(endpoint!!, obj("query" to
                "query SmokeLines { routes { gtfsId mode shortName longName } }"))
            val generator = Generator(catalogue.field("data").field("routes").items(), zones,
                { upstream.json(endpoint, it) })
            for (fastest in listOf(false, true)) {
                val input = parseRequest(obj("origin" to away, "destination" to home, "plannedMinutes" to 360,
                    "modes" to if (fastest) listOf("bus", "metro", "walk", "bike") else listOf("walk"),
                    "zonesByTransport" to if (fastest) mapOf("bus" to listOf("A", "B", "C", "D"),
                        "metro" to listOf("A", "B", "C", "D")) else emptyMap<String, List<String>>(),
                    "compareModes" to fastest))
                val result = generator.generate(input)
                assertEquals(result.toString(), "success", result["status"].text())
                assertEquals(home, result["destination"])
            }
            for ((count, seed) in listOf(1 to 24001, 1 to -628953240, 3 to 24001)) {
                val input = parseRequest(obj("origin" to home, "plannedMinutes" to 30,
                    "modes" to listOf("walk"), "roundTrip" to true, "interestZoneCount" to count,
                    "generationSeed" to seed))
                val result = generator.generate(input)
                assertEquals(result.toString(), "success", result["status"].text())
                assertEquals(home, result["destination"])
                assertEquals(value(true), result["roundTrip"])
                assertTrue(result["elapsedSeconds"].number()!! <= 1800)
            }
        }
    }

    @Test fun puzzledAndOlderWalkingRequestsReturnUsableRoutesOnTheLiveGraph() = runBlocking {
        val endpoint = System.getenv("RND_LIVE_OTP_URL")
        assumeTrue("Set RND_LIVE_OTP_URL to run the live graph check", !endpoint.isNullOrBlank())
        val home = obj("label" to "Montreal smoke start", "point" to Point(45.5019, -73.5673).toJson())
        val request = parseRequest(obj("origin" to home, "plannedMinutes" to 30,
            "modes" to listOf("walk"), "walkingPreference" to "Walk"))
        Upstream().use { upstream ->
            val route: suspend (JsonObject) -> JsonObject = { upstream.json(endpoint!!, it) }
            val zones = zones()
            val target = destination(request.start, 750.0, PI / 4)
            val oneWay = Generator(emptyList(), zones, route, sample = { listOf(target) })
            val roundTrip = Generator(emptyList(), zones, route)
            for ((shape, loop) in listOf(null to false, 75 to false, 100 to false, 100 to true)) {
                val generator = if (loop) roundTrip else oneWay
                val result = generator.generate(request.copy(routeShape = shape, roundTrip = loop, generationSeed = 24001))
                assertEquals(result["message"].text(), "success", result["status"].text())
                assertTrue(result["elapsedSeconds"].number()!! <= 1800)
                assertFalse(result.containsKey("routeShape"))
                assertTrue(routeLines(result).all { it.size >= 2 })
                if (loop) {
                    assertEquals(home, result["destination"])
                    assertNotNull(result["returnOtp"])
                } else {
                    assertEquals(target, point(result.field("destination").field("point")))
                    if (shape == null) assertEquals(1, routeLines(result).size)
                    if (shape == 100) assertEquals(3, routeLines(result).size)
                }
                println("live route shape=$shape roundTrip=$loop seconds=${result["elapsedSeconds"].number()} outboundLegs=${routeLines(result).size}")
            }
        }
    }

    @Test fun maxPuzzledPrefersLocalStreetsOnTheLiveGraph() = runBlocking {
        val endpoint = System.getenv("RND_LIVE_OTP_URL")
        assumeTrue("Set RND_LIVE_OTP_URL to run the live graph check", !endpoint.isNullOrBlank())
        val origin = Point(45.5019, -73.5673)
        val input = parseRequest(obj("origin" to obj("label" to "Montréal smoke start", "point" to origin.toJson()),
            "plannedMinutes" to 30, "modes" to listOf("walk"), "walkingPreference" to "Walk", "routeShape" to 100))
        val candidates = listOf(destination(origin, 1000.0, PI / 4), destination(origin, 1000.0, 7 * PI / 4))
        val roads = MainRoads.bundled()
        val zones = zones()
        Upstream().use { upstream ->
            suspend fun generate(map: MainRoads?) = Generator(emptyList(), zones,
                { upstream.json(endpoint!!, it) }, sample = { candidates }, maxAttempts = 2, mainRoads = map).generate(input)
            val baseline = generate(null)
            val quieter = generate(roads)
            assertEquals("success", baseline["status"].text())
            assertEquals("success", quieter["status"].text())
            assertTrue(quieter["elapsedSeconds"].number()!! <= 1800)
            val before = roads.share(listOf(routeItinerary(baseline)))
            val after = roads.share(listOf(routeItinerary(quieter)))
            assertTrue("Expected less travel along main roads. Before $before, after $after", after < before)
            println("live max Puzzled main-road share before=$before after=$after")
        }
    }
}
