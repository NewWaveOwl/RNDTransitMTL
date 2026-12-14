/*
 * Main author(s): Artiom (96%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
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
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import com.example.rnd_transit_mtl.View.history.previews.unreviewedHistoryPreviewTrip
import com.example.rnd_transit_mtl.View.profile.AchievementUnlockOverlay
import com.example.rnd_transit_mtl.View.profile.AchievementUnlockQueue
import com.example.rnd_transit_mtl.View.profile.Badge
import com.example.rnd_transit_mtl.View.profile.LocalAchievementPreviewQueue
import com.example.rnd_transit_mtl.View.profile.ProfileAchievements
import com.example.rnd_transit_mtl.View.profile.achievementMotion
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.authentication.LocalAccountSession
import com.example.rnd_transit_mtl.data.trips.AchievementRepository
import com.example.rnd_transit_mtl.data.trips.LocalProfileAchievementCache
import com.example.rnd_transit_mtl.data.trips.ProfileAchievement
import com.example.rnd_transit_mtl.data.trips.ProfileAchievementCache
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.trip.TripStatus
import com.example.rnd_transit_mtl.navigation.CompassScreenKey
import com.example.rnd_transit_mtl.navigation.CurrentTripScreenKey
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.navigation.Navigator
import com.example.rnd_transit_mtl.navigation.ProfileScreenKey
import com.example.rnd_transit_mtl.navigation.SettingsScreenKey
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.TripsStore
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalSharedTransitMapHost
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.russhwolf.settings.PropertiesSettings
import java.io.File
import java.util.Properties
import javax.imageio.ImageIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.jetbrains.compose.resources.getString

@OptIn(ExperimentalComposeUiApi::class)

/** The badge name in English, as the JVM tests render it. */
private val Badge.text: String get() = kotlinx.coroutines.runBlocking { getString(label) }

class AchievementUnlockTest {
    @Test
    fun motionCompletesEachPhaseInOrder() {
        fun at(time: Int) = achievementMotion(time.toFloat(), 0f)
        assertEquals(1f, at(0).drop)
        assertTrue(at(295).confetti < 0f)
        assertEquals(0f, at(296).confetti)
        assertEquals(13f, at(296).bounceDp)
        assertEquals(-6f, at(424).bounceDp)
        assertEquals(0f, at(544).bounceDp)
        assertEquals(0f, at(544).color)
        assertTrue(at(750).color in 0.1f..0.9f)
        assertEquals(1f, at(984).color)
        assertEquals(0f, at(1064).slide)
        assertTrue(at(1200).slide in 0.1f..0.9f)
        assertEquals(1f, at(1320).slide)
        assertEquals(0f, at(1320).expand)
        assertTrue(at(1450).expand > at(1450).text)
        assertEquals(1f, at(1725).expand)
        assertEquals(1f, at(1725).text)
        assertTrue(at(2000).confetti >= 0.8f)
        assertEquals(1f, achievementMotion(2296f, 1f).dismiss)
    }

    @Test
    fun simultaneousAwardsAndRepeatedPreviewsKeepTheirIndependentPlacesInTheQueue() {
        val queue = AchievementUnlockQueue()
        queue.preview(Badge.FirstTrip)
        val preview = assertNotNull(queue.current)
        queue.earned(setOf(Badge.FirstTrip.id, Badge.Night.id))
        queue.earned(setOf(Badge.FirstTrip.id))
        queue.preview(Badge.FirstTrip)
        assertEquals(preview, queue.current)
        queue.complete(preview)
        for (badge in listOf(Badge.FirstTrip, Badge.Night, Badge.FirstTrip)) {
            val item = assertNotNull(queue.current)
            assertEquals(badge, item.badge)
            queue.complete(item)
        }
        assertNull(queue.current)
    }

