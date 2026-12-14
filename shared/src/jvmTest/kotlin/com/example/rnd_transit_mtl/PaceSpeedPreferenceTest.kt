/*
 * Main author(s): Caio (85%)
 * AI-generated: 100% (source: exempt category)
 * Not counted as human-written code: test code, whole file
 */

package com.example.rnd_transit_mtl

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import com.example.rnd_transit_mtl.View.settings.SettingsContent.GuestSettingsContent
import com.example.rnd_transit_mtl.View.settings.SettingsContent.SettingsContent
import com.example.rnd_transit_mtl.ViewModels.Settings.SaveStatus
import com.example.rnd_transit_mtl.ViewModels.Settings.SettingsUIState
import com.example.rnd_transit_mtl.ViewModels.Settings.SettingsViewModel
import com.example.rnd_transit_mtl.data.accounts.IAccountRepository
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.authentication.AuthRepository
import com.example.rnd_transit_mtl.data.preferences.LocalPaceSpeeds
import com.example.rnd_transit_mtl.data.preferences.PaceSpeedPreference
import com.example.rnd_transit_mtl.data.preferences.PendingPreferences
import com.example.rnd_transit_mtl.data.preferences.SPEED_RANGE_KMH
import com.example.rnd_transit_mtl.data.preferences.applyAccountPreferences
import com.example.rnd_transit_mtl.View.settings.SettingsContent.isSpeedInput
import com.example.rnd_transit_mtl.View.settings.SettingsContent.parseSpeedKmh
import com.example.rnd_transit_mtl.View.settings.SettingsContent.speedBoundText
import com.example.rnd_transit_mtl.ui.language.LanguagePreference
import com.example.rnd_transit_mtl.ui.units.DistanceUnitPreference
import com.example.rnd_transit_mtl.data.remote.dto.AccountDto
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.View.main.PreparedTripGeneration
import com.example.rnd_transit_mtl.View.main.Trip33Sample
import com.example.rnd_transit_mtl.View.main.prepareTripGenerationInput
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerState
import com.example.rnd_transit_mtl.data.generation.TripGenerationBounds
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.Navigator
import com.example.rnd_transit_mtl.navigation.SettingsScreenKey
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.example.rnd_transit_mtl.model.Accounts.UserPreferences
import com.example.rnd_transit_mtl.ui.language.AppLanguage
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.example.rnd_transit_mtl.ui.units.DistanceUnit
import com.russhwolf.settings.PropertiesSettings
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield

/** #127 reviews: speeds and unsynced preferences are kept per account, survive a failed save, and reach guests and the web. */
@OptIn(ExperimentalComposeUiApi::class)
class PaceSpeedPreferenceTest {
    private class Accounts(saved: UserPreferences?, var accept: Boolean) : IAccountRepository {
        override val loadedAccount = MutableStateFlow<AccountDto?>(AccountDto("Caio", saved))
        val updates = mutableListOf<AccountDto>()
        override suspend fun getAccount() = loadedAccount.value
        override suspend fun updateAccount(account: AccountDto): Boolean {
            updates += account
            if (!accept) error("offline")
            loadedAccount.value = account
            return true
        }
        override suspend fun deleteAccount() = Unit
    }

    private object NoAuth : AuthRepository {
        override val session = emptyFlow<AccountSession>()
        override suspend fun signIn(email: String, password: String) = Unit
        override suspend fun signUp(email: String, password: String) = false
        override suspend fun signOut() = Unit
        override suspend fun changePassword(password: String) = Unit
    }

    private suspend fun SettingsViewModel.awaitSave() = withTimeout(5_000) {
        while (state.value.saveStatus == SaveStatus.Saving) yield()
        state.value.saveStatus
    }

    private suspend fun SettingsViewModel.awaitUsername() = withTimeout(5_000) {
        while (state.value.username.isEmpty()) yield()
    }

    @Test
    fun speedsAreStoredPerOwnerAndUsedForWalkAndDash() {
        val stored = Properties()
        val speeds = PaceSpeedPreference("account:a", PropertiesSettings(stored))
        assertEquals(4.8, speeds.speedFor("Walk"))
        assertEquals(6.8, speeds.speedFor("Dash"))
        assertNull(speeds.speedFor("Amble"))

        speeds.update(5.5, 0.2)
        assertEquals(5.5, speeds.walkSpeedKmh)
        assertEquals(6.8, speeds.dashSpeedKmh, "An out-of-range speed is ignored")

        assertEquals(5.5, PaceSpeedPreference("account:a", PropertiesSettings(stored)).speedFor("Walk"))
        assertEquals(4.8, PaceSpeedPreference("account:b", PropertiesSettings(stored)).speedFor("Walk"))
        assertEquals(4.8, PaceSpeedPreference("guest", PropertiesSettings(stored)).speedFor("Walk"))
    }

