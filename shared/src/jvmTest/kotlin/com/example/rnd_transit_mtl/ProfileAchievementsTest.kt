/*
 * Main author(s): Artiom (98%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.View.profile.WebAchievementOverlay
import com.example.rnd_transit_mtl.View.profile.ProfileAchievements
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.authentication.LocalAccountSession
import com.example.rnd_transit_mtl.data.trips.*
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.state.trip.TripsStore
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.russhwolf.settings.PropertiesSettings
import java.io.File
import java.util.Properties
import javax.imageio.ImageIO
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class ProfileAchievementsTest {
    @Test
    fun retryThenInspectSignedInAwardsOnBothLayouts() = runBlocking<Unit>(Dispatchers.Main) {
        val records = listOf("first_trip", "first_km", "hundred_km", "group", "ten_trips", "night")
            .mapIndexed { index, id -> ProfileAchievement(id, index < 2, 97, 100, 97.0) }
        var calls = 0
        var offline = true
        val repository = object : AchievementRepository {
            override suspend fun list(): List<ProfileAchievement> {
                calls++
                if (offline) error("Offline")
                return records
            }

            override suspend fun awardedBy(sourceIds: Set<String>): Set<String> = error("Unexpected award lookup")
            override suspend fun recordWildModeCompletion(owner: String, sourceId: String?) = error("Unexpected cloud write")
        }
        var web by mutableStateOf(false)
        var session by mutableStateOf<AccountSession>(AccountSession.SignedIn("test-owner", "test@example.test"))
        val store = TripsStore()
        val settings = PropertiesSettings(Properties())
        val cache = ProfileAchievementCache("account:test-owner", repository, settings)
        val guestCache = ProfileAchievementCache("guest", repository, settings)
        val wildAchievement = WildModeAchievement("guest", PropertiesSettings(Properties()))
        val scene = ImageComposeScene(700, 650) {
            RNDTransitTheme {
                CompositionLocalProvider(LocalTripsStore provides store, LocalAccountSession provides session,
                    LocalProfileAchievementCache provides if (session == AccountSession.Guest) guestCache else cache,
                    LocalWildModeAchievement provides wildAchievement) {
                    Column(Modifier.width(if (web) 690.dp else 390.dp).background(TransitWhite).padding(12.dp)) {
                        if (web) WebAchievementOverlay { ProfileAchievements(true) } else ProfileAchievements(false)
                    }
                }
            }
        }
        var time = 0L
        suspend fun render() { repeat(24) { yield(); time += 16_000_000; scene.render(time).close() } }
        fun flatten(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::flatten)
        fun label(s: String) = scene.semanticsOwners.flatMap { flatten(it.rootSemanticsNode) }.firstOrNull {
            it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == s } == true
        }
        suspend fun tapAt(point: Offset) {
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
            render()
        }
        suspend fun tap(s: String) = tapAt(assertNotNull(label(s)).boundsInRoot.center)
        val detail = "97% of RND Tranzit MTL users have earned this achievement"
        try {
            render()
            assertNull(label("0 of 7 earned"))
            offline = false
            tap("Retry")
            assertNotNull(label("2 of 7 earned"))
            for (browser in listOf(false, true)) {
                web = browser
                render()
                assertNotNull(label("achievements"))
                val before = assertNotNull(label("10 trips")).boundsInRoot
                assertEquals(before.top, assertNotNull(label("Night trip")).boundsInRoot.top, 1f)
                val wild = assertNotNull(label("First Wild Mode trip"))
                assertTrue(wild.boundsInRoot.top > before.bottom)
                assertTrue(generateSequence(wild) { it.parent }.any {
                    it.config.getOrNull(SemanticsProperties.StateDescription) == "Locked"
                })
                assertEquals(assertNotNull(label("First trip")).boundsInRoot.top,
                    assertNotNull(label("100 kilometres")).boundsInRoot.top, 1f)
                val badge = generateSequence(assertNotNull(label("First trip"))) { it.parent }.first {
                    it.config.getOrNull(SemanticsProperties.StateDescription) == "Earned"
                }.boundsInRoot
                tapAt(Offset(badge.center.x, badge.top + if (browser) 50f else 32f))
                assertNotNull(label(detail))
                assertEquals(before, assertNotNull(label("10 trips")).boundsInRoot)
                val name = if (browser) "web" else "android"
                val folder = File("build/planner-previews").apply { mkdirs() }
                scene.render(++time).use { image ->
                    image.encodeToData()!!.use { data ->
                        val png = ImageIO.read(data.bytes.inputStream())
                        val crop = png.getSubimage(0, 0, if (browser) 690 else 390, wild.boundsInRoot.bottom.toInt() + 12)
                        ImageIO.write(crop, "png", File(folder, "achievement-$name.png"))
                    }
                }
                tap("First trip")
                assertNull(label(detail))
            }
            assertEquals(2, calls)
            offline = true
            cache.invalidate()
            render()
            assertNotNull(label("Couldn’t refresh achievements"))
            assertNotNull(label("2 of 7 earned"))
            tap("First trip")
            assertNotNull(label(detail))
            tap("First trip")
            offline = false
            tap("Retry")
            assertEquals(4, calls)

            session = AccountSession.Guest
            render()
            assertEquals(5, calls)
            assertNotNull(label("0 of 7 earned"))
            tap("Night trip")
            assertNotNull(label(detail))
            wildAchievement.unlock()
            render()
            assertNotNull(label("1 of 7 earned"))
            assertTrue(generateSequence(assertNotNull(label("First Wild Mode trip"))) { it.parent }.any {
                it.config.getOrNull(SemanticsProperties.StateDescription) == "Earned"
            })
        } finally { scene.close() }
    }

    @Test
    fun cachePersistsPerAccountAndACachedRefreshSurvivesRestart() = runBlocking<Unit> {
        val settings = PropertiesSettings(Properties())
        var calls = 0
        val initial = ProfileAchievement("first_trip", false, 0, 10, 0.0)
        val earned = initial.copy(earned = true, earnedUsers = 1, percentage = 10.0)
        val repository = object : AchievementRepository {
            override suspend fun list() = listOf(if (++calls == 1) initial else earned)
            override suspend fun awardedBy(sourceIds: Set<String>): Set<String> = error("Unexpected award lookup")
            override suspend fun recordWildModeCompletion(owner: String, sourceId: String?) = error("Unexpected cloud write")
        }
        val badgeIds = setOf(initial.badge)
        val cache = ProfileAchievementCache("account:first", repository, settings)
        cache.refreshIfNeeded(badgeIds)
        assertNull(ProfileAchievementCache("account:second", repository, settings).rows)
        val reopened = ProfileAchievementCache("account:first", repository, settings)
        reopened.refreshIfNeeded(badgeIds)
        assertEquals(1, calls)
        assertEquals(initial, reopened.rows?.get(initial.badge))

        reopened.invalidate()
        val restarted = ProfileAchievementCache("account:first", repository, settings)
        assertEquals(initial, restarted.rows?.get(initial.badge))
        restarted.refreshIfNeeded(badgeIds)
        restarted.refreshIfNeeded(badgeIds)
        assertEquals(2, calls)
        assertEquals(earned, restarted.rows?.get(initial.badge))
    }

    @Test
    fun cacheRefreshesLegacyRowsAndThenPicksUpAwardsFromAnotherDevice() = runBlocking<Unit> {
        val settings = PropertiesSettings(Properties())
        val identity = "account:first"
        val legacy = listOf("first_trip", "first_km", "hundred_km", "group", "ten_trips", "night")
            .associateWith { ProfileAchievement(it, false, 0, 10, 0.0) }
        settings.putString("transit_achievement_cache_$identity", JsonObject(mapOf(
            "rows" to Json.encodeToJsonElement(legacy),
        )).toString())
        var now = 1_000L
        var calls = 0
        var serverRows = legacy.values.toList()
        val repository = object : AchievementRepository {
            override suspend fun list() = serverRows.also { calls++ }
            override suspend fun awardedBy(sourceIds: Set<String>): Set<String> = error("Unexpected award lookup")
            override suspend fun recordWildModeCompletion(owner: String, sourceId: String?) = error("Unexpected cloud write")
        }
        val cache = ProfileAchievementCache(identity, repository, settings) { now }
        assertEquals(legacy, cache.rows)
        cache.refreshIfNeeded(legacy.keys)
        assertEquals(1, calls)

        val wild = ProfileAchievement(FIRST_WILD_MODE_BADGE, false, 0, 10, 0.0)
        serverRows = serverRows + wild
        now += PROFILE_ACHIEVEMENT_REFRESH_MILLIS - 1
        val reopened = ProfileAchievementCache(identity, repository, settings) { now }
        reopened.refreshIfNeeded(legacy.keys)
        assertEquals(1, calls)
        assertEquals(legacy, reopened.rows)
        assertEquals(1L, reopened.millisUntilRefresh(legacy.keys))
        now++
        reopened.refreshIfNeeded(legacy.keys)
        assertEquals(wild, reopened.rows?.get(wild.badge))

        val earnedElsewhere = wild.copy(earned = true, earnedUsers = 1, percentage = 10.0)
        serverRows = legacy.values.toList() + earnedElsewhere
        now += PROFILE_ACHIEVEMENT_REFRESH_MILLIS
        reopened.refreshIfNeeded(legacy.keys)
        assertEquals(3, calls)
        assertEquals(earnedElsewhere, reopened.rows?.get(wild.badge))
    }

    @Test
    fun aReadFromBeforeTripSyncCannotReplaceTheFreshAchievements() = runBlocking<Unit> {
        val started = CompletableDeferred<Unit>()
        val reply = CompletableDeferred<Unit>()
        val locked = ProfileAchievement("first_trip", false, 0, 10, 0.0)
        val earned = locked.copy(earned = true, earnedUsers = 1, percentage = 10.0)
        var calls = 0
        val repository = object : AchievementRepository {
            override suspend fun list(): List<ProfileAchievement> {
                if (++calls != 1) return listOf(earned)
                started.complete(Unit)
                reply.await()
                return listOf(locked)
            }

            override suspend fun awardedBy(sourceIds: Set<String>): Set<String> = error("Unexpected award lookup")
            override suspend fun recordWildModeCompletion(owner: String, sourceId: String?) = error("Unexpected cloud write")
        }
        val cache = ProfileAchievementCache("account:first", repository, PropertiesSettings(Properties()))
        val beforeSync = async { cache.refreshIfNeeded(setOf(locked.badge)) }
        started.await()
        cache.invalidate()
        val afterSync = async { cache.refreshIfNeeded(setOf(locked.badge)) }
        reply.complete(Unit)
        beforeSync.await()
        afterSync.await()
        assertEquals(earned, cache.rows?.get(earned.badge))
        assertEquals(2, calls)
    }

    @Test
    fun zeroPopulationAndFractionalPercentagesKeepTheirMeaning() {
        val row = ProfileAchievement("night", false, 0, 0, null)
        assertEquals(ProfileAchievement.Unavailable, row.detail())
        assertEquals("0% of RND Tranzit MTL users have earned this achievement",
            row.copy(totalUsers = 3, percentage = 0.0).detail())
        assertEquals("33.3% of RND Tranzit MTL users have earned this achievement",
            row.copy(totalUsers = 3, earnedUsers = 1, percentage = 33.3).detail())
    }

    @Test
    fun wildAwardSurvivesRestartsAndSyncIsScopedToTheAccount() {
        val settings = PropertiesSettings(Properties())
        WildModeAchievement("account:first", settings).unlock()
        val restored = WildModeAchievement("account:first", settings)
        assertTrue(restored.earned)
        assertTrue(restored.needsSync)
        assertFalse(WildModeAchievement("account:second", settings).earned)
        assertFalse(WildModeAchievement("guest", settings).earned)
        restored.acknowledgeSync()
        val synced = WildModeAchievement("account:first", settings)
        assertTrue(synced.earned)
        assertFalse(synced.needsSync)
    }
}
