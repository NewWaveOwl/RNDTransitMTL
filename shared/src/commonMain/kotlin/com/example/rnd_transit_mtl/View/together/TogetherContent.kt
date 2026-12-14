/*
 * Main author(s): Caio (77%), Artiom (23%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (live group trips #122), ~70% of the lines
 */

package com.example.rnd_transit_mtl.View.together

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.navigation.LocalTripNavigation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.rnd_transit_mtl.ui.global_ui_ellements.TransitConfirmationDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.View.together.components.GroupMembersList
import com.example.rnd_transit_mtl.View.together.components.JoinGroupForm
import com.example.rnd_transit_mtl.ViewModels.together.GroupConnection
import com.example.rnd_transit_mtl.ViewModels.together.TogetherTripAction
import com.example.rnd_transit_mtl.ViewModels.together.TogetherUiState
import com.example.rnd_transit_mtl.model.group.Group
import com.example.rnd_transit_mtl.model.ids.UserId
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.V3Button
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.V3FeaturePadding
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.V3Heading
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.V3Page
import com.example.rnd_transit_mtl.ui.global_ui_ellements.trip.V3SectionPadding
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitHighlight
import com.example.rnd_transit_mtl.ui.theme.TransitSelected
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.rnd_logo_on_blue
import rnd_transit_mtl.shared.generated.resources.rnd_nav_groups
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.language.translatedMessage

// Layout settings — dp sizes and spacing from the "explore together" mockup (docs/mockups/together.png).
private val PanelSpacing = 16.dp
private val PanelLogoSize = 52.dp
private val GroupsIconSize = 36.dp
private val CodeCornerRadius = 16.dp
private val CodeHorizontalPadding = 16.dp
private val MessageCornerRadius = 16.dp
// V3SectionPadding and V3FeaturePadding come from ui/global_ui_ellements/trip/TripV3Shared.kt.

/**
 * User actions on the Together screen.
 *
 * @property onGo Returns to the planner.
 * @property onSignIn Opens sign-in; groups need an account.
 * @property onCreate Creates a group.
 * @property onToggleJoin Shows or hides the join-by-code field.
 * @property onCodeChange Receives the code text after each edit.
 * @property onJoin Joins with the typed code.
 * @property onLeave Leaves the group (ends it for everyone when the host leaves).
 * @property onShareTrip Shares the host's active trip.
 * @property onStartTrip Starts the user's copy of the group trip.
 * @property onOpenActiveTrip Opens the trip the user is already on.
 * @property onDismissMessage Clears the shown message.
 * @property onRetry Looks for the user's group again.
 */
internal data class TogetherCallbacks(
    val onSignIn: () -> Unit = {},
    val onCreate: () -> Unit = {},
    val onToggleJoin: () -> Unit = {},
    val onCodeChange: (String) -> Unit = {},
    val onJoin: () -> Unit = {},
    val onLeave: () -> Unit = {},
    val onShareTrip: () -> Unit = {},
    val onStartTrip: () -> Unit = {},
    val onOpenActiveTrip: () -> Unit = {},
    val onDismissMessage: () -> Unit = {},
    val onRetry: () -> Unit = {},
)

/**
 * Together tab: "explore together" with a teal panel to create or join a group, which
 * turns into the live group (code, members, trip action, leave) once the user is in one.
 *
 * @param state Screen state, or null for a guest, who must sign in first.
 * @param currentUserId The signed-in user, or null for a guest.
 * @param tripAction The trip action to offer; see togetherTripAction.
 * @param callbacks User actions.
 * @param modifier Configuration applied to the page.
 */