    @Test
    fun aFailedAccountSaveKeepsThePreferencesOnTheDeviceUntilASaveWorks() = runBlocking(Dispatchers.Main) {
        val stored = Properties()
        val settings = PropertiesSettings(stored)
        val accounts = Accounts(UserPreferences(walkSpeedKmh = 4.0, dashSpeedKmh = 6.0), accept = false)
        val first = SettingsViewModel(accounts, NoAuth, PaceSpeedPreference("account:a", settings), PendingPreferences("account:a", settings))
        first.awaitUsername()
        assertEquals(4.0, first.state.value.walkSpeedKmh)
        first.onWalkSpeedChange(5.5)
        first.onDashSpeedChange(9.0)
        first.save("", DistanceUnit.Miles, AppLanguage.French)
        assertEquals(SaveStatus.Failed, first.awaitSave())

        // "Restart": the account still holds 4/6, km and English.
        val speeds = PaceSpeedPreference("account:a", settings)
        val pending = PendingPreferences("account:a", settings)
        val unit = DistanceUnitPreference(settings)
        val language = LanguagePreference(settings)
        applyAccountPreferences(accounts.loadedAccount.value?.preferences, pending, unit, language, speeds)
        assertEquals(5.5, speeds.speedFor("Walk"), "The account's older speed must not replace the unsaved one")
        assertEquals(9.0, speeds.speedFor("Dash"))
        assertEquals(DistanceUnit.Miles, unit.unit)
        assertEquals(AppLanguage.French, language.language)
        val second = SettingsViewModel(accounts, NoAuth, speeds, pending)
        second.awaitUsername()
        assertEquals(5.5, second.state.value.walkSpeedKmh)
        assertEquals(9.0, second.state.value.dashSpeedKmh)

        accounts.accept = true
        second.save("", DistanceUnit.Miles, AppLanguage.French)
        assertEquals(SaveStatus.Saved, second.awaitSave())
        assertNull(pending.value)
        assertEquals(5.5, accounts.updates.last().preferences?.walkSpeedKmh)
        assertEquals(DistanceUnit.Miles, accounts.updates.last().preferences?.distanceUnit)

        // Once synced, a later sign-in takes the account's preferences again.
        applyAccountPreferences(UserPreferences(DistanceUnit.Kilometres, AppLanguage.English, 7.0, 8.0), pending, unit, language, speeds)
        assertEquals(7.0, speeds.speedFor("Walk"))
        assertEquals(DistanceUnit.Kilometres, unit.unit)
        language.update(AppLanguage.System)
    }

    @Test
    fun anotherAccountKeepsItsOwnSpeedsAfterAFailedSave() = runBlocking(Dispatchers.Main) {
        val settings = PropertiesSettings(Properties())
        val unit = DistanceUnitPreference(settings)
        val language = LanguagePreference(settings)
        val accountA = Accounts(UserPreferences(walkSpeedKmh = 4.0), accept = false)
        val a = SettingsViewModel(accountA, NoAuth, PaceSpeedPreference("account:a", settings), PendingPreferences("account:a", settings))
        a.awaitUsername()
        a.onWalkSpeedChange(5.5)
        a.save("", DistanceUnit.Kilometres, AppLanguage.System)
        assertEquals(SaveStatus.Failed, a.awaitSave())

        // Account B signs in on the same device with 7 km/h saved.
        val accountB = Accounts(UserPreferences(walkSpeedKmh = 7.0), accept = true)
        val speedsB = PaceSpeedPreference("account:b", settings)
        val pendingB = PendingPreferences("account:b", settings)
        applyAccountPreferences(accountB.loadedAccount.value?.preferences, pendingB, unit, language, speedsB)
        assertEquals(7.0, speedsB.speedFor("Walk"), "Routing for B must use B's speed, not A's unsaved one")
        val b = SettingsViewModel(accountB, NoAuth, speedsB, pendingB)
        b.awaitUsername()
        assertEquals(7.0, b.state.value.walkSpeedKmh)
        b.save("", DistanceUnit.Kilometres, AppLanguage.System)
        assertEquals(SaveStatus.Saved, b.awaitSave())
        assertEquals(7.0, accountB.updates.single().preferences?.walkSpeedKmh)

        // A's unsaved speed is still waiting for A.
        assertEquals(5.5, PendingPreferences("account:a", settings).value?.walkSpeedKmh)
        assertEquals(5.5, PaceSpeedPreference("account:a", settings).speedFor("Walk"))
    }

