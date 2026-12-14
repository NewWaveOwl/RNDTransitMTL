/*
 * Main author(s): Artiom (98%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package transit

import java.nio.file.Files
import java.time.Instant
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlinx.coroutines.*
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

/** Covers quota enforcement, destination selection and route shape. */
class GenerationTest : GenerationFixture() {
    @Test fun localModeAllowsMoreThanFiveSuccessesWithoutAuthorization() = runBlocking {
        var time = 0L
        val api = Api(generator { response() }, userLimit = UserGenerationLimit { time })
        val body = JsonObject(input() + ("destination" to obj("label" to "Target", "point" to end.toJson()))).toString()
        repeat(6) {
            val (status, proposal) = api.handle("application/json", null) { body }
            assertEquals(200, status)
            assertEquals("success", proposal.field("status").text())
            time += 3000
        }
    }

    @Test fun guestAllowanceRejectsSixthSuccessButDoesNotAffectAnotherIdentity() = runBlocking {
        var time = 0L
        var calls = 0
        val api = Api(generator { calls++; response() }, authorize = { it ?: "guest:a" },
            userLimit = UserGenerationLimit { time })
        // A fixed destination models repeated requests without destination-history exclusions.
        val body = JsonObject(input() + ("destination" to obj("label" to "Target", "point" to end.toJson()))).toString()
        repeat(5) {
            assertEquals("success", api.handle("application/json", null) { body }.second.field("status").text())
            time += 3000
        }
        time -= 3000 // Daily-limit copy takes precedence even during the existing cooldown.
        val completedCalls = calls
        val limited = api.handle("application/json", null) { body }
        assertEquals(429, limited.first)
        assertEquals("guest_daily_limit", limited.second.field("reason").text())
        assertTrue(limited.second.field("retryAfterSeconds").number()!! > 0)
        assertEquals(completedCalls, calls)
        val before = calls
        assertEquals("success", api.handle("application/json", "guest:b") { body }.second.field("status").text())
        assertTrue(calls > before)
    }

    @Test fun deadlineDuringQuotaPersistenceStillReturnsTheCommittedProposal() =
        quotaPersistenceAt(40_001, expectedStatus = 200)

    @Test fun clientDeadlineDuringQuotaPersistenceLeavesGuestQuotaUntouched() =
        quotaPersistenceAt(45_001, expectedStatus = 503)

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun quotaPersistenceAt(elapsed: Long, expectedStatus: Int) = runTest {
        val folder = Files.createTempDirectory("generation-timeout")
        val path = folder.resolve("quota.json")
        val persisting = CountDownLatch(1)
        val finishPersistence = CountDownLatch(1)
        var clockReads = 0
        val ledger = GenerationLedger(path) {
            if (++clockReads == 2) {
                // The first read checks eligibility. The second is inside the quota commit.
                persisting.countDown()
                check(finishPersistence.await(5, TimeUnit.SECONDS))
            }
            now
        }
        val generator = Generator(emptyList(), zones(), { response() }, { now }, { listOf(end) },
            preparationDispatcher = StandardTestDispatcher(testScheduler))
        val api = Api(generator, authorize = { "guest:a" }, ledger = ledger,
            elapsedMillis = { testScheduler.currentTime })
        val body = JsonObject(input() + ("destination" to obj("label" to "Target", "point" to end.toJson()))).toString()
        try {
            val pending = async { api.handle("application/json", null) { body } }
            try {
                runCurrent()
                assertTrue("Quota persistence did not start", persisting.await(5, TimeUnit.SECONDS))
                testScheduler.advanceTimeBy(elapsed)
            } finally {
                finishPersistence.countDown()
            }
            val (status, proposal) = pending.await()
            assertEquals(expectedStatus, status)
            if (expectedStatus == 200) {
                assertEquals("success", proposal.field("status").text())
                val persisted = json.parseToJsonElement(Files.readString(path))
                assertEquals(1.0, persisted.field("guest:a").field("count").number()!!, 0.0)
            } else {
                assertEquals("unavailable", proposal.field("status").text())
                assertFalse(Files.exists(path))
                assertTrue(ledger.request("guest:a", parseRequest(input())).excluded.isEmpty())
                assertEquals(0L, Files.list(folder).use { it.count() })
            }
        } finally {
            Files.deleteIfExists(path)
            Files.delete(folder)
        }
    }

