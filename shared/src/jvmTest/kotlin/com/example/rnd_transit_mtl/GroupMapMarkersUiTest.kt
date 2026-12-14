/*
 * Main author(s): Caio (91%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.example.rnd_transit_mtl.View.current_trip.ActiveMapContent
import com.example.rnd_transit_mtl.ViewModels.together.SharingStatus
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.group.GroupMapMarker
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.model.trip.pointAlongRoute
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Other group members' markers and the sharing line on the active trip (#90). */
@OptIn(ExperimentalComposeUiApi::class)
class GroupMapMarkersUiTest {
    // Moved north, as in ActiveMapContentTest, so the route sits in the visible part of the sample map.
    private val trip = guidanceTestTrip().let { base ->
        fun north(point: GeoPoint) = point.copy(latitude = point.latitude + 0.024)
        base.copy(
            origin = base.origin.copy(point = north(base.origin.point)),
            destination = base.destination.copy(point = north(base.destination.point)),
            legs = base.legs.map { it.copy(geometry = it.geometry.map(::north)) },
        )
    }
    private val ana = GroupMapMarker(UserId("ana"), "Ana", trip.pointAlongRoute(0.3f), stale = false)
    private val ben = GroupMapMarker(
        UserId("ben"), "Ben · simulated", trip.pointAlongRoute(0.6f), stale = true, lastSeen = "last seen 1 min ago",
    )

    private class Screen(content: @Composable () -> Unit) : AutoCloseable {
        private val scene = ImageComposeScene(412, 900) { RNDTransitTheme { content() } }
        private var time = 0L

        private fun nodes(): List<SemanticsNode> {
            fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
            return scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
        }

        fun render(screenshot: String? = null) {
            repeat(6) { time += 16_000_000; scene.render(time).close() }
            if (screenshot != null) scene.render(time).use { image ->
                val folder = File("build/group-previews").apply { mkdirs() }
                image.encodeToData()!!.use { File(folder, screenshot).writeBytes(it.bytes) }
            }
        }

        fun texts(): List<String> =
            nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }

        fun descriptions(): List<String> =
            nodes().flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }

        fun click(label: String) {
            val point = nodes().last {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == label } == true
            }.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
            render()
        }

        override fun close() = scene.close()
    }

    @Test
    fun theLiveMapReceivesTheGroupsMarkersAndASoloTripNone() {
        var markers by mutableStateOf(listOf(ana, ben))
        var captured: TransitMapData? = null
        Screen {
            CompositionLocalProvider(LocalTransitMap provides { data, _ -> SideEffect { captured = data } }) {
                ActiveMapContent(trip, 0.4f, true, {}, {}, groupMarkers = markers, groupSharing = SharingStatus.Sharing)
            }
        }.use { screen ->
            screen.render()
            assertEquals(listOf(ana, ben), captured?.groupMarkers)

            markers = emptyList()
            screen.render()
            assertEquals(emptyList(), captured?.groupMarkers)
        }
    }

    @Test
    fun theSampleMapLabelsEachMemberAndAStaleOneSaysWhenItWasSeen() {
        Screen { ActiveMapContent(trip, 0.4f, true, {}, {}, groupMarkers = listOf(ana, ben)) }.use { screen ->
            screen.render("active-trip-group-markers.png")
            val texts = screen.texts()

            assertTrue("Ana" in texts)
            assertTrue("Ben · simulated · last seen 1 min ago" in texts)
            assertTrue("Group member Ana, live" in screen.descriptions())
            assertTrue(screen.descriptions().any { "Ben · simulated · last seen 1 min ago" in it && "live" !in it })
        }
    }

    @Test
    fun theSharingLineStopsAndSharesAgain() {
        var status by mutableStateOf(SharingStatus.Sharing)
        val events = mutableListOf<String>()
        Screen {
            ActiveMapContent(
                trip, 0.4f, true, {}, {},
                groupSharing = status,
                onStopSharing = { events += "stop"; status = SharingStatus.Stopped },
                onResumeSharing = { events += "resume"; status = SharingStatus.Sharing },
            )
        }.use { screen ->
            screen.render()
            assertTrue("Sharing your location with the group" in screen.texts())
            screen.click("Stop sharing")
            assertTrue("Location sharing is off" in screen.texts())
            screen.click("Share again")
            assertEquals(listOf("stop", "resume"), events)

            status = SharingStatus.Unavailable
            screen.render()
            assertTrue("Can't share your location right now" in screen.texts())

            status = SharingStatus.Off
            screen.render()
            assertFalse(screen.texts().any { "location" in it.lowercase() && "shar" in it.lowercase() })
        }
    }
}