    @Test
    fun unitAndLanguageBelongToEachAccountAndTheGuest() = runBlocking(Dispatchers.Main) {
        val settings = PropertiesSettings(Properties())
        val unit = DistanceUnitPreference(settings)
        val language = LanguagePreference(settings)
        try {
            unit.useOwner("account:a"); language.useOwner("account:a")
            unit.update(DistanceUnit.Miles); language.update(AppLanguage.French)
            val accountA = Accounts(UserPreferences(DistanceUnit.Kilometres, AppLanguage.English), accept = false)
            val a = SettingsViewModel(accountA, NoAuth, PaceSpeedPreference("account:a", settings), PendingPreferences("account:a", settings))
            a.awaitUsername()
            a.save("", unit.unit, language.language)
            assertEquals(SaveStatus.Failed, a.awaitSave())

            // B signs in with no display preferences saved: B gets the defaults, not A's choices.
            unit.useOwner("account:b"); language.useOwner("account:b")
            val accountB = Accounts(UserPreferences(walkSpeedKmh = 7.0), accept = true)
            val speedsB = PaceSpeedPreference("account:b", settings)
            val pendingB = PendingPreferences("account:b", settings)
            applyAccountPreferences(accountB.loadedAccount.value?.preferences, pendingB, unit, language, speedsB)
            assertEquals(DistanceUnit.Kilometres, unit.unit)
            assertEquals(AppLanguage.System, language.language)
            val b = SettingsViewModel(accountB, NoAuth, speedsB, pendingB)
            b.awaitUsername()
            b.onWalkSpeedChange(7.5)
            b.save("", unit.unit, language.language)
            assertEquals(SaveStatus.Saved, b.awaitSave())
            assertEquals(DistanceUnit.Kilometres, accountB.updates.single().preferences?.distanceUnit)
            assertEquals(AppLanguage.System, accountB.updates.single().preferences?.language)

            // The guest has its own choices too.
            unit.useOwner("guest"); language.useOwner("guest")
            assertEquals(DistanceUnit.Kilometres, unit.unit)
            assertEquals(AppLanguage.System, language.language)

            // Back on A: A's own choices, still waiting to be saved, come back.
            unit.useOwner("account:a"); language.useOwner("account:a")
            applyAccountPreferences(accountA.loadedAccount.value?.preferences, PendingPreferences("account:a", settings),
                unit, language, PaceSpeedPreference("account:a", settings))
            assertEquals(DistanceUnit.Miles, unit.unit)
            assertEquals(AppLanguage.French, language.language)
        } finally {
            language.update(AppLanguage.System)
        }
    }

    @Test
    fun theRangeHintShowsBoundsThatAreAcceptedWhenTyped() {
        for (unit in DistanceUnit.entries) {
            val lower = speedBoundText(SPEED_RANGE_KMH.start, unit, lower = true)
            val upper = speedBoundText(SPEED_RANGE_KMH.endInclusive, unit, lower = false)
            assertTrue(isSpeedInput(lower) && isSpeedInput(upper))
            assertTrue(parseSpeedKmh(lower, unit)!! in SPEED_RANGE_KMH, "$lower in $unit")
            assertTrue(parseSpeedKmh(upper, unit)!! in SPEED_RANGE_KMH, "$upper in $unit")
        }
        assertEquals("1", speedBoundText(1.0, DistanceUnit.Kilometres, lower = true))
        assertEquals("30", speedBoundText(30.0, DistanceUnit.Kilometres, lower = false))
        assertEquals("0.7", speedBoundText(1.0, DistanceUnit.Miles, lower = true))
        assertEquals("18.6", speedBoundText(30.0, DistanceUnit.Miles, lower = false))
    }

