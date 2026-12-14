/*
 * Main author(s): Caio (97%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3; README ML3 contribution table)
 */

package com.example.rnd_transit_mtl.ui.language

import androidx.compose.runtime.Composable
import com.example.rnd_transit_mtl.ViewModels.together.TogetherViewModel
import com.example.rnd_transit_mtl.data.group.GroupFailure
import org.jetbrains.compose.resources.StringResource
import rnd_transit_mtl.shared.generated.resources.*

/**
 * View models, the trip store and the group repository report problems as English text,
 * which their tests check. Screens show those messages through [translatedMessage],
 * which swaps a known message for its translation and leaves any other text unchanged.
 */
private val KnownMessages: Map<String, StringResource> by lazy {
    mapOf(
        // Group repository
        GroupFailure.InvalidCode().message!! to Res.string.vm_group_invalid_code,
        GroupFailure.AlreadyInGroup().message!! to Res.string.vm_group_already_in,
        GroupFailure.NotHost().message!! to Res.string.vm_group_not_host,
        GroupFailure.NotMember().message!! to Res.string.vm_group_not_member,
        GroupFailure.TripUnavailable().message!! to Res.string.vm_group_trip_unavailable,
        GroupFailure.NotSharing().message!! to Res.string.vm_group_not_sharing,
        GroupFailure.TripInProgress().message!! to Res.string.vm_group_trip_in_progress,
        GroupFailure.CodeGenerationFailed().message!! to Res.string.vm_group_code_failed,
        GroupFailure.Network().message!! to Res.string.vm_group_network,
        GroupFailure.Unexpected().message!! to Res.string.vm_group_unexpected,
        // Together
        TogetherViewModel.GROUP_ENDED_MESSAGE to Res.string.vm_group_ended,
        TogetherViewModel.GROUP_TRIP_DONE_MESSAGE to Res.string.vm_group_trip_done,
        "Shared, but your trip ended before it could be linked. It's saved as a solo trip." to Res.string.vm_shared_unlinked,
        "Finish your current trip before starting the group trip." to Res.string.vm_finish_before_group,
        "the host" to Res.string.vm_the_host,
        // Sign-in
        "Enter your email and password." to Res.string.vm_auth_enter_credentials,
        "Couldn’t sign in. Check your email, password, and connection, then try again." to Res.string.vm_auth_sign_in_failed,
        "Couldn’t create your account. Check your details and try again." to Res.string.vm_auth_create_failed,
        // Return trip
        "The completed trip is no longer available." to Res.string.vm_return_trip_gone,
        "Finish the current trip before starting a return." to Res.string.vm_return_finish_current,
        "An outbound transport is unavailable. Try the fastest option." to Res.string.vm_return_outbound_unavailable,
        "Return routing is unavailable. Retry." to Res.string.vm_return_routing_unavailable,
        "The provider did not return a real route to your saved starting point." to Res.string.vm_return_no_real_route,
        "Sign in to generate a return trip." to Res.string.vm_return_sign_in,
        "No suitable route is available with those transport choices. Your trip and starting point are saved." to Res.string.vm_return_no_route,
        "Choose a return route first." to Res.string.vm_return_choose_route,
        // Trip generation and the trip store
        "Choose a starting point." to Res.string.vm_choose_start,
        "Trip search timed out. Retry or adjust your choices." to Res.string.vm_search_timeout,
        "Sign in again to generate a trip." to Res.string.vm_sign_in_again,
        "The planner returned an incomplete loop." to Res.string.vm_incomplete_loop,
        "The planner did not return both directions of the round trip." to Res.string.vm_round_trip_incomplete,
        "The trip planner returned an invalid route." to Res.string.vm_invalid_route,
        "The routing service returned an invalid route." to Res.string.vm_invalid_route,
        "Choose 1-6 interest zones." to Res.string.vm_choose_zones,
        "This trip is already shared with a group." to Res.string.vm_already_shared,
    )
}

/** [message] in the app's language when it is a known message; otherwise unchanged. */
@Composable
fun translatedMessage(message: String): String =
    KnownMessages[message]?.let { stringResource(it) } ?: message
