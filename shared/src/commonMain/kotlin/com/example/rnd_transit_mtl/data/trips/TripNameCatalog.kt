package com.example.rnd_transit_mtl.data.trips

import com.example.rnd_transit_mtl.state.trip.TripsStore

// Historical explorer and ship pairs. Each part is at most 12 characters.
internal val tripNameCatalog = listOf(
    "Cook Endeavour",
    "Cook Resolution",
    "Darwin Beagle",
    "Shackleton Endurance",
    "Shackleton Nimrod",
    "Nansen Fram",
    "Amundsen Fram",
    "Scott Discovery",
    "Scott Terra Nova",
    "Ross Erebus",
    "Franklin Erebus",
    "Cousteau Calypso",
)

internal suspend fun suggestTripName(store: TripsStore, cloud: CloudTrips?, previousTitle: String? = null): String {
    val cloudTitles = cloud?.titlesForNaming().orEmpty()
    val current = store.state.value
    val localTitles = (current.completedTrips + current.cancelledTrips).map { it.title }
    return nextTripName(cloudTitles + localTitles + listOfNotNull(current.activeTrip?.trip?.title, previousTitle))
}

/** Use fresh names first, then the next number above those already used for the pair. */
internal fun nextTripName(usedTitles: List<String>): String {
    val normalizedTitles = usedTitles.map { it.trim().lowercase() }
    return tripNameCatalog.shuffled().map { title ->
        val base = title.lowercase()
        val highest = normalizedTitles.maxOfOrNull { used ->
            when {
                used == base -> 0
                used.startsWith("$base ") -> used.removePrefix("$base ").toIntOrNull()?.takeIf { it in 1 until Int.MAX_VALUE } ?: -1
                else -> -1
            }
        } ?: -1
        title to highest + 1
    }.minBy { it.second }.let { (title, number) ->
        if (number == 0) title else "$title $number"
    }
}