    @Test fun eachCandidateFetchRefreshesDepartureAndAcceptedEstimates() = runBlocking {
        var current = now
        val departures = mutableListOf<Instant>()
        val generator = Generator(emptyList(), zones(), { query ->
            val departure = Instant.parse(query.field("variables").field("departure").text())
            departures += departure
            if (departures.size == 1) {
                current = now.plusSeconds(30)
                obj("data" to obj("planConnection" to obj("routingErrors" to emptyList<Any>(), "edges" to emptyList<Any>())))
            } else response(20.5)
        }, { current }, { listOf(Point(45.52, -73.6), end) })
        val result = generator.generate(parseRequest(input()))
        assertEquals(listOf(now, now.plusSeconds(30)), departures)
        assertEquals(now.plusSeconds(30).toString(), result.field("departure").text())
        assertEquals(1260.0, result.field("elapsedSeconds").number()!!, 0.0)
    }
    @Test fun preservesOriginGeometryAndBudget()=runBlocking {
        val raw=input(); val result=generator { response() }.generate(parseRequest(raw))
        assertEquals("success",result["status"].text()); assertEquals(raw["origin"],result["origin"])
        assertEquals(1260.0,result["elapsedSeconds"].number()!!,0.0); assertEquals(60.0,result["orientationBufferSeconds"].number()!!,0.0)
        assertEquals(response().field("data").field("planConnection").field("edges"),result.field("otp").field("data").field("planConnection").field("edges"))
    }
    @Test fun budgetIncludesInitialWaitAndOrientation()=runBlocking {
        assertEquals("no_trip",generator { response(29.5) }.generate(parseRequest(input()))["status"].text())
        assertEquals(1800.0,generator { response(29.0) }.generate(parseRequest(input()))["elapsedSeconds"].number()!!,0.0)
        assertEquals("no_trip",generator { response(40.0) }.generate(parseRequest(input()))["status"].text())
    }

    @Test fun optionalRouteShapeChangesRankingWithoutChangingLegacyRequestsOrTheTimeLimit() = runBlocking {
        val direct = listOf(start, end)
        val winding = listOf(start, Point(45.502, -73.610), Point(45.506, -73.612), end)
        val tooLong = listOf(start, Point(45.503, -73.623), end)
        val edges = listOf(response(29.0, points = direct), response(26.0, 2000.0, points = winding),
            response(40.0, points = tooLong)).flatMap {
            it.field("data").field("planConnection").field("edges").items()
        }
        val provider = obj("data" to obj("planConnection" to obj("edges" to edges,
            "routingErrors" to emptyList<Any>())))
        val legacy = parseRequest(input())
        assertNull(legacy.routeShape)
        assertNull(parseRequest(JsonObject(input() + ("routeShape" to JsonNull))).routeShape)
        for (badValue in listOf(JsonPrimitive(-1), JsonPrimitive(101), JsonPrimitive("50"), JsonPrimitive(16.5), JsonPrimitive(false))) {
            assertThrows(InputError::class.java) { parseRequest(JsonObject(input() + ("routeShape" to badValue))) }
        }
        for ((shape, expected) in listOf(null to direct, 0 to direct, 50 to direct, 100 to winding)) {
            val request = if (shape == null) legacy else parseRequest(JsonObject(input() + ("routeShape" to JsonPrimitive(shape))))
            val result = generator { provider }.generate(request)
            assertEquals("success", result["status"].text())
            assertEquals(listOf(expected), routeLines(result))
            assertTrue(result["elapsedSeconds"].number()!! <= 1800)
            assertFalse(result.containsKey("routeShape"))
        }
    }

