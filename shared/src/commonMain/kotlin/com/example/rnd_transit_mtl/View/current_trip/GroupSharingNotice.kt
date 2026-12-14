/*
 * Main author(s): Caio (68%), Artiom (32%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (live group trips #122), ~68% of the lines
 */

package com.example.rnd_transit_mtl.View.current_trip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ViewModels.together.SharingStatus
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite

// Layout settings — dp padding and corner radius of the location-sharing line.
private val SharingNoticeOuterPadding = 8.dp
private val SharingNoticeCornerRadius = 12.dp
private val SharingNoticeInnerPadding = 10.dp

/**
 * Says whether the user's position is going to the group, with Stop sharing / Share again
 * (decision 90.Q2). Renders nothing off the group trip.
 *
 * @param status Whether the position is shared.
 * @param enabled Whether the button accepts taps.
 * @param onStop Stops sharing.
 * @param onResume Shares again.
 * @param modifier Configuration applied to the line.
 */
@Composable
internal fun GroupSharingNotice(
    status: SharingStatus,
    enabled: Boolean,
    onStop: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (text, action) = when (status) {
        SharingStatus.Off -> return
        SharingStatus.Sharing -> "Sharing your location with the group" to ("Stop sharing" to onStop)
        SharingStatus.Stopping -> "Stopping location sharing…" to ("Share again" to onResume)
        SharingStatus.Stopped -> "Location sharing is off" to ("Share again" to onResume)
        SharingStatus.Unavailable -> "Can't share your location right now" to ("Stop sharing" to onStop)
    }
    Row(
        modifier
            .padding(horizontal = SharingNoticeOuterPadding)
            .background(TransitWhite, RoundedCornerShape(SharingNoticeCornerRadius))
            .padding(start = SharingNoticeInnerPadding)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = TransitComplementary, fontSize = 12.sp)
        TextButton(onClick = action.second, enabled = enabled) {
            Text(action.first, color = TransitMain, fontSize = 12.sp)
        }
    }
}
