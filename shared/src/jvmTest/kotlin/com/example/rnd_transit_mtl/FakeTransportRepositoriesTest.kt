/*
 * Main author(s): Artiom (88%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.data.fake.FakeTransportRouteRepository
import com.example.rnd_transit_mtl.data.fake.FakeTransportTypeRepository
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Verifies that the migrated repositories load the packaged shared JSON resources. */
class FakeTransportRepositoriesTest {
    @Test
    fun repositoriesLoadSharedResources() = runBlocking {
        val types = FakeTransportTypeRepository().getTransportTypes()
        val routes = FakeTransportRouteRepository().getTransportRoutes()

        assertEquals(listOf(TransportId("train"), TransportId("rem"), TransportId("walk"), TransportId("bus"), TransportId("metro"), TransportId("bike")), types.map { it.id })
        assertEquals(18, routes.size)
        assertEquals(routes.size, routes.map { it.id }.distinct().size)
        val routeBasedIds = types.filter { it.usesRoutes }.map { it.id }.toSet()
        assertTrue(routes.all { it.transportTypeId in routeBasedIds })
        assertEquals(listOf("55", "80", "165", "401", "747"),
            routes.filter { it.transportTypeId == TransportId("bus") }.map { it.label })
    }
}
