/*
 * Main author(s): Artiom (65%), Caio (35%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.data.trips

import androidx.compose.ui.text.intl.Locale
import com.example.rnd_transit_mtl.state.trip.TripsStore

// An adjective and an adventure word, each at most 12 characters.
internal val tripNameCatalog = listOf(
    "Bold Voyage",
    "Whimsical Quest",
    "Daring Odyssey",
    "Curious Ramble",
    "Spirited Trek",
    "Urban Expedition",
    "Hidden Adventure",
    "Wandering Jaunt",
    "Fearless Venture",
    "Secret Escape",
    "Wild Journey",
    "Unexpected Roam",
)

/** The same idea in French: an adventure word and an adjective. */
internal val frenchTripNameCatalog = listOf(
    "Voyage audacieux",
    "Quête fantasque",
    "Odyssée intrépide",
    "Balade curieuse",
    "Trek enjoué",
    "Expédition urbaine",
    "Aventure cachée",
    "Virée vagabonde",
    "Équipée hardie",
    "Évasion secrète",
    "Périple sauvage",
    "Escapade imprévue",
)

internal suspend fun suggestTripName(store: TripsStore, cloud: CloudTrips?, previousTitle: String? = null): String {
    val cloudTitles = cloud?.titlesForNaming().orEmpty()
    val current = store.state.value
    val localTitles = (current.completedTrips + current.cancelledTrips).map { it.title }
    // The app language sets the platform locale (ui/language/AppLanguage.kt).
    val catalog = if (Locale.current.language == "fr") frenchTripNameCatalog else tripNameCatalog
    return nextTripName(cloudTitles + localTitles + listOfNotNull(current.activeTrip?.trip?.title, previousTitle), catalog)
}

/** Use fresh names first, then the next number above those already used for the pair. */
internal fun nextTripName(usedTitles: List<String>, catalog: List<String> = tripNameCatalog): String {
    val normalizedTitles = usedTitles.map { it.trim().lowercase() }
    return catalog.shuffled().map { title ->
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
