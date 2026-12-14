/*
 * Main author(s): Caio (87%)
 * AI-generated: ~95% (source: ML4B decision log M4B-A3; README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~75% of the lines
 */

package com.example.rnd_transit_mtl.ui.global_ui_ellements.trip

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.model.group.GameState
import com.example.rnd_transit_mtl.model.group.GroupParticipant
import com.example.rnd_transit_mtl.model.group.GroupSectionState
import com.example.rnd_transit_mtl.model.group.GroupUnavailableReason
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.rnd_nav_groups
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

// Layout settings — dp sizes for the group section; text sizes in sp.
private val GroupSectionSpacing = 6.dp
private val GroupSectionHeaderSpacing = 8.dp
private val GroupSectionIconSize = 20.dp
private val GroupSectionCompactIconSize = 16.dp
private val GroupSectionCompactSpacing = 6.dp

/**
 * Who is (trip tab) or was (History) on a group trip: party size, each person (you first,
 * the host marked) and the game state. Renders nothing for a solo trip.
 *
 * @param state What to show.
 * @param title Section heading: "Group" for the live group, "Travelled with" in History.
 * @param contentColor Text and icon colour, matching the surface the section sits on.
 * @param onRetry Retries a failed read; null hides Retry (for example when the group ended).
 * @param modifier Configuration applied to the section.
 */
@Composable
fun GroupTripSection(
    state: GroupSectionState,
    title: String,
    contentColor: Color,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    if (state == GroupSectionState.Solo) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(GroupSectionSpacing)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GroupSectionHeaderSpacing)) {
            GroupIcon(contentColor, GroupSectionIconSize)
            Text(
                title,
                color = contentColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
        }
        when (state) {
            GroupSectionState.Solo -> Unit
            GroupSectionState.Loading -> Text(stringResource(Res.string.group_loading), color = contentColor.copy(alpha = 0.7f), fontSize = 14.sp)
            is GroupSectionState.Unavailable -> {
                Text(unavailableText(state.reason), color = contentColor, fontSize = 14.sp)
                if (onRetry != null && state.reason == GroupUnavailableReason.Offline) {
                    TextButton(onClick = onRetry) { Text(stringResource(Res.string.action_retry), color = contentColor) }
                }
            }
            is GroupSectionState.Ready -> {
                val details = state.details
                Text(partySizeText(details.partySize), color = contentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                details.participants.forEach { person ->
                    Text(
                        participantText(person),
                        color = contentColor,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(gameText(details.gameState), color = contentColor, fontSize = 14.sp)
                if (state.reconnecting) {
                    Text(stringResource(Res.string.group_reconnecting), color = contentColor.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
        }
    }
}

/**
 * The history card's one-line version: the group icon and the party size. Renders nothing
 * for a solo trip.
 *
 * @param state What to show.
 * @param contentColor Text and icon colour.
 * @param modifier Configuration applied to the row.
 */
@Composable
fun GroupTripBadge(
    state: GroupSectionState,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    if (state == GroupSectionState.Solo) return
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GroupSectionCompactSpacing),
    ) {
        GroupIcon(contentColor, GroupSectionCompactIconSize)
        Text(
            if (state is GroupSectionState.Ready) partySizeText(state.details.partySize) else stringResource(Res.string.group_trip),
            color = contentColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** The existing groups icon, tinted to the surface. */
@Composable
private fun GroupIcon(color: Color, size: androidx.compose.ui.unit.Dp) {
    Image(
        painterResource(Res.drawable.rnd_nav_groups),
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        modifier = Modifier.size(size),
    )
}

/** "Party of N". */
@Composable
internal fun partySizeText(size: Int): String = stringResource(Res.string.group_party_of, size)

/** A person's line: "You" for the current user, and "(host)" for the host. */
@Composable
internal fun participantText(person: GroupParticipant): String {
    val name = if (person.isCurrentUser) stringResource(Res.string.group_you) else person.displayName
    return if (person.isHost) stringResource(Res.string.group_host_suffix, name) else name
}

/** The game line. */
@Composable
internal fun gameText(game: GameState): String = when (game) {
    GameState.None -> stringResource(Res.string.group_no_game)
    is GameState.Active -> stringResource(Res.string.group_game, game.name)
}

/** Why the details are missing. */
@Composable
internal fun unavailableText(reason: GroupUnavailableReason): String = stringResource(
    when (reason) {
        GroupUnavailableReason.Offline -> Res.string.group_unavailable_offline
        GroupUnavailableReason.Ended -> Res.string.group_unavailable_ended
        GroupUnavailableReason.SignedOut -> Res.string.group_unavailable_signed_out
    }
)
