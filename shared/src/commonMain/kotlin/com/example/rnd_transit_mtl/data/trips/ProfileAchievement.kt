package com.example.rnd_transit_mtl.data.trips

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
internal data class ProfileAchievement(
    val badge: String,
    val earned: Boolean,
    @SerialName("earned_users") val earnedUsers: Long,
    @SerialName("total_users") val totalUsers: Long,
    val percentage: Double?,
) {
    fun earnedPercentage(): String? = percentage
        ?.takeIf { totalUsers > 0 && it in 0.0..100.0 }
        ?.toString()?.removeSuffix(".0")

    fun detail(): String {
        val number = earnedPercentage() ?: return Unavailable
        return "$number% of RND Transit users have earned this achievement"
    }

    companion object {
        const val Unavailable = "Achievement stats are currently unavailable"
    }
}

internal interface AchievementRepository {
    suspend fun list(): List<ProfileAchievement>
    suspend fun recordWildModeCompletion(owner: String)
}

internal class SupabaseAchievementRepository(private val client: SupabaseClient) : AchievementRepository {
    override suspend fun list(): List<ProfileAchievement> =
        client.postgrest.rpc("profile_achievements").decodeList<ProfileAchievement>()

    override suspend fun recordWildModeCompletion(owner: String) {
        client.postgrest.rpc("record_wild_mode_completion", buildJsonObject { put("p_owner", owner) })
    }
}
