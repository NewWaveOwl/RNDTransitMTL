/*
 * Main author(s): Caio (94%)
 * AI-generated: ~55% (source: README ML3 contribution table; ML4B decision log M4B-A3)
 */

package com.example.rnd_transit_mtl.model.Accounts

import com.example.rnd_transit_mtl.data.remote.dto.AccountDto
import com.example.rnd_transit_mtl.model.ids.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Account(
    @SerialName("user_id") val userId: UserId,
    val username: String,
    val preferences: UserPreferences? = null,
) {

    fun toDto(): AccountDto {
        return AccountDto(username, preferences)
    }
}
