package com.example.achievementtracker

import kotlinx.serialization.json.*

internal data class Rider(
    val place: Int,
    val position: Int,
    val score: Double,
    val mine: Boolean,
    val nickname: String? = null,
) {
    val label: String get() = when {
        mine && nickname != null -> "$nickname (you)"
        mine -> "You"
        else -> nickname ?: "Rider $position"
    }
}

internal data class Statistics(
    val trips: Long,
    val walked: Double?,
    val metres: Double,
    val badges: Set<String>,
    val boards: Map<String, List<Rider>>,
    val guest: Boolean = false,
)

internal fun readStatistics(raw: String): Statistics? = runCatching {
    val stats = if (raw.startsWith("{")) {
        val obj = Json.parseToJsonElement(raw).jsonObject
        val guest = obj["guest"]?.jsonPrimitive?.boolean == true
        Statistics(
            obj.getValue("trips").jsonPrimitive.long,
            obj["walked"]?.jsonPrimitive?.double,
            obj.getValue("metres").jsonPrimitive.double,
            obj.getValue("badges").jsonArray.map { it.jsonPrimitive.content }.toSet(),
            if (guest) emptyMap() else buildMap {
                obj["leaders"]?.let { put("badges", it.riders()) }
                obj["boards"]?.jsonObject?.forEach { (key, rows) -> put(key, rows.riders()) }
            },
            guest = guest,
        )
    } else {
        // Original three-field callback used by older launchers and web builds.
        val parts = raw.split('|')
        require(parts.size == 3)
        val trips = parts[0].toLong()
        val walked = parts[1].toDouble()
        val metres = parts[2].toDouble()
        Statistics(trips, walked, metres, buildSet {
            if (trips >= 1) add("first_trip")
            if (walked >= 1000) add("first_km")
            if (trips >= 10) add("ten_trips")
            if (metres >= 100000) add("hundred_km")
        }, emptyMap())
    }
    stats.also {
        require(it.trips >= 0 && it.metres.isFinite() && it.metres >= 0)
        require(it.walked == null || it.walked in 0.0..it.metres)
    }
}.getOrNull()


private fun JsonElement.riders() = jsonArray.map {
    val row = it.jsonObject
    Rider(row.getValue("place").jsonPrimitive.int, row.getValue("position").jsonPrimitive.int,
        row.getValue("score").jsonPrimitive.double, row.getValue("mine").jsonPrimitive.boolean,
        // Older servers sent full nicknames. Fall back to the rider number for those rows.
        row["nickname"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.endsWith('…') && it.length > 1 })
}

internal enum class Ranking(val key: String, val title: String, val unit: String = "km") {
    Walk("walk", "most walked"),
    Bike("bike", "most biked"),
    Total("total", "most travelled"),
    Train("train", "train distance"),
    Metro("metro", "metro distance"),
    Bus("bus", "bus distance"),
    Time("time", "route time", "time"),
    Trips("trips", "most trips", "trips"),
    Badges("badges", "most achievements", "badges");

    fun format(score: Double): String = when (this) {
        Trips, Badges -> score.toLong().toString()
        Time -> {
            val seconds = score.toLong()
            "${seconds / 3600}h ${seconds / 60 % 60}m ${seconds % 60}s"
        }
        else -> if (score < 10) "<0.01" else (kotlin.math.round(score / 10) / 100).toString()
    }
}
