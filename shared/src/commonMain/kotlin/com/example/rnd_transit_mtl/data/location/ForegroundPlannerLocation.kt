/*
 * Main author(s): Artiom (95%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.data.location

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.geo.inMontrealServiceArea
import kotlinx.coroutines.flow.filterNotNull
import kotlin.time.Clock

/** Shares accepted fixes and raw tracking data between the map, planner, and active trip. */
internal class ForegroundPlannerLocation(
    private val startOrRefresh: () -> Unit,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : PlannerLocation {
    override var fix by mutableStateOf<LocationUpdate.Fix?>(null)
        private set
    override var currentUpdate by mutableStateOf<LocationUpdate?>(null)
        private set
    override val containsPoint: (GeoPoint) -> Boolean = ::inMontrealServiceArea
    var recenterRequest by mutableIntStateOf(0)
        private set
    override val jumpFilter = LocationJumpFilter()
    val movementHeading = MovementHeading()
    override val automaticOriginUpdates = snapshotFlow {
        when (val update = currentUpdate) {
            is LocationUpdate.Fix -> fix
            else -> update
        }
    }.filterNotNull()
    override val trackingUpdates = snapshotFlow { currentUpdate }.filterNotNull()
    private val requests = LocationRequestQueue()

    override fun request(onResult: ((LocationUpdate.Fix?) -> Unit)?) {
        requests.add(now(), onResult ?: { result ->
            if (result != null && containsPoint(result.point)) recenterRequest++
        })
        startOrRefresh()
    }

    fun receive(update: LocationUpdate) {
        currentUpdate = update
        when (update) {
            is LocationUpdate.Fix -> {
                val time = now()
                val result = jumpFilter.evaluate(update, time) ?: return
                fix = result.trustedFix
                if (result.accepted) result.trustedFix?.let {
                    movementHeading.receive(it)
                    requests.receive(it, time)
                }
            }
            LocationUpdate.PermissionDenied -> requests.denyAccess()
            LocationUpdate.Unavailable -> Unit
        }
    }

    fun expireRequests() = requests.expire(now())

    fun pause() {
        currentUpdate = null
        requests.denyAccess()
    }
}
