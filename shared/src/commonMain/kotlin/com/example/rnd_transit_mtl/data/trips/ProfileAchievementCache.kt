package com.example.rnd_transit_mtl.data.trips

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.russhwolf.settings.Settings
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Stores the last successful profile response and keeps pending refreshes across restarts. */
internal class ProfileAchievementCache(
    identity: String,
    private val repository: AchievementRepository,
    private val settings: Settings = Settings(),
) {
    @Serializable
    private data class Snapshot(val rows: Map<String, ProfileAchievement>, val needsRefresh: Boolean = false)

    private val key = "transit_achievement_cache_$identity"
    private val mutex = Mutex()
    private var snapshot by mutableStateOf(runCatching {
        settings.getStringOrNull(key)?.let { Json.decodeFromString<Snapshot>(it) }
    }.getOrNull())

    val rows: Map<String, ProfileAchievement>? get() = snapshot?.rows

    var revision by mutableIntStateOf(0)
        private set

    fun invalidate() {
        revision++
        snapshot?.takeUnless { it.needsRefresh }?.let { save(it.copy(needsRefresh = true)) }
    }

    suspend fun refreshIfNeeded(requiredBadges: Collection<String>): Unit = mutex.withLock {
        if (snapshot?.let { !it.needsRefresh && it.rows.keys.containsAll(requiredBadges) } == true) return@withLock

        val requestedRevision = revision
        val fetched = repository.list().associateBy { it.badge }
        currentCoroutineContext().ensureActive()
        // A read started before a trip synced may still contain the old awards.
        if (requestedRevision == revision) {
            check(fetched.keys.containsAll(requiredBadges))
            save(Snapshot(fetched))
        }
    }

    private fun save(next: Snapshot) {
        snapshot = next
        if (runCatching { settings.putString(key, Json.encodeToString(next)) }.isFailure) {
            runCatching { settings.remove(key) }
        }
    }
}

internal val LocalProfileAchievementCache = staticCompositionLocalOf<ProfileAchievementCache?> { null }
