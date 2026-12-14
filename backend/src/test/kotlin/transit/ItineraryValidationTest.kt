package transit

import kotlin.random.Random
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

/** Checks boarding windows, allowed modes, zones and the geometry used for retries. */
class ItineraryValidationTest : GenerationFixture() {
    private fun timedLeg(mode: String, from: Point, to: Point, boarding: Long, arrival: Long, delay: Long? = null): JsonObject {
        fun time(seconds: Long) = obj("scheduledTime" to now.plusSeconds(seconds).toString(),
            "estimated" to delay?.let { obj("time" to now.plusSeconds(seconds + it).toString()) })
        return obj("mode" to mode, "route" to obj("gtfsId" to "STM:55"), "distance" to distance(from, to),
            "duration" to arrival - boarding, "realTime" to (delay != null), "start" to time(boarding),
            "end" to time(arrival), "legGeometry" to obj("length" to 2, "points" to encode(listOf(from, to))))
    }

    @Test fun firstBoardingCapsTheWaitIncludingTimeBeforeAccessWalking() = runBlocking {
        val stop = Point(45.505, -73.6)
        val request = parseRequest(input(modes = listOf("bus"))).copy(minutes = 90)
        for ((boarding, delay, expected) in listOf(
            Triple(2100L, null, "success"), Triple(2101L, null, "no_trip"), Triple(2100L, 1L, "no_trip"),
        )) {
            val generator = generator {
                planResponse(timedLeg("WALK", start, stop, 1500, 1800),
                    timedLeg("BUS", stop, end, boarding, boarding + 600, delay))
            }
            assertEquals(expected, generator.generate(request)["status"].text())
        }
    }

    @Test fun fixedDestinationAppliesTheCapToEachTransferExcludingWalking() = runBlocking {
        val busStop = Point(45.503, -73.6)
        val trainStation = Point(45.506, -73.6)
        val request = parseRequest(input(modes = listOf("bus"))).copy(
            minutes = 120, modes = listOf("bus", "train"), zones = mapOf("bus" to listOf("A"), "train" to listOf("A")),
            destination = obj("label" to "Fixed stop", "point" to end.toJson()),
        )
        for (extra in listOf(0L, 1L)) {
            val generator = generator {
                planResponse(timedLeg("BUS", start, busStop, 1800, 2400),
                    timedLeg("WALK", busStop, trainStation, 3300, 3600),
                    timedLeg("RAIL", trainStation, end, 4500 + extra, 5100 + extra))
            }
            assertEquals(if (extra == 0L) "success" else "no_trip", generator.generate(request)["status"].text())
        }
    }

