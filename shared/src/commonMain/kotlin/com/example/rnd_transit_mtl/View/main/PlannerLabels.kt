package com.example.rnd_transit_mtl.View.main

import androidx.compose.runtime.Composable
import com.example.rnd_transit_mtl.ui.language.stringResource
import org.jetbrains.compose.resources.pluralStringResource
import rnd_transit_mtl.shared.generated.resources.*

/** Resolve localized text during composition so callbacks can safely use it later. */
internal class PlannerLabels(
    val hostOnly: String,
    val activeTripExists: String,
    val startFailed: String,
    val tripGone: String,
    val tripPreserved: String,
    val currentNavUnavailable: String,
    val completedNavUnavailable: String,
    val chooseStart: String,
    val noNewTrip: String,
    val idUnavailable: String,
    val guestUnavailable: String,
    val requestFailed: String,
    val sampleAddress: String,
    val pinned: String,
    val searchHint: String,
    val currentLocation: String,
    val unavailableOrOutside: String,
    val sampleLocation: String,
    val chooseInside: String,
    val permissionOff: String,
    val stale: String,
    val outside: String,
    val boundedMinutes: String,
    val failureNoRoute: String,
    val failureUnlinked: String,
    val failurePermission: String,
    val failureLocation: String,
    val failureSignIn: String,
    val failureProvider: String,
    val failureInvalid: String,
)

@Composable
internal fun plannerLabels(boundedMinutes: Int) = PlannerLabels(
    hostOnly = stringResource(Res.string.planner_host_only),
    activeTripExists = stringResource(Res.string.start_active_exists),
    startFailed = stringResource(Res.string.start_failed),
    tripGone = stringResource(Res.string.planner_trip_gone),
    tripPreserved = stringResource(Res.string.planner_trip_preserved),
    currentNavUnavailable = stringResource(Res.string.planner_current_nav_unavailable),
    completedNavUnavailable = stringResource(Res.string.planner_completed_nav_unavailable),
    chooseStart = stringResource(Res.string.planner_choose_start),
    noNewTrip = stringResource(Res.string.planner_no_new_trip),
    idUnavailable = stringResource(Res.string.planner_id_unavailable),
    guestUnavailable = stringResource(Res.string.planner_guest_unavailable),
    requestFailed = stringResource(Res.string.planner_request_failed),
    sampleAddress = stringResource(Res.string.sample_address_unconnected),
    pinned = stringResource(Res.string.origin_pinned).ifBlank { "Pinned location" },
    searchHint = stringResource(Res.string.origin_search_hint),
    currentLocation = stringResource(Res.string.origin_current_location).ifBlank { "Current location" },
    unavailableOrOutside = stringResource(Res.string.origin_unavailable_or_outside),
    sampleLocation = stringResource(Res.string.origin_sample_unconnected),
    chooseInside = stringResource(Res.string.origin_choose_inside),
    permissionOff = stringResource(Res.string.origin_permission_off),
    stale = stringResource(Res.string.origin_stale),
    outside = stringResource(Res.string.origin_outside),
    boundedMinutes = pluralStringResource(Res.plurals.minutes_count, boundedMinutes, boundedMinutes),
    failureNoRoute = stringResource(Res.string.failure_no_route),
    failureUnlinked = stringResource(Res.string.failure_unlinked_walking),
    failurePermission = stringResource(Res.string.failure_permission),
    failureLocation = stringResource(Res.string.failure_location_unavailable),
    failureSignIn = stringResource(Res.string.failure_sign_in),
    failureProvider = stringResource(Res.string.failure_provider),
    failureInvalid = stringResource(Res.string.failure_invalid),
)
