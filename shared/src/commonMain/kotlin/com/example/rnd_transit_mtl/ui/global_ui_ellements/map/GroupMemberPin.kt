/*
 * Main author(s): Caio (77%), Artiom (23%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (live group trips #122), ~74% of the lines
 */

package com.example.rnd_transit_mtl.ui.global_ui_ellements.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.model.group.GroupMapMarker
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import kotlin.math.roundToInt
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

// Layout settings — dp sizes of a group member's map pin; a stale pin is drawn at StalePinAlpha.
private val GroupPinDotSize = 26.dp
private val GroupPinDotBorder = 2.dp
private val GroupPinLabelMaxWidth = 160.dp
private val GroupPinLabelCornerRadius = 8.dp
private val GroupPinSpacing = 2.dp
private const val StalePinAlpha = 0.45f

/**
 * Another group member on the trip map: a teal dot with their initial and a name label,
 * distinct from the orange marker for the user. A stale position is faded and says when
 * it was last seen, so it never passes for a live one.
 *
 * @param marker What to draw.
 * @param modifier Positioning supplied by the map (for example placedAt or [centeredAt]).
 */
@Composable
fun GroupMemberPin(marker: GroupMapMarker, modifier: Modifier = Modifier) {
    val label = listOfNotNull(marker.label, marker.lastSeen).joinToString(" · ")
    val textMember = if (marker.stale) stringResource(Res.string.pin_member, label)
    else stringResource(Res.string.pin_member_live, marker.label)
    Column(
        modifier
            .alpha(if (marker.stale) StalePinAlpha else 1f)
            .semantics(mergeDescendants = true) {
                contentDescription = textMember
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(GroupPinSpacing),
    ) {
        Box(
            Modifier
                .size(GroupPinDotSize)
                .background(TransitComplementary, CircleShape)
                .border(GroupPinDotBorder, TransitWhite, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                marker.label.take(1).uppercase(),
                color = TransitWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            label,
            color = TransitComplementary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .widthIn(max = GroupPinLabelMaxWidth)
                .background(TransitWhite, RoundedCornerShape(GroupPinLabelCornerRadius))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/**
 * Places a pin so its dot's centre is at ([x], [y]) pixels in the parent, without taking
 * up layout space.
 *
 * @param x Horizontal position in pixels.
 * @param y Vertical position in pixels.
 */
internal fun Modifier.centeredAt(x: Float, y: Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    val dotCenter = (GroupPinDotSize / 2).roundToPx()
    layout(0, 0) {
        placeable.place(x.roundToInt() - placeable.width / 2, y.roundToInt() - dotCenter)
    }
}
