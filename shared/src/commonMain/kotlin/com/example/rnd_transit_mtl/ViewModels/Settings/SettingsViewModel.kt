/*
 * Main author(s): Caio (81%)
 * AI-generated: ~60% (source: README ML3 contribution table; ML4B decision log M4B-A3)
 */

package com.example.rnd_transit_mtl.ViewModels.Settings

import com.example.rnd_transit_mtl.data.supabase.SupabaseBackend
import com.example.rnd_transit_mtl.data.trips.tryCloudAction
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.example.rnd_transit_mtl.data.preferences.PendingPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rnd_transit_mtl.data.accounts.IAccountRepository
import com.example.rnd_transit_mtl.data.authentication.AuthRepository
import com.example.rnd_transit_mtl.data.preferences.DEFAULT_DASH_SPEED_KMH
import com.example.rnd_transit_mtl.data.preferences.DEFAULT_WALK_SPEED_KMH
import com.example.rnd_transit_mtl.data.preferences.PaceSpeedPreference
import com.example.rnd_transit_mtl.data.preferences.SPEED_RANGE_KMH
import com.example.rnd_transit_mtl.data.remote.dto.AccountDto
import com.example.rnd_transit_mtl.model.Accounts.UserPreferences
import com.example.rnd_transit_mtl.ui.language.AppLanguage
import com.example.rnd_transit_mtl.ui.units.DistanceUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


internal enum class SaveStatus { Idle, Saving, Saved, Failed }

internal data class SettingsUIState(
    val displayName: String = "",
    val username: String = "",
    val participates: Boolean? = null,
    val leaderboardStatus: SaveStatus = SaveStatus.Idle,
    /** Walking speed in km/h, or null while the field doesn't hold a number. */
    val walkSpeedKmh: Double? = DEFAULT_WALK_SPEED_KMH,
    /** Dash/running speed in km/h, or null while the field doesn't hold a number. */
    val dashSpeedKmh: Double? = DEFAULT_DASH_SPEED_KMH,
    val saveStatus: SaveStatus = SaveStatus.Idle,
) {
    /** Both speeds are numbers within [SPEED_RANGE_KMH], so the form can be saved. */
    val speedsValid: Boolean
        get() = walkSpeedKmh?.let { it in SPEED_RANGE_KMH } == true && dashSpeedKmh?.let { it in SPEED_RANGE_KMH } == true
}

/**
 * @param paceSpeeds This account's walk and dash speeds on this device: the form starts
 * from them, and Save writes them here so trips use them at once.
 * @param pending This account's preferences whose save failed; Save keeps the preferences
 * there until the account has them, so a failed save isn't lost at the next sign-in.
 */
internal class SettingsViewModel(
    private val accountRepository: IAccountRepository,
    private val authRepository: AuthRepository,
    private val paceSpeeds: PaceSpeedPreference? = null,
    private val pending: PendingPreferences? = null,
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        SettingsUIState(
            walkSpeedKmh = paceSpeeds?.walkSpeedKmh ?: DEFAULT_WALK_SPEED_KMH,
            dashSpeedKmh = paceSpeeds?.dashSpeedKmh ?: DEFAULT_DASH_SPEED_KMH,
        )
    )
    val state = mutableState.asStateFlow()

    val account = accountRepository.loadedAccount;

    /**
     * Fill the form once from the first loaded account, so later edits aren't overwritten.
     * Preferences this device couldn't save to the account last time win over the account's.
     */
    init {
        updateLeaderboard(null)
        viewModelScope.launch {
            val loaded = accountRepository.loadedAccount.filterNotNull().first()
            val preferences = pending?.value ?: loaded.preferences
            mutableState.update {
                it.copy(
                    username = loaded.username,
                    walkSpeedKmh = preferences?.walkSpeedKmh ?: it.walkSpeedKmh,
                    dashSpeedKmh = preferences?.dashSpeedKmh ?: it.dashSpeedKmh,
                )
            }
        }
    }

    // Privacy changes persist independently of the password and profile form.
    fun updateLeaderboard(enabled: Boolean?) {
        if (state.value.leaderboardStatus == SaveStatus.Saving) return
        mutableState.update { it.copy(leaderboardStatus = SaveStatus.Saving) }
        viewModelScope.launch {
            val success = tryCloudAction {
                val result = SupabaseBackend.client.postgrest.rpc(
                    "leaderboard_preference",
                    buildJsonObject { if (enabled != null) put("enabled", enabled) },
                ).decodeAs<Boolean>()
                mutableState.update { it.copy(participates = result, leaderboardStatus = SaveStatus.Saved) }
            }
            if (!success) {
                mutableState.update { it.copy(participates = null, leaderboardStatus = SaveStatus.Failed) }
            }
        }
    }

    // Editing after a save clears the old "Saved" / "Couldn't save" message.
    fun onUsernameChange(username: String) {
        mutableState.update { it.copy(username = username, saveStatus = it.saveStatus.afterEdit()) }
    }

    fun onWalkSpeedChange(walkSpeedKmh: Double?) {
        mutableState.update { it.copy(walkSpeedKmh = walkSpeedKmh, saveStatus = it.saveStatus.afterEdit()) }
    }

    fun onDashSpeedChange(dashSpeedKmh: Double?) {
        mutableState.update { it.copy(dashSpeedKmh = dashSpeedKmh, saveStatus = it.saveStatus.afterEdit()) }
    }

    private fun SaveStatus.afterEdit() = if (this == SaveStatus.Saving) this else SaveStatus.Idle


    /**
     * Saves the username and preferences, then the new password if one was typed.
     *
     * The speeds are saved on this device first, and all the preferences are kept as
     * pending until the account has them.
     *
     * The outcome is reported through [SettingsUIState.saveStatus]; a row that
     * wasn't updated (e.g. blocked by RLS) counts as a failure, not a success.
     *
     * @param newPassword Password typed, or empty to keep the current one.
     * @param distanceUnit Unit chosen on this device, saved to the account.
     * @param language Language chosen on this device, saved to the account.
     */
    fun save(newPassword: String, distanceUnit: DistanceUnit, language: AppLanguage) {
        if (mutableState.value.saveStatus == SaveStatus.Saving) return
        mutableState.update { it.copy(saveStatus = SaveStatus.Saving) }

        viewModelScope.launch {
            val form = state.value
            val preferences = (account.value?.preferences ?: UserPreferences()).copy(
                distanceUnit = distanceUnit,
                language = language,
                walkSpeedKmh = form.walkSpeedKmh,
                dashSpeedKmh = form.dashSpeedKmh,
            )
            paceSpeeds?.update(form.walkSpeedKmh, form.dashSpeedKmh)
            pending?.put(preferences)
            val status = try {
                val updated = accountRepository.updateAccount(AccountDto(form.username, preferences))
                if (updated) pending?.clear()
                if (updated && newPassword.isNotEmpty()) authRepository.changePassword(newPassword)
                if (updated) SaveStatus.Saved else SaveStatus.Failed
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                println("Settings save failed: $e")
                SaveStatus.Failed
            }
            mutableState.update { it.copy(saveStatus = status) }
        }
    }



}
