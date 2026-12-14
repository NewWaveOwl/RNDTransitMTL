package transit

import java.time.Duration
import java.time.Instant
import kotlin.math.*
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

/** Rejects unusable itineraries before ranking. Cancellation must still stop the search. */
internal fun accepts(itinerary: JsonElement,input: Request,end: Point,zones: FareZones,allowed: Set<String>?,
    originLink: OriginLink? = null, outwardPath: OutwardRoute? = null, check: ()->Unit = {}): Boolean = try {
    var previous=input.start; var meters=0.0
    val legs=itinerary.field("legs").items()
    val geometry = outwardPath?.let { mutableListOf<List<Point>>() }
    require(legs.isNotEmpty())
    require("walk" in input.modes || legs.any { it.field("mode").text() != "WALK" })
    if(input.walkBike) {
        fun amount(mode: String,key: String)=legs.filter { it.field("mode").text()==mode }.sumOf { it.field(key).number() ?: 0.0 }
        val walking=amount("WALK","distance"); val cycling=amount("BICYCLE","distance")
        val walkingTime=amount("WALK","duration"); val cyclingTime=amount("BICYCLE","duration")
        require(walking>0 && cycling>walking && walkingTime>0 && cyclingTime>walkingTime)
    }
    legs.forEachIndexed { index, leg ->
        check()
        val mode=modeNames.entries.firstOrNull { it.value==leg.field("mode").text() }?.key ?: error("Unknown mode")
        val access=mode=="walk" && input.modes.any { it !in listOf("walk","bike") }
        require(mode in input.modes || access)
        val distance=leg.field("distance").number() ?: error("Missing distance")
        val duration=leg.field("duration").number() ?: error("Missing duration")
        require(distance.isFinite() && distance>=0 && duration.isFinite() && duration>=0); meters+=distance
        val points=decodePolyline(leg.field("legGeometry").field("points").text() ?: error("Missing geometry"),check)
        require(points.size>=2 && points.size.toDouble()==leg.field("legGeometry").field("length").number())
        val connects = distance(previous, points.first()) <= 35
        if (index == 0) originLink?.observe(connects)
        require(connects)
        require(points.all(::inServiceArea))
        geometry?.add(points)
        if(mode !in listOf("walk","bike")) {
            val route=leg.field("route").field("gtfsId").text() ?: error("Missing route")
            require(allowed==null || route in allowed)
            val selected=input.zones.getValue(mode)
            points.forEachIndexed { i,p ->
                require(zones.allows(p,selected,check))
                if(i>0) {
                    val a=points[i-1]; val steps=ceil(distance(a,p)/100).toInt()
                    for(step in 1 until steps) { check(); require(zones.allows(Point(a.latitude+(p.latitude-a.latitude)*step/steps,a.longitude+(p.longitude-a.longitude)*step/steps),selected,check)) }
                }
            }
        }
        previous=points.last()
    }
    meters>0 && distance(previous,end)<=35 && (geometry == null || outwardPath.allows(geometry, check))
} catch (cancelled: CancellationException) { throw cancelled } catch (_: IllegalArgumentException) { false } catch (_: IllegalStateException) { false } catch (_: NoSuchElementException) { false }
internal fun elapsed(itinerary: JsonElement,start: Instant): Long? {
    val duration=itinerary.field("duration").number() ?: return null
    if(!duration.isFinite() || duration<=0) return null
    val legs=itinerary.field("legs").items()
    val last=legs.lastOrNull() ?: return null
    if (!transitWaitsFit(legs, start)) return null
    val arrival=legTime(last,"end") ?: return null
    val seconds=(arrival.toEpochMilli()-start.toEpochMilli())/1000.0
    return if(seconds>0) ceil(max(seconds,duration)).toLong() else null
}

private fun legTime(leg: JsonElement, endpoint: String): Instant? {
    val time = leg.field(endpoint)
    val estimated = time.field("estimated").field("time").text().takeIf { leg.field("realTime") == JsonPrimitive(true) }
    val timestamp = estimated ?: time.field("scheduledTime").text() ?: return null
    return runCatching { Instant.parse(timestamp) }.getOrNull()
}

private val maxBoardingWait = Duration.ofMinutes(30)
private val scheduledTransitModes = setOf("BUS", "SUBWAY", "RAIL")

/** Count idle time before each boarding, including slack OTP puts before access or transfer walking. */
private fun transitWaitsFit(legs: List<JsonElement>, departure: Instant): Boolean {
    val lastBoarding = legs.indexOfLast { it.field("mode").text() in scheduledTransitModes }
    var readyAt = departure
    var waiting = Duration.ZERO
    for (index in 0..lastBoarding) {
        val leg = legs[index]
        val boarding = leg.field("mode").text() in scheduledTransitModes
        val start = legTime(leg, "start") ?: return false
        val end = legTime(leg, "end") ?: return false
        if (end < start || end < readyAt) return false
        if (boarding && start < readyAt) return false
        if (start > readyAt) waiting += Duration.between(readyAt, start)
        if (waiting > maxBoardingWait) return false
        if (boarding) waiting = Duration.ZERO
        readyAt = end
    }
    return true
}
