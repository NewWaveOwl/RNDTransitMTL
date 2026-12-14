/*
 * Main author(s): Caio (83%)
 * AI-generated: 100% (source: README ML3 contribution table)
 * Not counted as human-written code: AI level-up (live group trips #122), ~83% of the lines
 */

package com.example.rnd_transit_mtl.ui.global_ui_ellements.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.model.group.GroupParticipant
import com.example.rnd_transit_mtl.model.group.GroupSectionState
import com.example.rnd_transit_mtl.model.group.GroupUnavailableReason
import com.example.rnd_transit_mtl.model.group.groupSectionOf
import com.example.rnd_transit_mtl.model.ids.GroupTripId
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.GroupTripBadge
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.GroupTripSection
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite

// Layout settings — dp padding and spacing around the previewed sections.
private val GroupPreviewPadding = 16.dp
private val GroupPreviewSpacing = 24.dp

private val previewGroupSection = groupSectionOf(
    GroupTripId("preview-group-trip"),
    listOf(
        GroupParticipant(UserId("ana"), "Ana", isCurrentUser = false, isHost = true),
        GroupParticipant(UserId("me"), "Ben", isCurrentUser = true),
        GroupParticipant(UserId("cleo"), "Cleo", isCurrentUser = false),
    ),
)

@Preview(name = "Group section · trip tab states", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
fun GroupTripSectionStatesPreview() {
    RNDTransitTheme {
        Column(
            Modifier.fillMaxSize().background(TransitWhite).padding(GroupPreviewPadding),
            verticalArrangement = Arrangement.spacedBy(GroupPreviewSpacing),
        ) {
            GroupTripSection(previewGroupSection, "Group", TransitMain, onRetry = null)
            GroupTripSection(
                (previewGroupSection as GroupSectionState.Ready).copy(reconnecting = true),
                "Group", TransitMain, onRetry = null,
            )
            GroupTripSection(GroupSectionState.Loading, "Group", TransitMain, onRetry = null)
            GroupTripSection(GroupSectionState.Unavailable(GroupUnavailableReason.Ended), "Group", TransitMain, onRetry = null)
        }
    }
}

@Preview(name = "Group section · history states", showBackground = true, widthDp = 360, heightDp = 520)
@Composable
fun GroupTripSectionHistoryPreview() {
    RNDTransitTheme {
        Column(
            Modifier.fillMaxSize().background(TransitComplementary).padding(GroupPreviewPadding),
            verticalArrangement = Arrangement.spacedBy(GroupPreviewSpacing),
        ) {
            GroupTripBadge(previewGroupSection, TransitWhite)
            GroupTripSection(previewGroupSection, "Travelled with", TransitWhite, onRetry = null)
            GroupTripSection(
                GroupSectionState.Unavailable(GroupUnavailableReason.Offline),
                "Travelled with", TransitWhite, onRetry = {},
            )
            GroupTripSection(
                GroupSectionState.Unavailable(GroupUnavailableReason.SignedOut),
                "Travelled with", TransitWhite, onRetry = null,
            )
        }
    }
}