    @Test
    fun onlyAProgressWriteWithANewlyEarnedBadgeProducesAnEvent() = runBlocking<Unit> {
        val first = ProfileAchievement(Badge.FirstTrip.id, true, 20, 40, 50.0)
        val night = ProfileAchievement(Badge.Night.id, false, 2, 40, 5.0)
        val group = ProfileAchievement(Badge.Group.id, false, 2, 40, 5.0)
        val distance = ProfileAchievement(Badge.HundredKm.id, false, 2, 40, 5.0)
        var rows = listOf(first, night, group, distance)
        var offline = false
        val awardSources = mutableMapOf<String, Set<String>>()
        val repository = object : AchievementRepository {
            override suspend fun list(): List<ProfileAchievement> {
                check(!offline)
                return rows
            }
            override suspend fun awardedBy(sourceIds: Set<String>): Set<String> =
                sourceIds.flatMap { awardSources[it].orEmpty() }.toSet()
            override suspend fun recordWildModeCompletion(owner: String, sourceId: String?) = error("Unexpected Wild Mode write")
        }
        val settings = PropertiesSettings(Properties())
        val awards = mutableListOf<Set<String>>()
        val cache = ProfileAchievementCache("account:test", repository, settings, onUnlocked = { awards.add(it) })
        val badgeIds = rows.map { it.badge }
        cache.refreshIfNeeded(badgeIds)
        val savedNight = night.copy(earned = true)
        cache.recordProgress { rows = listOf(first, savedNight, group, distance) }
        cache.refreshIfNeeded(badgeIds)
        assertTrue(awards.isEmpty(), "Startup and imported trip data must be silent")

        cache.recordProgress(sourceId = "live-trip") {
            rows = listOf(first, savedNight, group.copy(earned = true), distance.copy(earned = true))
            awardSources["live-trip"] = setOf(group.badge, distance.badge)
            offline = true
        }
        assertFailsWith<IllegalStateException> { cache.refreshIfNeeded(badgeIds) }
        offline = false
        cache.refreshIfNeeded(badgeIds)
        assertEquals(listOf(setOf(group.badge, distance.badge)), awards)
        cache.invalidate()
        cache.refreshIfNeeded(badgeIds)
        ProfileAchievementCache("account:test", repository, settings, onUnlocked = { awards.add(it) })
            .refreshIfNeeded(badgeIds)
        assertEquals(1, awards.size)
    }

    @Test
    fun aTimedOutReadCannotLoseOrMisattributeAwardsFromTheFollowingWrite() = runTest {
        val first = ProfileAchievement(Badge.FirstTrip.id, true, 20, 40, 50.0)
        val night = ProfileAchievement(Badge.Night.id, false, 2, 40, 5.0)
        val group = ProfileAchievement(Badge.Group.id, false, 2, 40, 5.0)
        var timeOut = true
        var written = false
        var synced = false
        val submittedSources = mutableListOf<Set<String>>()
        val repository = object : AchievementRepository {
            override suspend fun list(): List<ProfileAchievement> {
                if (timeOut) delay(2_000)
                return listOf(first, night.copy(earned = written), group.copy(earned = synced))
            }

            override suspend fun awardedBy(sourceIds: Set<String>): Set<String> {
                submittedSources += sourceIds.toSet()
                return if (written && "live-trip" in sourceIds) setOf(night.badge) else emptySet()
            }

            override suspend fun recordWildModeCompletion(owner: String, sourceId: String?) =
                error("Unexpected Wild Mode write")
        }
        val awards = mutableListOf<Set<String>>()
        val cache = ProfileAchievementCache(
            "account:timeout", repository, PropertiesSettings(Properties()), onUnlocked = { awards.add(it) },
        )
        val badges = listOf(first, night, group).map { it.badge }

        assertNull(withTimeoutOrNull(1_500) { cache.refreshIfNeeded(badges) })
        assertNull(cache.rows, "The write must work without a cached baseline")
        assertEquals(true, withTimeoutOrNull(100) {
            cache.recordProgress(sourceId = "live-trip") { written = true }
            written
        })
        assertNull(withTimeoutOrNull(1_500) { cache.refreshIfNeeded(badges) })
        assertTrue(awards.isEmpty())

        // A passive sync can land between the live write and its successful read.
        cache.recordProgress { synced = true }
        timeOut = false
        cache.refreshIfNeeded(badges)
        assertEquals(listOf(setOf("live-trip")), submittedSources)
        assertEquals(listOf(setOf(night.badge)), awards)
        assertTrue(cache.rows?.get(first.badge)?.earned == true)
        assertTrue(cache.rows?.get(group.badge)?.earned == true)

        cache.recordProgress(sourceId = "live-trip") {}
        cache.refreshIfNeeded(badges)
        assertEquals(listOf(setOf(night.badge)), awards)
    }

