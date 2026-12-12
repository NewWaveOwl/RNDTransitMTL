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
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock

internal const val PROFILE_ACHIEVEMENT_REFRESH_MILLIS = 5 * 60_000L

/** Stores the last successful profile response and keeps pending refreshes across restarts. */
internal class ProfileAchievementCache(
    identity: String,
    private val repository: AchievementRepository,
    private val settings: Settings = Settings(),
    private val onUnlocked: (Set<String>) -> Unit = {},
    private val nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    @Serializable
    private data class Snapshot(
        val rows: Map<String, ProfileAchievement>,
        val needsRefresh: Boolean = false,
        val fetchedAtMillis: Long? = null,
    )

    private val key = "transit_achievement_cache_$identity"
    private val mutex = Mutex()
    private var pendingUnlocks = emptySet<String>()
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

    fun millisUntilRefresh(requiredBadges: Collection<String>): Long {
        val current = snapshot ?: return 0
        if (current.needsRefresh || !current.rows.keys.containsAll(requiredBadges)) return 0
        val fetchedAt = current.fetchedAtMillis ?: return 0
        val age = nowMillis() - fetchedAt
        return if (age in 0L until PROFILE_ACHIEVEMENT_REFRESH_MILLIS) {
            PROFILE_ACHIEVEMENT_REFRESH_MILLIS - age
        } else 0
    }

    suspend fun refreshIfNeeded(requiredBadges: Collection<String>): Unit = mutex.withLock {
        if (millisUntilRefresh(requiredBadges) > 0) return@withLock

        val requestedRevision = revision
        val fetched = fetch()
        // A read started before a trip synced may still contain the old awards.
        if (requestedRevision == revision) {
            check(fetched.keys.containsAll(requiredBadges))
            accept(fetched)
        }
    }

    /**
     * Bracket a write with an authoritative baseline. Restored writes and guest transfers pass
     * no filter, so their progress refreshes the profile without becoming a new unlock.
     */
    suspend fun <T> recordProgress(notify: ((String) -> Boolean)? = null, write: suspend () -> T): T = mutex.withLock {
        var baseline: Map<String, ProfileAchievement>? = null
        if (notify != null || pendingUnlocks.isNotEmpty()) {
            withTimeoutOrNull(1_500L) {
                tryCloudAction { baseline = fetch().also(::accept) }
            }
        }
        val result = write()
        // A failed preflight must not let a passive sync appear to be the preceding live award.
        if (notify == null) pendingUnlocks = emptySet()
        if (notify != null) {
            pendingUnlocks = pendingUnlocks + baseline.orEmpty().values
                .filter { !it.earned && notify(it.badge) }.map { it.badge }
        }
        invalidate()
        result
    }

    private suspend fun fetch(): Map<String, ProfileAchievement> {
        val rows = repository.list()
        currentCoroutineContext().ensureActive()
        return rows.associateBy { it.badge }
    }

    private fun accept(fetched: Map<String, ProfileAchievement>) {
        save(Snapshot(fetched, fetchedAtMillis = nowMillis()))
        val unlocked = pendingUnlocks.filterTo(mutableSetOf()) { fetched[it]?.earned == true }
        pendingUnlocks = emptySet()
        if (unlocked.isNotEmpty()) onUnlocked(unlocked)
    }

    private fun save(next: Snapshot) {
        snapshot = next
        if (runCatching { settings.putString(key, Json.encodeToString(next)) }.isFailure) {
            runCatching { settings.remove(key) }
        }
    }
}

internal val LocalProfileAchievementCache = staticCompositionLocalOf<ProfileAchievementCache?> { null }
