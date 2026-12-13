package com.example.rnd_transit_mtl.data.remote.dto

import com.example.rnd_transit_mtl.model.Accounts.UserPreferences
import kotlinx.serialization.Serializable

/** Backend form of an Account's editable fields. */
@Serializable
data class AccountDto(
    val username: String,
    val preferences: UserPreferences? = null,
)