    @Test fun fixedDestinationRejectsBoardingBeforeThePreviousLegActuallyArrives() = runBlocking {
        val transferStop = Point(45.505, -73.6)
        val request = parseRequest(input(modes = listOf("bus"))).copy(
            modes = listOf("bus", "train"), zones = mapOf("bus" to listOf("A"), "train" to listOf("A")),
            destination = obj("label" to "Fixed stop", "point" to end.toJson()),
        )
        for ((boarding, expected) in listOf(600L to "no_trip", 720L to "success")) {
            val generator = generator {
                planResponse(timedLeg("BUS", start, transferStop, 0, 480, delay = 240),
                    timedLeg("RAIL", transferStop, end, boarding, 1_500))
            }
            assertEquals(expected, generator.generate(request)["status"].text())
        }
    }
    @Test fun namesBindToSpeedsAndGraphqlUsesMetresPerSecond() {
        walkingSpeeds.forEach { (pace,kmh) ->
            val r=parseRequest(input(pace)); val request=otpRequest(r,end,now,null)
            assertEquals(kmh/3.6,request.field("variables").field("walkSpeed").number()!!,1e-9)
            assertTrue(request["query"].text()!!.contains("speed: $"+"walkSpeed"))
        }
    }
    @Test fun transitRetainsWalkingAccessAndRealtimeScope() {
        val r=otpRequest(parseRequest(input(modes=listOf("bus"))),end,now,null)
        assertEquals(listOf("STM"),r.field("extensions").field("realtimeFeeds").strings())
        assertEquals(JsonPrimitive(true),r.field("extensions").field("realtimeFeedsFromItinerary"))
        assertEquals(listOf("WALK"),r.field("variables").field("modes").field("transit").field("access").strings())
        assertEquals(JsonPrimitive(false),r.field("variables").field("excludeRealtime"))
    }
    @Test fun busGenerationPreservesExoSectorNamespaceAndFeedHealth()=runBlocking {
        val original=response(mode="BUS")
        val text=original.toString().replace("STM:55","EXO_BUS_CITSO:10")
        val health=obj("realtimeByFeed" to obj("EXO_BUS_CITSO" to obj("tripUpdates" to obj("state" to "fresh"))))
        val body=JsonObject(json.parseToJsonElement(text).jsonObject + ("extensions" to health))
        val result=generator { query ->
            assertEquals(JsonPrimitive(true),query.field("extensions").field("realtimeFeedsFromItinerary"))
            body
        }.generate(parseRequest(input(modes=listOf("bus"))))
        assertEquals("success",result["status"].text())
        assertEquals("EXO_BUS_CITSO:10",result.field("otp").field("data").field("planConnection").field("edges").items().single()
            .field("node").field("legs").items().single().field("route").field("gtfsId").text())
        assertEquals(health,result.field("otp").field("extensions"))
    }
    @Test fun randomCoordinatesNeedNoStopCatalogueAndExcludePrevious() {
        val r=parseRequest(input()); val a=candidates(r,Random(123)); assertEquals(a,candidates(r,Random(123)))
        assertTrue(a.isNotEmpty()); assertTrue(a.all(::inServiceArea))
        assertTrue(a.all { distance(start,it)>0 && distance(start,it)<1500 })
        val b=candidates(r.copy(excluded=a.take(10)),Random(123)); assertTrue(b.all { p -> a.take(10).none { distance(p,it)<100 } })
        assertTrue(candidates(r.copy(minutes=5)).isNotEmpty())
    }
    @Test fun polygonHolesAreExcluded() {
        val geometry=obj("type" to "Polygon","coordinates" to listOf(listOf(listOf(-74,45),listOf(-73,45),listOf(-73,46),listOf(-74,46),listOf(-74,45)),listOf(listOf(-73.7,45.4),listOf(-73.5,45.4),listOf(-73.5,45.6),listOf(-73.7,45.6),listOf(-73.7,45.4))))
        assertFalse(inPolygon(start,geometry)); assertTrue(inPolygon(Point(45.8,-73.8),geometry))
    }
    @Test fun validatesWholeMinutesPaceModesAndZones() {
        listOf(5,6,7,37,359,360).forEach { minutes ->
            assertEquals(minutes,parseRequest(JsonObject(input() + ("plannedMinutes" to JsonPrimitive(minutes)))).minutes)
        }
        listOf(0.0,4.0,5.5,360.5,361.0).forEach { minutes ->
            try { parseRequest(JsonObject(input() + ("plannedMinutes" to JsonPrimitive(minutes)))); fail("Invalid minutes accepted: $minutes") }
            catch(_: InputError) { }
        }
        listOf(input("Sprint"),input(modes=listOf("REM")),JsonObject(input(modes=listOf("bus"))+ ("zonesByTransport" to obj("bus" to listOf("1"))))).forEach { raw ->
            try { parseRequest(raw); fail("Invalid request accepted") } catch(_: InputError) { }
        }
    }
    @Test fun rejectsDisconnectedGeometryAndUnselectedModes()=runBlocking {
        assertEquals("no_trip",generator { response(points=listOf(Point(45.6,-73.6),end)) }.generate(parseRequest(input()))["status"].text())
        assertEquals("no_trip",generator { response(mode="RAIL") }.generate(parseRequest(input()))["status"].text())
    }
    @Test fun unknownFareZonesFailClosed() { try { FareZones(obj("type" to "FeatureCollection","features" to emptyList<Any>())); fail() } catch(_: IllegalArgumentException) { } }
    @Test fun selectedLinesPreserveOtherModes() {
        val r=parseRequest(input(modes=listOf("walk","bus"))).copy(lines=listOf("bus:55"))
        val routes=listOf(obj("gtfsId" to "STM:55","mode" to "BUS","shortName" to "55"))
        assertEquals(setOf("STM:55"),allowedLines(r,routes))
        try { allowedLines(r.copy(lines=listOf("bus:999")),routes); fail() } catch(_: InputError) { }
    }
    @Test fun cancellationAndTimeoutDoNotFabricateRoutes()=runBlocking {
        val slow=Generator(emptyList(),zones(),{ delay(1000);response() },{now},{listOf(end)},10)
        assertEquals("timeout",slow.generate(parseRequest(input()))["status"].text())
        try { generator { throw CancellationException("cancelled") }.generate(parseRequest(input())); fail() } catch(_: CancellationException) { }
    }
    @Test fun apiDistinguishesInvalidAuthAndProviderFailures()=runBlocking {
        val api=Api(generator { response() })
        assertEquals(400,api.handle("application/json",null) { "{" }.first)
        assertEquals(400,api.handle("text/plain",null) { input().toString() }.first)
        assertEquals(400,api.handle("application/json",null) { "x".repeat(16385) }.first)
        assertEquals(401,Api(generator { response() },{null}).handle("application/json",null) { input().toString() }.first)
        assertEquals(503,Api(generator { throw ProviderError("offline") }).handle("application/json",null) { input().toString() }.first)
        assertEquals(200,api.handle("application/json",null) { input().toString() }.first)
    }
    @Test fun apiCapsConcurrentGeneration()=runBlocking {
        val entered=CompletableDeferred<Unit>(); val release=CompletableDeferred<Unit>(); var count=0
        var identity=0
        val api=Api(generator { if(++count==4) entered.complete(Unit); release.await(); response() },authorize={ "user-${identity++}" })
        val jobs=List(4) { async { api.handle("application/json",null) { input().toString() } } }
        entered.await()
        val busy=api.handle("application/json",null) { input().toString() }
        assertEquals(503,busy.first)
        assertEquals("capacity",busy.second["reason"].text())
        assertEquals(1.0,busy.second["retryAfterSeconds"].number()!!,0.0)
        release.complete(Unit); jobs.awaitAll()
        Unit
    }
    @Test fun orientationRoundsFractionalKilometres() { assertEquals(76L,orientationSeconds(1251.0)) }
    @Test fun zoneChecksIncludeIntermediateTransitGeometry()=runBlocking {
        fun square(low: Double,high: Double)=listOf(listOf(-73.7,low),listOf(-73.5,low),listOf(-73.5,high),listOf(-73.7,high),listOf(-73.7,low))
        val features=listOf("A","B","C","D").map { zone ->
            val geometry=if(zone=="A") obj("type" to "MultiPolygon","coordinates" to listOf(listOf(square(45.49,45.503)),listOf(square(45.507,45.52))))
                else obj("type" to "Polygon","coordinates" to listOf(square(45.503,45.507)))
            obj("properties" to obj("zone" to zone),"geometry" to geometry)
        }
        val z=FareZones(obj("type" to "FeatureCollection","features" to features))
        val generator=Generator(emptyList(),z,{ response(mode="BUS") },{now},{listOf(end)})
        assertEquals("no_trip",generator.generate(parseRequest(input(modes=listOf("bus"))))["status"].text())
    }

