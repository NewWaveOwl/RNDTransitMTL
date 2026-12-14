package transit

import java.time.Instant
import kotlin.math.*
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

// Translate planner constraints to OTP fields and retain the requested mode on return.
internal val planQuery=object {}.javaClass.getResource("/plan.graphql")!!.readText()
internal fun otpRequest(input: Request, end: Point, departure: Instant, allowed: Set<String>?): JsonObject {
    val transit=input.modes.filter { it !in listOf("walk","bike") }
    // Bike deliberately uses the pedestrian graph at the chosen cycling speed.
    // Combined requests keep transit access at walking pace; a direct fallback is bounded separately.
    val direct=if(input.bikeOnly || "walk" in input.modes) listOf("WALK") else emptyList()
    val modes=mutableMapOf<String,Any?>("direct" to direct,"directOnly" to transit.isEmpty(),"transitOnly" to direct.isEmpty())
    if(transit.isNotEmpty()) modes["transit"]=mapOf("access" to listOf("WALK"),"egress" to listOf("WALK"),"transfer" to listOf("WALK"),"transit" to transit.map { mapOf("mode" to modeNames.getValue(it)) })
    return obj("query" to planQuery,"variables" to obj("originLat" to input.start.latitude,"originLon" to input.start.longitude,
        "destinationLat" to end.latitude,"destinationLon" to end.longitude,"departure" to departure.toString(),"walkSpeed" to input.directSpeed,
        "modes" to modes,"filters" to allowed?.let { listOf(mapOf("include" to listOf(mapOf("routes" to it.toList())))) },"excludeRealtime" to transit.isEmpty()),
        "extensions" to obj("realtimeFeedsFromItinerary" to true,
            "realtimeFeeds" to buildList { if(transit.any { it in listOf("bus","metro") }) add("STM"); if("train" in transit) add("EXO_TRAINS") }))
}
/** Preserve OTP geometry/timing but identify the accelerated pedestrian route as Bike. */
internal fun bikeResponse(body: JsonObject, input: Request): JsonObject {
    if(!input.bikeOnly) return body
    val data=body.field("data") as? JsonObject ?: return body
    val plan=data["planConnection"] as? JsonObject ?: return body
    val edges=plan["edges"] as? JsonArray ?: return body
    val converted=edges.mapNotNull { edge ->
        val node=edge.field("node") as? JsonObject ?: return@mapNotNull null
        val legs=node["legs"].items()
        if(legs.isEmpty() || legs.any { it.field("mode").text()!="WALK" }) return@mapNotNull null
        val bikeLegs=legs.map { JsonObject(it.jsonObject + ("mode" to JsonPrimitive("BICYCLE"))) }
        JsonObject(edge.jsonObject + ("node" to JsonObject(node + ("legs" to JsonArray(bikeLegs)))))
    }
    return JsonObject(body + ("data" to JsonObject(data + ("planConnection" to JsonObject(plan + ("edges" to JsonArray(converted)))))))
}
