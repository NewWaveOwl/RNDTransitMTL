package com.example.rnd_transit_mtl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class ProfileAchievementsTest {
    @Test
    fun retryThenInspectSignedInAwardsOnBothLayouts() = runBlocking<Unit>(Dispatchers.Main) {
        val records = listOf("first_trip", "first_km", "hundred_km", "group", "ten_trips", "night")
            .mapIndexed { index, id -> ProfileAchievement(id, index < 2, 97, 100, 97.0) }
        var calls = 0
        val repository = object : AchievementRepository {
            override suspend fun list(): List<ProfileAchievement> {
                if (++calls == 1) error("Offline")
                return records
            }

            override suspend fun recordWildModeCompletion(owner: String) = error("Unexpected cloud write")
        }
        var web by mutableStateOf(false)
        var session by mutableStateOf<AccountSession>(AccountSession.SignedIn("test-owner", "test@example.test"))
        val store = TripsStore()
        val wildAchievement = WildModeAchievement("guest", PropertiesSettings(Properties()))
        val scene = ImageComposeScene(700, 650) {
            RNDTransitTheme {
                CompositionLocalProvider(LocalTripsStore provides store, LocalAccountSession provides session,
                    LocalAchievementRepository provides repository, LocalWildModeAchievement provides wildAchievement) {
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
        suspend fun tap(s: String) {
            val point = assertNotNull(label(s)).boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
            render()
        }
        val detail = "97% of RND Transit users have earned this achievement"
        try {
            render()
            assertNull(label("0 of 7 earned"))
            tap("Retry")
            assertNotNull(label("2 of 7 earned"))
            for (browser in listOf(false, true)) {
                web = browser
                render()
                val before = assertNotNull(label("10 trips")).boundsInRoot
                assertEquals(before.top, assertNotNull(label("Night trip")).boundsInRoot.top, 1f)
                val wild = assertNotNull(label("First Wild Mode trip"))
                assertTrue(wild.boundsInRoot.top > before.bottom)
                assertTrue(generateSequence(wild) { it.parent }.any {
                    it.config.getOrNull(SemanticsProperties.StateDescription) == "Locked"
                })
                assertEquals(assertNotNull(label("First trip")).boundsInRoot.top,
                    assertNotNull(label("100 kilometres")).boundsInRoot.top, 1f)
                tap("First trip")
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
            session = AccountSession.Guest
            render()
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
    fun zeroPopulationAndFractionalPercentagesKeepTheirMeaning() {
        val row = ProfileAchievement("night", false, 0, 0, null)
        assertEquals(ProfileAchievement.Unavailable, row.detail())
        assertEquals("0% of RND Transit users have earned this achievement",
            row.copy(totalUsers = 3, percentage = 0.0).detail())
        assertEquals("33.3% of RND Transit users have earned this achievement",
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