    @Test fun selectedModesAreAlternativesAndWalkMustBeExplicit()=runBlocking {
        assertEquals("success",generator { response() }.generate(parseRequest(input(modes=listOf("walk","bus"))))["status"].text())
        assertEquals("success",generator { response(mode="BUS") }.generate(parseRequest(input(modes=listOf("walk","bus"))))["status"].text())
        assertEquals("no_trip",generator { response() }.generate(parseRequest(input(modes=listOf("bus"))))["status"].text())
        val multipleTransit=parseRequest(input(modes=listOf("bus"))).copy(modes=listOf("bus","metro"),zones=mapOf("bus" to listOf("A"),"metro" to listOf("A")))
        assertEquals("success",generator { response(mode="BUS") }.generate(multipleTransit)["status"].text())
        val middle=Point(45.505,-73.6)
        val walk=response(points=listOf(start,middle)).field("data").field("planConnection").field("edges").items().single().field("node").field("legs").items().single()
        val bus=response(mode="BUS",points=listOf(middle,end)).field("data").field("planConnection").field("edges").items().single().field("node").field("legs").items().single()
        val itinerary=obj("legs" to listOf(walk,bus))
        assertTrue(accepts(itinerary,parseRequest(input(modes=listOf("bus"))),end,zones(),null))
    }
    @Test fun laterCloserCandidateWinsAndEqualDurationKeepsFirst()=runBlocking {
        val other=Point(45.52,-73.6); var calls=0
        val g=Generator(emptyList(),zones(),{ query ->
            calls++
            val target=Point(query.field("variables").field("destinationLat").number()!!,query.field("variables").field("destinationLon").number()!!)
            response(if(calls==1) 10.0 else 25.0,points=listOf(start,target))
        },{now},{listOf(end,other)})
        val result=g.generate(parseRequest(input()))
        assertEquals(1560.0,result["elapsedSeconds"].number()!!,0.0)
        assertEquals(other.toJson(),result.field("destination").field("point"))
        val tie=Generator(emptyList(),zones(),{ query ->
            response(points=listOf(start,Point(query.field("variables").field("destinationLat").number()!!,query.field("variables").field("destinationLon").number()!!)))
        },{now},{listOf(end,other)}).generate(parseRequest(input()))
        assertEquals(end.toJson(),tie.field("destination").field("point"))
    }
    @Test fun deadlineReturnsBestButParentCancellationStillWins()=runBlocking {
        var calls=0
        val g=Generator(emptyList(),zones(),{
            if(++calls==1) response() else { delay(10_000); response() }
        },{now},{listOf(end,Point(45.52,-73.6))},100)
        assertEquals("success",g.generate(parseRequest(input()))["status"].text())
        calls=0
        val entered=CompletableDeferred<Unit>()
        val cancellable=Generator(emptyList(),zones(),{
            if(++calls==1) response() else { entered.complete(Unit); delay(10_000); response() }
        },{now},{listOf(end,Point(45.52,-73.6))},5000)
        val job=async { cancellable.generate(parseRequest(input())) }
        entered.await(); job.cancel()
        try { job.await(); fail("Cancelled generation returned a result") } catch(_: CancellationException) { }
    }
    @Test fun searchBudgetUsesWholeHours() {
        mapOf(5 to 20L,30 to 20L,59 to 20L,60 to 21L,61 to 21L,119 to 21L,120 to 22L,360 to 26L).forEach { (minutes,seconds) ->
            assertEquals(seconds,searchBudgetSeconds(minutes))
        }
    }

