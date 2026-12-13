package com.example.rnd_transit_mtl

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.rnd_transit_mtl.data.supabase.SupabaseBackend
import com.example.rnd_transit_mtl.data.trips.*
import com.example.rnd_transit_mtl.state.trip.GuestAchievementProgress
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.*

/** Only mounted for an explicit launcher request, after account restoration. */
@Composable
internal fun AchievementShare(
    guest: Boolean,
    progress: GuestAchievementProgress?,
    wild: Boolean,
    repository: TripRepository?,
    achievements: AchievementRepository?,
    respond: (String?) -> Unit,
) {
    var attempt by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(attempt) {
        if (attempt == 0) return@LaunchedEffect
        failed = false
        var cloud: JsonObject? = null
        tryCloudAction {
            cloud = SupabaseBackend.client.postgrest.rpc("achievement_tracker").decodeSingle<JsonObject>()
        }
        failed = !tryCloudAction {
            val data = cloud
            val result = buildJsonObject {
                if (guest) {
                    put("trips", progress?.receipts?.size ?: 0)
                    put("walked", progress?.walkingMeters ?: 0.0)
                    put("metres", progress?.totalMeters ?: 0.0)
                    put("badges", buildJsonArray {
                        progress?.earnedBadges()?.forEach { add(it) }
                        if (wild) add(FIRST_WILD_MODE_BADGE)
                    })
                } else if (data != null) {
                    for (field in listOf("trips", "walked", "metres", "badges")) {
                        put(field, data.getValue(field))
                    }
                } else {
                    // Older installations have profile totals but no walking breakdown.
                    val totals = requireNotNull(repository).profileTripTotals()
                    val earned = requireNotNull(achievements).list().filter { it.earned }
                    put("trips", totals.completedTrips)
                    put("metres", totals.distanceKm * 1000)
                    put("badges", buildJsonArray { earned.forEach { add(it.badge) } })
                }
                data?.get("leaders")?.let { put("leaders", it) }
                data?.get("boards")?.let { put("boards", it) }
            }
            respond(result.toString())
        }
    }
    val busy = attempt > 0 && !failed
    AlertDialog(
        onDismissRequest = { respond(null) },
        title = { Text("Share statistics?") },
        text = { Text(when {
            failed -> "Couldn’t load statistics. Check your connection and try again."
            busy -> "Loading statistics…"
            else -> "Send trip totals, earned badges and anonymous rankings to Achievement Tracker?"
        }) },
        confirmButton = {
            TextButton(enabled = !busy, onClick = { attempt++ }) {
                Text(if (failed) "Retry" else "Return achievements")
            }
        },
        dismissButton = { TextButton(onClick = { respond(null) }) { Text("Cancel") } },
    )
}
