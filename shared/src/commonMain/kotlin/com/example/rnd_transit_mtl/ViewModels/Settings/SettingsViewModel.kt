package com.example.rnd_transit_mtl.ViewModels.Settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rnd_transit_mtl.data.accounts.IAccountRepository
import com.example.rnd_transit_mtl.data.authentication.AuthRepository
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

internal const val DEFAULT_WALK_SPEED_KMH = 4.8
internal const val DEFAULT_DASH_SPEED_KMH = 6.8

/** Walk and dash speeds Settings accepts, in km/h. */
internal val SPEED_RANGE_KMH = 1.0..30.0

internal data class SettingsUIState(
    val displayName: String = "",
    val username: String = "",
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

internal class SettingsViewModel(
    private val accountRepository: IAccountRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val mutableState = MutableStateFlow(SettingsUIState())
    val state = mutableState.asStateFlow()

    val account = accountRepository.loadedAccount;

    /** Fill the form once from the first loaded account, so later edits aren't overwritten. */
    init {
        viewModelScope.launch {
            val loaded = accountRepository.loadedAccount.filterNotNull().first()
            val preferences = loaded.preferences
            mutableState.update {
                it.copy(
                    username = loaded.username,
                    walkSpeedKmh = preferences?.walkSpeedKmh ?: it.walkSpeedKmh,
                    dashSpeedKmh = preferences?.dashSpeedKmh ?: it.dashSpeedKmh,
                )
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
            val status = try {
                val form = state.value
                val preferences = (account.value?.preferences ?: UserPreferences()).copy(
                    distanceUnit = distanceUnit,
                    language = language,
                    walkSpeedKmh = form.walkSpeedKmh,
                    dashSpeedKmh = form.dashSpeedKmh,
                )
                val updated = accountRepository.updateAccount(AccountDto(form.username, preferences))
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
