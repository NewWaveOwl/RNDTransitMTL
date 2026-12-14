/*
 * Main author(s): Jimmy (94%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.example.rnd_transit_mtl.View.compass.CompassScreen
import com.example.rnd_transit_mtl.View.compass.LocalCompassHeadings
import com.example.rnd_transit_mtl.ViewModels.compass.CompassHeading
import com.example.rnd_transit_mtl.data.generation.oldMontrealSampleTrip
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.data.location.PlannerLocation
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.model.trip.Trip
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock

@OptIn(ExperimentalComposeUiApi::class)
class CompassInteractionTest {
    @Test
    fun compassRendersFallbackAndHidesExpiredOrUnavailableDirection() = runBlocking(Dispatchers.Main) {
        val trip = oldMontrealSampleTrip()
        val headings = MutableStateFlow<CompassHeading?>(null)
        var activeTrip: Trip? by mutableStateOf(trip)
        val location = object : PlannerLocation {
            override var currentUpdate: LocationUpdate? by mutableStateOf<LocationUpdate?>(null)
            override var fix by mutableStateOf<LocationUpdate.Fix?>(null)
            override val containsPoint: (GeoPoint) -> Boolean = { true }
            override fun request(onResult: ((LocationUpdate.Fix?) -> Unit)?) = Unit
        }
        val owner = object : LifecycleOwner, ViewModelStoreOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this).apply {
                currentState = Lifecycle.State.RESUMED
            }
            override val viewModelStore = ViewModelStore()
        }
        val scene = ImageComposeScene(412, 900) {
            CompositionLocalProvider(
                LocalLifecycleOwner provides owner,
                LocalViewModelStoreOwner provides owner,
                LocalPlannerLocation provides location,
                LocalCompassHeadings provides headings,
            ) {
                RNDTransitTheme { CompassScreen(activeTrip = activeTrip, controlsVisible = true) }
            }
        }
        try {
            var frame = 0L
            suspend fun render() {
                repeat(25) {
                    yield()
                    frame += 16_000_000L
                    scene.render(frame).close()
                }
            }
            fun nodes() = scene.semanticsOwners.flatMap { descendants(it.rootSemanticsNode) }
            fun texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
            fun pointerDescription() = nodes()
                .flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
                .singleOrNull { it.startsWith("Compass direction") }
            fun hasPointer() = pointerDescription() != null
            fun hasDistance() = texts().any { it.startsWith("Straight-line distance") }

            render()
            assertContains(texts(), "Waiting for location")
            assertFalse(hasPointer())

            val fix = LocationUpdate.Fix(trip.origin.point, 5.0, Clock.System.now().toEpochMilliseconds())
            location.fix = fix
            location.currentUpdate = fix
            render()
            assertContains(texts(), "Device heading unavailable")
            assertContains(texts(), "Mystery destination")
            // The active trip is named on the Compass (#134) while its destination stays hidden.
            assertContains(texts(), trip.title)
            assertFalse(trip.destination.label in texts())
            assertTrue(hasPointer())
            assertTrue(hasDistance())

            val firstDistance = texts().single { it.startsWith("Straight-line distance") }
            val firstPointer = pointerDescription()
            location.currentUpdate = fix.copy(point = trip.destination.point)
            render()
            assertContains(texts(), firstDistance)
            assertTrue(firstPointer == pointerDescription())

            headings.value = CompassHeading(90.0, Clock.System.now().toEpochMilliseconds(), reliable = true)
            render()
            assertFalse("Device heading unavailable" in texts())
            assertTrue(hasPointer())

            val initialDeviceDirection = pointerDescription()
            headings.value = CompassHeading(180.0, Clock.System.now().toEpochMilliseconds(), reliable = true, lowAccuracy = true)
            render()
            assertContains(texts(), "Low Compass accuracy")
            assertFalse("Device heading unavailable" in texts())
            assertTrue(pointerDescription()?.endsWith("the top of the screen") == true)
            assertFalse(initialDeviceDirection == pointerDescription())

            headings.value = null
            render()
            assertContains(texts(), "Device heading unavailable")
            assertContains(texts(), firstDistance)
            assertTrue(hasPointer())
            val firstLeg = trip.legs.first()
            activeTrip = oldMontrealSampleTrip().copy(
                destination = Place("Intermediate stop", firstLeg.end),
                legs = listOf(firstLeg),
            )
            render()
            assertTrue(hasDistance())
            assertFalse(firstDistance in texts())

            location.fix = fix.copy(point = firstLeg.end)
            render()
            assertContains(texts(), "Arrived")
            assertFalse("Device heading unavailable" in texts())
            assertFalse(hasPointer())
            assertTrue(hasDistance())
            assertTrue(nodes().any {
                "Compass dial" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
            })

            location.fix = fix.copy(timestampEpochMillis = 0L)
            render()
            assertContains(texts(), "Location out of date")
            assertFalse(hasPointer())
            assertFalse(hasDistance())

            location.currentUpdate = LocationUpdate.PermissionDenied
            render()
            assertContains(texts(), "Location permission required")
            assertFalse(hasPointer())

            activeTrip = null
            render()
            assertContains(texts(), "No active trip")
            assertContains(texts(), "Open map")
            assertFalse(hasPointer())
        } finally {
            scene.close()
            owner.viewModelStore.clear()
        }
    }

    private fun descendants(node: SemanticsNode): List<SemanticsNode> =
        listOf(node) + node.children.flatMap(::descendants)
}