@Composable
internal fun TogetherContent(
    state: TogetherUiState?,
    currentUserId: UserId?,
    tripAction: TogetherTripAction,
    callbacks: TogetherCallbacks,
    modifier: Modifier = Modifier,
) {
    if (LocalBrowserLayout.current) {
        val navigation = LocalTripNavigation.current
        V3Page(modifier, backgroundColor = TransitWhite) {
            V3Heading(stringResource(Res.string.together_title), null)
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
                val controls: @Composable (Modifier) -> Unit = { panel ->
                    Column(panel, verticalArrangement = Arrangement.spacedBy(PanelSpacing)) {
                        GroupControls(state, currentUserId, tripAction, callbacks)
                    }
                }
                val choices: @Composable (Modifier) -> Unit = { panel ->
                    Column(panel.background(TransitSelected).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(Res.string.shared_choices), fontSize = 22.sp,
                            fontWeight = FontWeight.Bold, color = TransitComplementary)
                        Text(stringResource(Res.string.shared_choices_body), color = TransitComplementary)
                        Button(onClick = { navigation.returnToPlanner(preserveReviewDraft = true) }) {
                            Text(stringResource(Res.string.shared_set_choices))
                        }
                    }
                }
                if (maxWidth >= 760.dp) {
                    Row(Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        controls(Modifier.weight(3f))
                        choices(Modifier.weight(2f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        controls(Modifier.fillMaxWidth())
                        choices(Modifier.fillMaxWidth())
                    }
                }
            }
        }
        return
    }
    V3Page(modifier, backgroundColor = Color.White) {
        V3Heading(title = stringResource(Res.string.together_title), subtitle = null)

        GroupControls(state, currentUserId, tripAction, callbacks)

        Column(
            Modifier.fillMaxWidth().background(TransitSelected).padding(V3FeaturePadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(Res.string.together_shared_choices),
                color = TransitComplementary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(Res.string.together_shared_body),
                color = TransitComplementary,
                fontSize = 14.sp,
            )
        }

        Column(Modifier.fillMaxWidth().padding(V3FeaturePadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Games are research for #104; the entry point is shown but not active yet.
            V3Button(label = stringResource(Res.string.together_game_preview), onClick = {}, enabled = false, secondary = true)
            Text(stringResource(Res.string.together_coming_soon), color = TransitComplementary, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        Text(
            stringResource(Res.string.together_group_ends),
            color = TransitWhite,
            fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth().background(TransitComplementary).padding(V3SectionPadding),
        )
    }
}

@Composable
private fun GroupControls(
    state: TogetherUiState?,
    currentUserId: UserId?,
    tripAction: TogetherTripAction,
    callbacks: TogetherCallbacks,
) {
    Column(
        Modifier.fillMaxWidth().background(TransitComplementary).padding(V3FeaturePadding),
        verticalArrangement = Arrangement.spacedBy(PanelSpacing),
    ) {
        Image(
            painterResource(Res.drawable.rnd_logo_on_blue),
            contentDescription = null,
            modifier = Modifier.size(PanelLogoSize),
        )
        val group = state?.group
        when {
            state?.loading == true -> CircularProgressIndicator(color = TransitSelected)
            group != null && currentUserId != null ->
                GroupPanel(group, state, currentUserId, tripAction, callbacks)
            else -> InvitationPanel(state, callbacks)
        }
    }

    state?.message?.let { message ->
        MessageCard(
            translatedMessage(message),
            onDismiss = callbacks.onDismissMessage,
            // After a failed first load, the group may exist but isn't shown yet.
            onRetry = callbacks.onRetry.takeIf { state.loadFailed },
        )
    }
}

/** Before joining: the mockup's stringResource(Res.string.together_bring_friends) invitation. */
@Composable
private fun ColumnScope.InvitationPanel(state: TogetherUiState?, callbacks: TogetherCallbacks) {
    val signedIn = state != null
    val busy = state?.busy == true
    Text(
        stringResource(Res.string.together_bring_friends),
        color = TransitWhite,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        stringResource(Res.string.together_invite_body),
        color = TransitWhite,
        fontSize = 14.sp,
    )
    Image(
        painterResource(Res.drawable.rnd_nav_groups),
        contentDescription = null,
        colorFilter = ColorFilter.tint(TransitSelected),
        modifier = Modifier.size(GroupsIconSize),
    )
    V3Button(
        label = stringResource(if (signedIn) Res.string.together_create else Res.string.together_sign_in_to_create),
        onClick = if (signedIn) callbacks.onCreate else callbacks.onSignIn,
        enabled = !busy,
    )
    V3Button(
        label = stringResource(Res.string.together_join_with_code),
        onClick = if (signedIn) callbacks.onToggleJoin else callbacks.onSignIn,
        enabled = !busy,
        secondary = true,
    )
    if (state?.joinFormOpen == true) {
        JoinGroupForm(
            code = state.codeInput,
            codeValid = state.codeValid,
            busy = busy,
            onCodeChange = callbacks.onCodeChange,
            onJoin = callbacks.onJoin,
        )
    }
}

/** In a group: code to share, live members, the trip action and Leave. */
@Composable
private fun ColumnScope.GroupPanel(
    group: Group,
    state: TogetherUiState,
    currentUserId: UserId,
    tripAction: TogetherTripAction,
    callbacks: TogetherCallbacks,
) {
    val isHost = group.isHost(currentUserId)
    var confirmLeave by rememberSaveable { mutableStateOf(false) }

    Text(
        if (isHost) stringResource(Res.string.together_your_group) else stringResource(Res.string.together_host_group, group.host?.displayName ?: stringResource(Res.string.together_the_host)),
        color = TransitWhite,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(Res.string.together_join_code), color = TransitWhite, fontSize = 14.sp)
        Text(
            group.joinCode.value,
            color = TransitComplementary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp,
            modifier = Modifier
                .background(TransitSelected, RoundedCornerShape(CodeCornerRadius))
                .padding(horizontal = CodeHorizontalPadding, vertical = 4.dp),
        )
    }
    Text(stringResource(Res.string.together_share_code), color = TransitWhite, fontSize = 14.sp)

    if (state.connection == GroupConnection.Reconnecting) {
        Text(
            stringResource(Res.string.together_reconnecting),
            color = TransitComplementary,
            fontSize = 13.sp,
            modifier = Modifier
                .fillMaxWidth()
                .background(TransitHighlight, RoundedCornerShape(MessageCornerRadius))
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }

    Text(
        stringResource(Res.string.group_party_of, group.partySize),
        color = TransitSelected,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
    )
    GroupMembersList(group.members, group.hostId, currentUserId)

    TripActionArea(tripAction, isHost, state.busy, callbacks)

    V3Button(
        label = stringResource(if (isHost) Res.string.together_end_group else Res.string.together_leave_group),
        onClick = { if (isHost) confirmLeave = true else callbacks.onLeave() },
        enabled = !state.busy,
        secondary = true,
    )

    if (confirmLeave) {
        TransitConfirmationDialog(
            title = stringResource(Res.string.together_end_title),
            message = stringResource(Res.string.together_end_body),
            confirm = stringResource(Res.string.together_end_group),
            dismiss = stringResource(Res.string.together_keep_group),
            onConfirm = {
                confirmLeave = false
                callbacks.onLeave()
            },
            onDismiss = { confirmLeave = false },
        )
    }
}

@Composable
private fun TripActionArea(
    action: TogetherTripAction,
    isHost: Boolean,
    busy: Boolean,
    callbacks: TogetherCallbacks,
) {
    when (action) {
        TogetherTripAction.ShareActiveTrip ->
            V3Button(label = stringResource(Res.string.together_share_trip), onClick = callbacks.onShareTrip, enabled = !busy)
        TogetherTripAction.StartGroupTrip ->
            V3Button(label = stringResource(Res.string.together_start_trip), onClick = callbacks.onStartTrip, enabled = !busy)
        TogetherTripAction.OnGroupTrip ->
            V3Button(label = stringResource(Res.string.together_open_trip), onClick = callbacks.onOpenActiveTrip, enabled = !busy)
        TogetherTripAction.FinishCurrentTripFirst ->
            PanelHint(stringResource(Res.string.together_host_shared))
        TogetherTripAction.WaitForHost ->
            PanelHint(stringResource(Res.string.together_waiting_host))
        TogetherTripAction.WaitForOthersToFinish ->
            PanelHint(
                stringResource(if (isHost) Res.string.together_finished_host else Res.string.together_finished_member),
            )
        TogetherTripAction.None ->
            if (isHost) PanelHint(stringResource(Res.string.together_plan_hint))
    }
}

@Composable
private fun PanelHint(text: String) {
    Text(text, color = TransitWhite, fontSize = 14.sp)
}

/**
 * A notice or error shown once.
 *
 * @param message Text to show.
 * @param onDismiss Clears the message.
 * @param onRetry Retries the failed first load, or null when there's nothing to retry.
 */
@Composable
private fun MessageCard(message: String, onDismiss: () -> Unit, onRetry: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(V3SectionPadding)
            .background(TransitHighlight.copy(alpha = 0.25f), RoundedCornerShape(MessageCornerRadius))
            .padding(start = V3SectionPadding)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(message, color = TransitComplementary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        if (onRetry != null) {
            TextButton(onClick = onRetry) { Text(stringResource(Res.string.action_retry), color = TransitComplementary) }
        }
        TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_ok), color = TransitComplementary) }
    }
}
