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

/** #127 review: speeds live on the device, survive a failed account save, and reach guests and the web. */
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
    fun speedsAreStoredOnTheDeviceAndUsedForWalkAndDash() {
        val stored = Properties()
        val speeds = PaceSpeedPreference(PropertiesSettings(stored))
        assertEquals(4.8, speeds.speedFor("Walk"))
        assertEquals(6.8, speeds.speedFor("Dash"))
        assertNull(speeds.speedFor("Amble"))

        speeds.update(5.5, 0.2)
        assertEquals(5.5, speeds.walkSpeedKmh)
        assertEquals(6.8, speeds.dashSpeedKmh, "An out-of-range speed is ignored")

        val reopened = PaceSpeedPreference(PropertiesSettings(stored))
        assertEquals(5.5, reopened.speedFor("Walk"))
        assertEquals(6.8, reopened.speedFor("Dash"))
    }

    @Test
    fun aFailedAccountSaveKeepsTheSpeedsOnTheDeviceUntilASaveWorks() = runBlocking(Dispatchers.Main) {
        val stored = Properties()
        val accounts = Accounts(UserPreferences(walkSpeedKmh = 4.0, dashSpeedKmh = 6.0), accept = false)
        val first = SettingsViewModel(accounts, NoAuth, PaceSpeedPreference(PropertiesSettings(stored)))
        first.awaitUsername()
        assertEquals(4.0, first.state.value.walkSpeedKmh)
        first.onWalkSpeedChange(5.5)
        first.onDashSpeedChange(9.0)
        first.save("", DistanceUnit.Kilometres, AppLanguage.English)
        assertEquals(SaveStatus.Failed, first.awaitSave())

        // "Restart": a new device preference and view model, with the account still holding 4/6.
        val device = PaceSpeedPreference(PropertiesSettings(stored))
        assertTrue(device.pendingSync)
        device.applyAccount(4.0, 6.0)
        assertEquals(5.5, device.speedFor("Walk"), "The account's older speed must not replace the unsaved one")
        assertEquals(9.0, device.speedFor("Dash"))
        val second = SettingsViewModel(accounts, NoAuth, device)
        second.awaitUsername()
        assertEquals(5.5, second.state.value.walkSpeedKmh)
        assertEquals(9.0, second.state.value.dashSpeedKmh)

        accounts.accept = true
        second.save("", DistanceUnit.Kilometres, AppLanguage.English)
        assertEquals(SaveStatus.Saved, second.awaitSave())
        assertFalse(device.pendingSync)
        assertEquals(5.5, accounts.updates.last().preferences?.walkSpeedKmh)
        assertEquals(9.0, accounts.updates.last().preferences?.dashSpeedKmh)

        // Once synced, a later sign-in takes the account's speeds again.
        device.applyAccount(7.0, 8.0)
        assertEquals(7.0, device.speedFor("Walk"))
    }

    @Test
    fun theTripRequestCarriesTheSpeedOfTheChosenPace() = runBlocking {
        val speeds = PaceSpeedPreference(PropertiesSettings(Properties())).apply { update(5.5, 9.0) }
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
        val speeds = PaceSpeedPreference(PropertiesSettings(Properties()))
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
            assertFalse(speeds.pendingSync)
        } finally {
            scene.close()
        }
    }

    @Test
    fun webSettingsShowTheSpeedFields() = runBlocking(Dispatchers.Main) {
        val edits = mutableListOf<Double?>()
        val scene = ImageComposeScene(1200, 1200) {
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
                            onSave = {},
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
        } finally {
            scene.close()
        }
    }
}