    @Test
    fun realGuestCompletionPlaysAboveTheRootAndSurvivesNavigation() = runBlocking<Unit>(Dispatchers.Main) {
        val host = TestLifecycle()
        lateinit var navigator: Navigator
        lateinit var store: TripsStore
        Scene(412, 900) {
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides rememberNavigationEventDispatcherOwner(parent = null),
                LocalLifecycleOwner provides host,
                LocalViewModelStoreOwner provides host,
                LocalSharedTransitMapHost provides { modifier, _ ->
                    val activeNavigator = LocalNavigator.current
                    val activeStore = LocalTripsStore.current
                    SideEffect {
                        navigator = activeNavigator
                        store = activeStore
                    }
                    Box(modifier.background(Color.Magenta))
                },
            ) {
                App(authRepository = GuestAuthRepository())
            }
        }.use { scene ->
            try {
                scene.render(20)
                scene.tap(scene.label("Continue as guest").boundsInRoot.center)
                scene.render(35)
                assertEquals(MainScreenKey, navigator.current)
                val trip = unreviewedHistoryPreviewTrip.copy(
                    id = TripId("achievement-test-trip"), status = TripStatus.Generated, completedAt = null, review = null,
                )
                store.start(trip)
                store.updateElapsed(trip.id, 10_000L)
                scene.render(118)
                assertEquals(MainScreenKey, navigator.current)
                scene.label("ACHIEVEMENT UNLOCKED")
                scene.label("First trip")
                assertNull(scene.findLabel("0% of users earned this"))
                for (route in listOf(CompassScreenKey, ProfileScreenKey, SettingsScreenKey, CurrentTripScreenKey(trip))) {
                    navigator.open(route)
                    scene.render(35)
                    assertEquals(route, navigator.current)
                    scene.label("ACHIEVEMENT UNLOCKED")
                }
                host.lifecycle.currentState = Lifecycle.State.CREATED
                scene.render()
                assertNull(scene.findLabel("ACHIEVEMENT UNLOCKED"))
            } finally {
                host.viewModelStore.clear()
            }
        }
    }

    @Test
    fun centeredMaskedBadgeRevealsItsColorAndTheBannerDoesNotInterceptTaps() = runBlocking<Unit>(Dispatchers.Main) {
        var taps = 0
        val queue = AchievementUnlockQueue()
        val stats = Badge.FirstTrip.let { mapOf(it.id to ProfileAchievement(it.id, true, 78, 100, 78.0)) }
        Scene(412, 450) {
            RNDTransitTheme {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().background(Color.Magenta).clickable { taps++ })
                    AchievementUnlockOverlay(queue, stats, foreground = true, reduceMotion = false)
                }
            }
        }.use { scene ->
            queue.preview(Badge.FirstTrip)
            scene.render(33)
            val gray = scene.image("achievement-unlock-grayscale.png")
            val grayDisc = (145..265).filter { x ->
                val pixel = gray.getRGB(x, 70)
                val red = pixel shr 16 and 255
                red == (pixel shr 8 and 255) && red == (pixel and 255)
            }
            assertTrue(grayDisc.size in 50..64)
            assertEquals(206f, (grayDisc.first() + grayDisc.last()) / 2f, 1f)

            scene.render(15)
            val fill = scene.image("achievement-unlock-color-fill.png")
            fun yellow(x: Int, y: Int): Boolean {
                val pixel = fill.getRGB(x, y)
                return (pixel shr 16 and 255) > 220 && (pixel shr 8 and 255) > 145 && (pixel and 255) < 50
            }
            assertTrue(yellow(215, 81))
            assertTrue(!yellow(222, 43))
            assertNull(scene.findLabel("ACHIEVEMENT UNLOCKED"))

            scene.render(80)
            val banner = scene.image("achievement-unlock-banner.png")
            assertEquals(0xFFFFFF, banner.getRGB(385, 58) and 0xFFFFFF)
            scene.label("78% of users earned this")
            scene.tap(Offset(210f, 59f))
            scene.render()
            assertEquals(1, taps)
            queue.preview(Badge.WildMode)
            delay(3100)
            scene.render(48)
            assertEquals(Badge.WildMode, queue.current?.badge)
            assertNull(scene.findLabel("ACHIEVEMENT UNLOCKED"))
        }
    }

    @Test
    fun debugDoubleTapReplaysEveryBadgeAndReleaseUsesOrdinarySingleTaps() = runBlocking<Unit>(Dispatchers.Main) {
        val properties = Properties()
        val settings = PropertiesSettings(properties)
        val queue = AchievementUnlockQueue()
        val stats = Badge.entries.mapIndexed { index, badge ->
            ProfileAchievement(badge.id, index == 0, 78, 100, 78.0)
        }
        val repository = object : AchievementRepository {
            override suspend fun list() = stats
            override suspend fun awardedBy(sourceIds: Set<String>): Set<String> = error("Unexpected award lookup")
            override suspend fun recordWildModeCompletion(owner: String, sourceId: String?) = error("Preview must not write")
        }
        val cache = ProfileAchievementCache("account:preview", repository, settings)
        val store = TripsStore()
        val before = store.snapshot()
        var debug by mutableStateOf(true)
        Scene(412, 650) {
            RNDTransitTheme {
                CompositionLocalProvider(
                    LocalTripsStore provides store,
                    LocalAccountSession provides AccountSession.SignedIn("preview", "preview@example.test"),
                    LocalProfileAchievementCache provides cache,
                    LocalAchievementPreviewQueue provides queue.takeIf { debug },
                ) {
                    Column { ProfileAchievements(web = false) }
                }
            }
        }.use { scene ->
            scene.render(20)
            val saved = properties.toMap()
            fun icon(badge: Badge): Offset {
                val tile = generateSequence(scene.label(badge.text)) { it.parent }.first { node ->
                    node.config.getOrNull(SemanticsProperties.StateDescription) != null
                }.boundsInRoot
                return Offset(tile.center.x, tile.top + 32f)
            }
            for (badge in Badge.entries + Badge.FirstTrip) {
                val point = icon(badge)
                scene.tap(point)
                scene.render(4)
                scene.tap(point)
                scene.render()
                val preview = assertNotNull(queue.current, badge.text)
                assertEquals(badge, preview.badge)
                assertNull(scene.findLabel("78% of RND Tranzit MTL users have earned this achievement"))
                queue.complete(preview)
            }
            scene.tap(icon(Badge.FirstTrip))
            delay(350)
            scene.render()
            scene.label("78% of RND Tranzit MTL users have earned this achievement")
            scene.tap(Offset(5f, 640f))
            debug = false
            scene.render()
            scene.tap(icon(Badge.WildMode))
            scene.render()
            scene.label("78% of RND Tranzit MTL users have earned this achievement")
            scene.tap(icon(Badge.WildMode))
            scene.render()
            assertNull(queue.current)
            assertEquals(before, store.snapshot())
            assertEquals(saved, properties.toMap())
        }
    }

    @Test
    fun reducedMotionShowsTheFullLongestNameOnANarrowScreen() = runBlocking<Unit>(Dispatchers.Main) {
        val queue = AchievementUnlockQueue()
        val stats = Badge.WildMode.let { mapOf(it.id to ProfileAchievement(it.id, false, 4, 100, 4.0)) }
        Scene(320, 220) {
            RNDTransitTheme {
                AchievementUnlockOverlay(queue, stats, foreground = true, reduceMotion = true)
            }
        }.use { scene ->
            queue.preview(Badge.WildMode)
            scene.render()
            val title = scene.label(Badge.WildMode.text).boundsInRoot
            assertTrue(title.right < 304f)
            val detail = scene.label("4% of users earned this").boundsInRoot
            val frame = scene.image("achievement-unlock-narrow.png")
            val bannerBottom = (14 until frame.height).last { frame.getRGB(160, it) == 0xFFFFFFFF.toInt() } + 1
            assertTrue(detail.bottom <= bannerBottom + 1, "Percentage extends past the card: $detail, bottom $bannerBottom")
            assertEquals(0, frame.getRGB(2, 190) ushr 24)
        }
    }

    private class TestLifecycle : LifecycleOwner, ViewModelStoreOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        override val viewModelStore = ViewModelStore()
    }

    private class Scene(width: Int, height: Int, content: @Composable () -> Unit) : AutoCloseable {
        private val scene = ImageComposeScene(width, height, content = content)
        private var time = 0L

        suspend fun render(frames: Int = 8) {
            repeat(frames) { yield(); time += 16_000_000L; scene.render(time).close() }
        }

        fun tap(point: Offset) {
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000L)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000L + 1)
        }

        private fun nodes(node: SemanticsNode): Sequence<SemanticsNode> =
            sequenceOf(node) + node.children.asSequence().flatMap(::nodes)

        fun findLabel(label: String) = scene.semanticsOwners.asSequence().flatMap { nodes(it.rootSemanticsNode) }.firstOrNull {
            it.config.getOrNull(SemanticsProperties.Text)?.any { text -> text.text == label } == true
        }

        fun label(label: String) = assertNotNull(findLabel(label), label)

        fun image(name: String) = scene.render(time + 1).use { frame ->
            frame.encodeToData()!!.use { png ->
                val output = File("build/planner-previews").apply { mkdirs() }
                File(output, name).writeBytes(png.bytes)
                ImageIO.read(png.bytes.inputStream())
            }
        }

        override fun close() = scene.close()
    }
}
