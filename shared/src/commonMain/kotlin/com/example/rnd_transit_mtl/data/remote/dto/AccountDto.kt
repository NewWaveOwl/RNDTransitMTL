package com.example.rnd_transit_mtl.data.remote.dto

import kotlinx.serialization.Serializable

/** Backend form of an Account's editable fields. */
@Serializable
data class AccountDto(
    val username: String
)
