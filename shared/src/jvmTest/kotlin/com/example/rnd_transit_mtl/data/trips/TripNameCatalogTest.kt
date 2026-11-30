package com.example.rnd_transit_mtl.data.trips

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TripNameCatalogTest {
    @Test
    fun eachAdventureNameIsUsedBeforeNumberingRepeatsForThisHistory() {
        val used = mutableListOf("Trip 1", "Custom trip")
        val catalog = tripNameCatalog.toSet()
        assertEquals(catalog.size, tripNameCatalog.size)
        assertTrue(catalog.all { it.substringBefore(' ').length <= 12 && it.substringAfter(' ').length <= 12 })

        repeat(3) { number ->
            val generated = buildList {
                repeat(catalog.size) {
                    val next = nextTripName(used)
                    add(next)
                    used += next.lowercase()
                }
            }
            assertEquals(catalog.map { if (number == 0) it else "$it $number" }.toSet(), generated.toSet())
        }
        assertTrue(nextTripName(emptyList()) in catalog)
    }
}
