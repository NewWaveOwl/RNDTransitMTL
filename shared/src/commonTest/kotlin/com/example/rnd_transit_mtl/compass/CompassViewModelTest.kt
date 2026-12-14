/*
 * Main author(s): Jimmy (99%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl.compass

import com.example.rnd_transit_mtl.ViewModels.compass.CompassHeading
import com.example.rnd_transit_mtl.ViewModels.compass.CompassState
import com.example.rnd_transit_mtl.ViewModels.compass.CompassViewModel
import com.example.rnd_transit_mtl.ViewModels.compass.freshDegrees
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CompassViewModelTest {
    private val origin = GeoPoint(0.0, 0.0)
    private val east = GeoPoint(0.0, 1.0)
    private val north = GeoPoint(1.0, 0.0)

    @Test
    fun rotationDistanceAndDestinationChangesUseLatestInputs() = runTest {
        val locations = MutableStateFlow<LocationUpdate?>(LocationUpdate.Fix(origin, 5.0, 0L))
        val headings = MutableStateFlow<CompassHeading?>(CompassHeading(0.0, 0L, reliable = true))
        val destinations = MutableStateFlow(east)
        val model = CompassViewModel { testScheduler.currentTime }
        var state: CompassState? = null
        backgroundScope.launch {
            destinations.flatMapLatest { model.observe(it, locations, headings) }.collect { state = it }
        }
        runCurrent()
        val dueEast = assertIs<CompassState.Direction>(state)
        assertEquals(90f, dueEast.pointerDegrees)
        assertFalse(dueEast.northUp)
        assertEquals(111_195.0, dueEast.distanceMeters, absoluteTolerance = 1.0)

        headings.value = CompassHeading(90.0, 0L, reliable = true)
        runCurrent()
        assertEquals(0f, assertIs<CompassState.Direction>(state).pointerDegrees)

        destinations.value = north
        runCurrent()
        assertEquals(270f, assertIs<CompassState.Direction>(state).pointerDegrees)

        headings.value = CompassHeading(359.0, 0L, reliable = true)
        runCurrent()
        assertEquals(1f, assertIs<CompassState.Direction>(state).pointerDegrees)

        locations.value = LocationUpdate.Fix(north, 5.0, 0L)
        runCurrent()
        val atDestination = assertIs<CompassState.Arrived>(state)
        assertEquals(0.0, atDestination.distanceMeters)
    }

    @Test
    fun arrivalUsesNearbyUsableFixesEvenWithoutHeading() = runTest {
        val nearby = GeoPoint(0.0, 0.00017)
        val locations = MutableStateFlow<LocationUpdate?>(LocationUpdate.Fix(nearby, 50.0, 0L))
        val headings = MutableStateFlow<CompassHeading?>(null)
        val states = CompassViewModel { 0L }.observe(origin, locations, headings)

        val arrived = assertIs<CompassState.Arrived>(states.first())
        assertEquals(18.9, arrived.distanceMeters, absoluteTolerance = 0.1)

        locations.value = LocationUpdate.Fix(GeoPoint(0.0, 0.00019), 5.0, 0L)
        assertIs<CompassState.Direction>(states.first())

        locations.value = LocationUpdate.Fix(nearby, 51.0, 0L)
        assertEquals(CompassState.LowAccuracy, states.first())
    }

    @Test
    fun expiredSamplesFallBackWithoutAnEmissionAndFreshSamplesRecover() = runTest {
        val locations = MutableStateFlow<LocationUpdate?>(LocationUpdate.Fix(origin, 5.0, 0L))
        val headings = MutableStateFlow<CompassHeading?>(CompassHeading(90.0, 0L, reliable = true))
        val model = CompassViewModel { testScheduler.currentTime }
        var state: CompassState? = null
        backgroundScope.launch { model.observe(east, locations, headings).collect { state = it } }
        runCurrent()
        assertEquals(0f, assertIs<CompassState.Direction>(state).pointerDegrees)

        advanceTimeBy(3_000)
        runCurrent()
        val fallback = assertIs<CompassState.Direction>(state)
        assertTrue(fallback.northUp)
        assertEquals(90f, fallback.pointerDegrees)

        advanceTimeBy(12_000)
        runCurrent()
        assertEquals(fallback, state)
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(CompassState.LocationStale, state)

        locations.value = LocationUpdate.Fix(origin, 5.0, testScheduler.currentTime)
        runCurrent()
        assertEquals(fallback, state)
        headings.value = CompassHeading(90.0, testScheduler.currentTime, reliable = true)
        runCurrent()
        assertEquals(0f, assertIs<CompassState.Direction>(state).pointerDegrees)
    }

    @Test
    fun lowAccuracyReadingsKeepTurningThePointerAfterTheInitialHeadingExpires() = runTest {
        val locations = MutableStateFlow<LocationUpdate?>(LocationUpdate.Fix(origin, 5.0, 0L))
        val headings = MutableStateFlow<CompassHeading?>(CompassHeading(0.0, 0L, reliable = true))
        val model = CompassViewModel { testScheduler.currentTime }
        var state: CompassState? = null
        backgroundScope.launch {
            model.observe(east, locations, headings).collect { state = it }
        }
        runCurrent()
        assertEquals(90f, assertIs<CompassState.Direction>(state).pointerDegrees)

        for (heading in listOf(30.0, 60.0, 90.0)) {
            advanceTimeBy(1_000)
            val reading = CompassHeading(heading, testScheduler.currentTime, reliable = true, lowAccuracy = true)
            assertNull(reading.freshDegrees(testScheduler.currentTime))
            headings.value = reading
            runCurrent()

            val direction = assertIs<CompassState.Direction>(state)
            assertEquals(90f - heading.toFloat(), direction.pointerDegrees)
            assertFalse(direction.northUp)
            assertTrue(direction.lowHeadingAccuracy)
        }

        advanceTimeBy(3_001)
        runCurrent()
        assertTrue(assertIs<CompassState.Direction>(state).northUp)
    }

    @Test
    fun unavailableAndUnusableSamplesGiveSpecificFeedback() = runTest {
        val locations = MutableStateFlow<LocationUpdate?>(null)
        val headings = MutableStateFlow<CompassHeading?>(null)
        val model = CompassViewModel { 1_000L }
        val states = model.observe(east, locations, headings)
        assertEquals(CompassState.WaitingForLocation, states.first())
        locations.value = LocationUpdate.PermissionDenied
        assertEquals(CompassState.PermissionRequired, states.first())
        locations.value = LocationUpdate.Unavailable
        assertEquals(CompassState.LocationUnavailable, states.first())
        locations.value = LocationUpdate.Fix(origin, 5.0)
        assertEquals(CompassState.WaitingForLocation, states.first())
        locations.value = LocationUpdate.Fix(origin, 51.0, 1_000L)
        assertEquals(CompassState.LowAccuracy, states.first())
        locations.value = LocationUpdate.Fix(origin, 5.0, 1_001L)
        assertEquals(CompassState.WaitingForLocation, states.first())
        locations.value = LocationUpdate.Fix(origin, 50.0, 1_000L)
        val fallback = assertIs<CompassState.Direction>(states.first())
        assertTrue(fallback.northUp)
        headings.value = CompassHeading(90.0, 1_000L, reliable = false)
        assertEquals(fallback, states.first())
        headings.value = CompassHeading(Double.NaN, 1_000L, reliable = true)
        assertEquals(fallback, states.first())
        headings.value = CompassHeading(90.0, 1_001L, reliable = true)
        assertEquals(fallback, states.first())
    }
}
