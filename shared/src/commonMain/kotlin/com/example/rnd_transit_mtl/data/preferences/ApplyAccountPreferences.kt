/*
 * Main author(s): Caio (100%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3)
 */

package com.example.rnd_transit_mtl.data.preferences

import com.example.rnd_transit_mtl.model.Accounts.UserPreferences
import com.example.rnd_transit_mtl.ui.language.LanguagePreference
import com.example.rnd_transit_mtl.ui.units.DistanceUnitPreference

/**
 * Applies a just-loaded account's preferences on this device: the unit, language and speeds.
 *
 * Preferences whose save failed on this device ([pending]) win over the account's older
 * [saved] ones, so a failed save isn't undone by the next sign-in.
 */
internal fun applyAccountPreferences(
    saved: UserPreferences?,
    pending: PendingPreferences,
    distanceUnit: DistanceUnitPreference,
    language: LanguagePreference,
    paceSpeeds: PaceSpeedPreference,
) {
    val preferences = pending.value ?: saved ?: return
    preferences.distanceUnit?.let(distanceUnit::update)
    preferences.language?.let(language::update)
    paceSpeeds.update(preferences.walkSpeedKmh, preferences.dashSpeedKmh)
}