    @Test fun puzzledSearchStartsWithCloserDestinationCandidates() = runBlocking {
        val legacy = parseRequest(input(pace = "Walk"))
        val baseline = destinationCandidates(legacy, emptyList(), zones(), null, random = Random(24))
        val puzzled = destinationCandidates(legacy.copy(routeShape = 100), emptyList(), zones(), null, random = Random(24))
        val nearLimit = legacy.minutes * 60 / (1 / legacy.speed + 0.06) * 0.5
        assertTrue(puzzled.size > baseline.size)
        assertTrue(puzzled.take(12).all { distance(start, it) <= nearLimit })
        assertTrue(baseline.take(12).any { distance(start, it) > nearLimit })
    }

    @Test fun puzzledCanSpendSpareTimeOnHiddenWalkingDetoursAndFallsBackIfTheyRetrace() = runBlocking {
        val request = parseRequest(input(pace = "Walk"))
        for (retrace in listOf(false, true)) {
            val calls = mutableListOf<Pair<Point, Point>>()
            val generator = generator { query ->
                val variables = query.field("variables")
                val from = Point(variables.field("originLat").number()!!, variables.field("originLon").number()!!)
                val target = Point(variables.field("destinationLat").number()!!, variables.field("destinationLon").number()!!)
                val departure = Instant.parse(variables.field("departure").text())
                calls += from to target
                val geometry = if (retrace && from == start && target != end) listOf(start, end, target) else listOf(from, target)
                val metres = geometry.zipWithNext().sumOf { (a, b) -> distance(a, b) }
                val seconds = if (from == start && target == end) 800L else 570L
                planResponse(obj("mode" to "WALK", "distance" to metres, "duration" to seconds,
                    "start" to obj("scheduledTime" to departure.toString()),
                    "end" to obj("scheduledTime" to departure.plusSeconds(seconds).toString()),
                    "legGeometry" to obj("length" to geometry.size, "points" to encode(geometry))))
            }
            val legacy = generator.generate(request)
            assertEquals(listOf(start to end), calls)
            calls.clear()
            val puzzled = generator.generate(request.copy(routeShape = 75))
            assertEquals("success", puzzled["status"].text())
            assertEquals(if (retrace) 5 else 3, calls.size)
            val hidden = calls[1].second
            assertNotEquals(end, hidden)
            assertEquals(hidden to end, calls[2])
            assertEquals(legacy["destination"], puzzled["destination"])
            assertFalse(puzzled.containsKey("waypoints"))
            assertTrue(puzzled["elapsedSeconds"].number()!! <= 1800)
            if (retrace) {
                assertEquals(routeLines(legacy), routeLines(puzzled))
                assertEquals(legacy["elapsedSeconds"], puzzled["elapsedSeconds"])
            } else {
                val lines = routeLines(puzzled)
                assertEquals(2, lines.size)
                assertEquals(lines[0].last(), lines[1].first())
                assertTrue(puzzled["elapsedSeconds"].number()!! > legacy["elapsedSeconds"].number()!!)
            }
        }
    }

    @Test fun maxPuzzledFindsALongerRouteWithTwoOpposingTurns() = runBlocking {
        val request = parseRequest(input(pace = "Walk"))
        val generator = generator { query ->
            val variables = query.field("variables")
            val from = Point(variables.field("originLat").number()!!, variables.field("originLon").number()!!)
            val to = Point(variables.field("destinationLat").number()!!, variables.field("destinationLon").number()!!)
            val metres = distance(from, to)
            val seconds = kotlin.math.ceil(metres / request.speed).toLong()
            val departure = Instant.parse(variables.field("departure").text())
            planResponse(obj("mode" to "WALK", "distance" to metres, "duration" to seconds,
                "start" to obj("scheduledTime" to departure.toString()),
                "end" to obj("scheduledTime" to departure.plusSeconds(seconds).toString()),
                "legGeometry" to obj("length" to 2, "points" to encode(listOf(from, to)))), duration = seconds)
        }
        val moderate = generator.generate(request.copy(routeShape = 75))
        val maximum = generator.generate(request.copy(routeShape = 100))
        val moderateLines = routeLines(moderate)
        val maximumLines = routeLines(maximum)
        assertEquals(2, moderateLines.size)
        assertEquals(3, maximumLines.size)
        val firstWaypoint = maximumLines[0].last()
        val secondWaypoint = maximumLines[1].last()
        assertTrue((firstWaypoint.longitude - start.longitude) * (secondWaypoint.longitude - start.longitude) < 0)
        assertEquals(moderate["destination"], maximum["destination"])
        assertFalse(maximum.containsKey("waypoints"))
        assertTrue(maximum["elapsedSeconds"].number()!! > moderate["elapsedSeconds"].number()!! + 180)
        assertTrue(maximum["elapsedSeconds"].number()!! <= 1800)
    }