    @Test
    fun theTripRequestCarriesTheSpeedOfTheChosenPace() = runBlocking {
        val speeds = PaceSpeedPreference(settings = PropertiesSettings(Properties())).apply { update(5.5, 9.0) }
        val walk = listOf(TransportType(TransportId("walk"), "Walk", false))
        suspend fun sentSpeed(pace: String, paceSpeeds: PaceSpeedPreference?): Double? {
            val prepared = prepareTripGenerationInput(
                planner = MainPlannerState(walkingPreference = pace),
                boundedMinutes = 30,
                liveMap = false,
                generationBounds = TripGenerationBounds(),
                location = null,
                transportTypes = walk,
                suggestTitle = { "Trip" },
                sampleOutcome = Trip33Sample.Normal,
                onDefaultOriginResolved = {},
                paceSpeeds = paceSpeeds,
            )
            return assertIs<PreparedTripGeneration.Ready>(prepared).input.walkSpeedKmh
        }
        assertEquals(5.5, sentSpeed("Walk", speeds))
        assertEquals(9.0, sentSpeed("Dash", speeds))
        assertNull(sentSpeed("Amble", speeds), "Amble keeps the server's own speed")
        assertNull(sentSpeed("Dash", null), "Outside the app the server's speeds apply")
    }

    @Test
    fun guestsEditSpeedsThatAreKeptOnTheDevice() = runBlocking(Dispatchers.Main) {
        val speeds = PaceSpeedPreference("guest", PropertiesSettings(Properties()))
        val scene = ImageComposeScene(412, 900) {
            CompositionLocalProvider(LocalPaceSpeeds provides speeds) {
                RNDTransitTheme { GuestSettingsContent(onSignIn = {}, shakeToOpenCompass = false, onShakeToOpenCompassChange = {}) }
            }
        }
        var frame = 0L
        try {
            suspend fun render() = repeat(5) { yield(); frame += 16_000_000L; scene.render(frame).close() }
            fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
            fun fields() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
                .filter { it.config.getOrNull(SemanticsProperties.EditableText) != null }
            render()
            assertEquals(listOf("4.8", "6.8"), fields().map { it.config[SemanticsProperties.EditableText].text })

            fields()[0].config[SemanticsActions.SetText].action?.invoke(AnnotatedString("5.2"))
            render()
            fields()[1].config[SemanticsActions.SetText].action?.invoke(AnnotatedString("40"))
            render()
            assertEquals(5.2, speeds.walkSpeedKmh)
            assertEquals(6.8, speeds.dashSpeedKmh, "40 km/h is out of range and isn't kept")
        } finally {
            scene.close()
        }
    }

    @Test
    fun webSettingsShowTheSpeedFields() = runBlocking(Dispatchers.Main) {
        val edits = mutableListOf<Double?>()
        var saves = 0
        val scene = ImageComposeScene(1200, 640) {
            CompositionLocalProvider(LocalBrowserLayout provides true,
                LocalNavigator provides Navigator(NavBackStack<NavKey>(SettingsScreenKey))) {
                RNDTransitTheme {
                    Column {
                        SettingsContent(
                            state = SettingsUIState(username = "Caio", walkSpeedKmh = 5.0, dashSpeedKmh = 8.0),
                            newPassword = "",
                            onUsernameChange = {},
                            onNewPasswordChange = {},
                            onWalkSpeedChange = { edits += it },
                            onDashSpeedChange = {},
                            onOpenTripPreferences = {},
                            onSave = { saves++ },
                            shakeToOpenCompass = false,
                            onShakeToOpenCompassChange = {},
                        )
                    }
                }
            }
        }
        var frame = 0L
        try {
            suspend fun render() = repeat(5) { yield(); frame += 16_000_000L; scene.render(frame).close() }
            fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
            fun texts() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
                .flatMap { node -> node.config.getOrNull(SemanticsProperties.EditableText)?.let { listOf(it.text) }.orEmpty() }
            render()
            assertTrue(texts().containsAll(listOf("5", "8")), "Web Settings should show both speeds: ${texts()}")
            val walkField = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
                .first { it.config.getOrNull(SemanticsProperties.EditableText)?.text == "5" }
            walkField.config[SemanticsActions.SetText].action?.invoke(AnnotatedString("6"))
            render()
            assertEquals(listOf<Double?>(6.0), edits)
            fun nodes() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
            fun saveLabel() = nodes().first { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Save changes" } == true
            }
            val before = saveLabel().boundsInRoot
            assertTrue(before.height > 0f && before.bottom <= 640f)
            val scroll = nodes().firstNotNullOf { it.config.getOrNull(SemanticsActions.ScrollBy)?.action }
            assertTrue(scroll(0f, 1000f))
            repeat(12) { render() }
            assertEquals(before, saveLabel().boundsInRoot)
            val save = generateSequence(saveLabel()) { it.parent }
                .firstNotNullOf { it.config.getOrNull(SemanticsActions.OnClick)?.action }
            assertTrue(save())
            assertEquals(1, saves)
        } finally {
            scene.close()
        }
    }
}