    @Test fun networkCandidatesRespectLinesZonesAndExclusions()=runBlocking {
        val route=obj("gtfsId" to "STM:55","mode" to "BUS","stops" to listOf(obj("lat" to end.latitude,"lon" to end.longitude)))
        val r=parseRequest(input(modes=listOf("bus")))
        assertEquals(listOf(end),destinationCandidates(r,listOf(route),zones(),setOf("STM:55")))
        assertTrue(end in destinationCandidates(parseRequest(input()),listOf(route),zones(),null))
        assertFalse(end in destinationCandidates(r.copy(excluded=listOf(end)),listOf(route),zones(),setOf("STM:55")))
        assertFalse(end in destinationCandidates(r,listOf(route),zones(),setOf("STM:99")))
    }
    @Test fun overBudgetRouteFeedsLinkedGeometryBackIntoSearch()=runBlocking {
        val middle=Point(45.505,-73.6); var calls=0
        val g=Generator(emptyList(),zones(),{ query ->
            if(++calls==1) response(40.0,points=listOf(start,middle,end)) else {
                assertEquals(middle.latitude,query.field("variables").field("destinationLat").number()!!,0.0)
                response(25.0,points=listOf(start,middle))
            }
        },{now},{listOf(end)})
        val result=g.generate(parseRequest(input()))
        assertEquals(middle.toJson(),result.field("destination").field("point"))
        assertEquals(2,calls)
    }

    @Test fun overBudgetRouteWithMissingLegGeometryKeepsNextDestination() = runBlocking {
        val middle = Point(45.505, -73.6)
        val next = Point(45.52, -73.6)
        val attempted = mutableListOf<Point>()
        val partial = planResponse(
            obj("mode" to "WALK", "distance" to 500, "legGeometry" to obj("points" to encode(listOf(start, middle, end)))),
            obj("mode" to "WALK", "distance" to 500, "end" to obj("scheduledTime" to now.plusSeconds(2400).toString())),
        )
        val generator = Generator(
            emptyList(), zones(),
            route = { query ->
                val variables = query.field("variables")
                val target = Point(
                    requireNotNull(variables.field("destinationLat").number()),
                    requireNotNull(variables.field("destinationLon").number()),
                )
                attempted += target
                when (target) {
                    end -> partial
                    next -> response(points = listOf(start, next))
                    else -> emptyPlanningResponse()
                }
            },
            now = { now }, sample = { listOf(end, next) }, maxAttempts = 2,
        )

        val result = generator.generate(parseRequest(input()))
        assertEquals(listOf(end, next), attempted)
        assertEquals("success", result.field("status").text())
        assertEquals(next.toJson(), result.field("destination").field("point"))
    }

    @Test fun overBudgetRouteWithEmptyLegPolylineStillShortensRemainingGeometry() = runBlocking {
        val middle = Point(45.505, -73.6)
        var calls = 0
        val emptySecondLeg = planResponse(
            obj("mode" to "WALK", "distance" to 1000, "legGeometry" to obj("points" to encode(listOf(start, middle, end)))),
            obj(
                "mode" to "WALK",
                "distance" to 0,
                "end" to obj("scheduledTime" to now.plusSeconds(2400).toString()),
                "legGeometry" to obj("points" to ""),
            ),
        )
        val generator = Generator(
            emptyList(), zones(),
            route = { query ->
                if (++calls == 1) {
                    emptySecondLeg
                } else {
                    assertEquals(middle.latitude, query.field("variables").field("destinationLat").number()!!, 0.0)
                    response(25.0, points = listOf(start, middle))
                }
            },
            now = { now }, sample = { listOf(end) },
        )

        val result = generator.generate(parseRequest(input()))
        assertEquals("success", result.field("status").text())
        assertEquals(middle.toJson(), result.field("destination").field("point"))
        assertEquals(2, calls)
    }
}