    @Test fun mainRoadPreferenceOnlyChangesMaxPuzzledAndKeepsRoutesThatNeedMainRoads() = runBlocking {
        val local = Point(start.latitude, start.longitude + 0.012)
        val crossing = listOf(Point(start.latitude + 0.005, start.longitude - 0.001),
            Point(start.latitude + 0.005, start.longitude + 0.001))
        val roads = MainRoads(sequenceOf(start to end))
        fun itinerary(body: JsonObject) =
            body.field("data").field("planConnection").field("edges").items().single().field("node")!!
        assertEquals(1.0, roads.share(listOf(itinerary(response()))), 0.001)
        assertEquals(0.0, roads.share(listOf(itinerary(response(points = crossing)))), 0.001)
        assertEquals(0.0, roads.share(listOf(itinerary(response(mode = "BUS")))), 0.001)

        val request = parseRequest(input())
        val generator = Generator(emptyList(), zones(), { query ->
            val target = query.field("variables").field("destinationLon").number()
            if (target == local.longitude) response(26.0, points = listOf(start, local))
            else response(28.0)
        }, { now }, { route -> if (route.excluded.isEmpty()) listOf(end, local) else listOf(end) },
            maxAttempts = 2, mainRoads = roads)
        for ((shape, expected) in listOf(null to end, 99 to end, 100 to local)) {
            val result = generator.generate(request.copy(routeShape = shape))
            assertEquals(expected, point(result.field("destination").field("point")))
        }
        val onlyMainRoad = generator.generate(request.copy(routeShape = 100, excluded = listOf(local)))
        assertEquals("success", onlyMainRoad["status"].text())
        assertEquals(end, point(onlyMainRoad.field("destination").field("point")))
    }

    @Test fun unreachableRandomDestinationRetriesWithinWalkingRangeUsingTheSelectedMode() = runBlocking {
        val first = Point(45.58, -73.6)
        val excluded = Point(45.503, -73.6)
        val request = parseRequest(input(modes=listOf("bus"))).copy(minutes = 120, excluded = listOf(excluded))
        val targets = mutableListOf<Point>()
        val generator = Generator(emptyList(), zones(), { query ->
            val variables = query.field("variables")
            assertEquals(JsonPrimitive(true), variables.field("modes").field("transitOnly"))
            val target = Point(variables.field("destinationLat").number()!!, variables.field("destinationLon").number()!!)
            targets += target
            if (target == first) {
                obj("data" to obj("planConnection" to obj("edges" to emptyList<Any>(),
                    "routingErrors" to listOf(obj("code" to "LOCATION_NOT_FOUND", "inputField" to "TO")))))
            } else response(mode = "BUS", points = listOf(start, target))
        }, { now }, { listOf(first) }, maxAttempts = 2)

        val result = generator.generate(request)
        assertEquals("success", result["status"].text())
        assertEquals(first, targets.first())
        val fallback = targets.last()
        assertTrue(distance(start, fallback) <= walkingFallbackRadius(request))
        assertTrue(distance(excluded, fallback) >= 100)
        assertEquals(fallback.toJson(), result.field("destination").field("point"))
    }

