/*
 * Main author(s): Artiom (68%), Caio (32%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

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

    @Test
    fun frenchNamesFollowTheSameRules() {
        val catalog = frenchTripNameCatalog.toSet()
        assertEquals(catalog.size, frenchTripNameCatalog.size)
        assertEquals(tripNameCatalog.size, frenchTripNameCatalog.size)
        assertTrue(catalog.all { it.substringBefore(' ').length <= 12 && it.substringAfter(' ').length <= 12 })
        // Once every name is taken, the next round numbers them.
        val used = catalog.map { it.lowercase() }.toMutableList()
        val generated = buildSet {
            repeat(catalog.size) { add(nextTripName(used, frenchTripNameCatalog).also { used += it.lowercase() }) }
        }
        assertEquals(catalog.map { "$it 1" }.toSet(), generated)
    }
}
