/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.main

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import kotlin.math.roundToInt

// Layout settings — dp offsets and padding for the map attribution badge above the GO bar.
private val AttributionClearanceAboveGo = 22.dp
private val AttributionStartInset = 8.dp

@Composable
internal fun PlannerMapAttributionBadge(goTopPx: Float, density: Density) {
    // Live renderers place their own credits using the map bottom inset.
    if (LocalTransitMap.current != null) return
    SampleMapAttribution(
        Modifier.offset { IntOffset(0, (goTopPx - with(density) { AttributionClearanceAboveGo.toPx() }).roundToInt()) }
            .padding(start = AttributionStartInset),
    )
}