    private fun outdoorAreasAroundStart(): WildAreas {
        val ring = listOf(listOf(-73.62,45.48),listOf(-73.58,45.48),listOf(-73.58,45.52),
            listOf(-73.62,45.52),listOf(-73.62,45.48))
        return WildAreas(obj("features" to listOf(obj("geometry" to obj("type" to "Polygon", "coordinates" to listOf(ring))))))
    }

    @Test fun disconnectedWalkingOriginOffersOutdoorPointsButAnUnreachableDestinationDoesNot() = runBlocking {
        val areas = outdoorAreasAroundStart()
        val request = parseRequest(input()).copy(minutes = 15, pace = "Walk")
        val disconnected = Point(45.501, -73.6)
        val routeWithSnap = Generator(emptyList(), zones(), {
            response(minutes = 10.0, points = listOf(disconnected, end))
        }, { now }, { listOf(end) }, wildAreas = areas)
        val result = routeWithSnap.generate(request)
        assertEquals("no_trip", result["status"].text())
        assertEquals("unlinked_walking_origin", result["reason"].text())
        val targets = result["wildDestinations"].items().map(::point)
        assertTrue(targets.isNotEmpty())
        assertTrue(targets.all { distance(start, it) in 50.0..660.0 })
        assertNull(result["otp"])
        assertTrue(routeWithSnap.generate(request.copy(origin = obj(
            "label" to "Outside coverage", "point" to Point(45.53, -73.60).toJson(),
        )))["wildDestinations"].items().isEmpty())

        val destinationOnly = Generator(emptyList(), zones(), {
            obj("data" to obj("planConnection" to obj("edges" to emptyList<Any>(),
                "routingErrors" to listOf(obj("code" to "LOCATION_NOT_FOUND", "inputField" to "TO")))))
        }, { now }, { listOf(end) }, maxAttempts = 1, wildAreas = areas)
        assertNull(destinationOnly.generate(request)["wildDestinations"])
    }

    @Test fun confirmedDisconnectedOriginStopsOneWayAndLoopSearchesBeforeTheDeadline() = runTest {
        val areas = outdoorAreasAroundStart()
        val disconnected = obj("data" to obj("planConnection" to obj("edges" to emptyList<Any>(),
            "routingErrors" to listOf(obj("code" to "LOCATION_NOT_FOUND", "inputField" to "FROM")))))
        for (roundTrip in listOf(false, true)) {
            var calls = 0
            val generator = Generator(emptyList(), zones(), {
                if (++calls == 1) disconnected else awaitCancellation()
            }, { now }, { if (roundTrip) listOf(end) else listOf(end, Point(45.52, -73.60)) },
                timeoutMillis = 1_000, preparationDispatcher = StandardTestDispatcher(testScheduler), wildAreas = areas)
            val result = generator.generate(parseRequest(input()).copy(roundTrip = roundTrip))
            assertEquals(1, calls)
            assertEquals("no_trip", result["status"].text())
            assertEquals("unlinked_walking_origin", result["reason"].text())
            assertTrue(result["wildDestinations"].items().isNotEmpty())
        }
    }

    @Test fun directionLineRejectsAHoleEvenWhenBothEndpointsAreOnLand() {
        val outer = listOf(listOf(-73.62,45.48),listOf(-73.58,45.48),listOf(-73.58,45.52),
            listOf(-73.62,45.52),listOf(-73.62,45.48))
        val water = listOf(listOf(-73.601,45.501),listOf(-73.599,45.501),listOf(-73.599,45.502),
            listOf(-73.601,45.502),listOf(-73.601,45.501))
        val land = PreparedGeometry(obj("type" to "Polygon", "coordinates" to listOf(outer, water)))
        assertTrue(land.contains(start))
        assertTrue(land.contains(end))
        assertFalse(land.containsSegment(start, end))
        assertTrue(land.containsSegment(start, Point(45.507, -73.615)))
    }
}
