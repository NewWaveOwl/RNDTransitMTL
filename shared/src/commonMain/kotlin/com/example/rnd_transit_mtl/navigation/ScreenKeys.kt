/*
 * Main author(s): Artiom (82%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: AI level-up (live group trips #122) and mockup-based UI (#79), ~5% of the lines
 */

package com.example.rnd_transit_mtl.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.model.review.TripReviewMode
import com.example.rnd_transit_mtl.model.trip.Trip
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import org.jetbrains.compose.resources.StringResource
import rnd_transit_mtl.shared.generated.resources.*

/**
 * Literal sealed-class route hierarchy for Navigation 3 destinations.
 * Preserves serialized `@SerialName` discriminators across package/file splits.
 */
@Serializable
@SerialName("com.example.rnd_transit_mtl.ScreenKey")
sealed class ScreenKey : NavKey {
    /** User-facing title rendered by the shared page header (a getter, so it is never serialized). */
    abstract val screenTitle: StringResource

    /** Title in the web layout's page header; defaults to [screenTitle]. */
    open val browserTitle: StringResource get() = screenTitle
}

@Serializable
@SerialName("com.example.rnd_transit_mtl.MainScreenKey")
data object MainScreenKey : ScreenKey() {
    override val screenTitle get() = Res.string.title_home
}

@Serializable
@SerialName("com.example.rnd_transit_mtl.CompassScreenKey")
data object CompassScreenKey : ScreenKey() {
    override val screenTitle get() = Res.string.title_compass
}

/** Together tab: create, join and follow a live group (#88). */
@Serializable
@SerialName("com.example.rnd_transit_mtl.TogetherScreenKey")
data object TogetherScreenKey : ScreenKey() {
    override val screenTitle get() = Res.string.title_together
}

@Serializable
@SerialName("com.example.rnd_transit_mtl.ProfileScreenKey")
data object ProfileScreenKey : ScreenKey() {
    override val screenTitle get() = Res.string.title_user
    override val browserTitle get() = Res.string.title_profile
}

/**
 * Authentication route allowing sign-in or registration entry.
 *
 * @property register Whether the form starts in account-registration mode.
 */
@Serializable
@SerialName("com.example.rnd_transit_mtl.AuthScreenKey")
data class AuthScreenKey(val register: Boolean = false) : ScreenKey() {
    override val screenTitle get() = Res.string.title_sign_in
}

@Serializable
@SerialName("com.example.rnd_transit_mtl.AboutScreenKey")
data object AboutScreenKey : ScreenKey() {
    override val screenTitle get() = Res.string.title_about
}

@Serializable
@SerialName("com.example.rnd_transit_mtl.SettingsScreenKey")
data object SettingsScreenKey : ScreenKey() {
    override val screenTitle get() = Res.string.title_settings
}

@Serializable
data object PersonalStatisticsKey : ScreenKey() {
    override val screenTitle get() = Res.string.personal_statistics
}

@Serializable
data object LeaderboardKey : ScreenKey() {
    override val screenTitle get() = Res.string.leaderboard
}

@Serializable
@SerialName("com.example.rnd_transit_mtl.HistoryScreenKey")
data object HistoryScreenKey : ScreenKey() {
    override val screenTitle get() = Res.string.title_history
    override val browserTitle get() = Res.string.title_trip_history
}

/**
 * Active or completed trip destination; [trip] supplies the stable ID resolved against [TripsStore].
 *
 * @property trip Snapshot whose ID selects the authoritative runtime trip record.
 */
@Serializable
@SerialName("com.example.rnd_transit_mtl.CurrentTripScreenKey")
data class CurrentTripScreenKey(
    val trip: Trip,
) : ScreenKey() {
    override val screenTitle get() = Res.string.title_current_trip
}

/**
 * Saved trip inspection route.
 *
 * @property tripId Stable identifier of the saved trip to display.
 */
@Serializable
@SerialName("com.example.rnd_transit_mtl.TripDetailsScreenKey")
data class TripDetailsScreenKey(
    val tripId: TripId,
) : ScreenKey() {
    override val screenTitle get() = Res.string.title_trip_details
}

/**
 * Restricted, serializable return destinations for review editing.
 * Saving the origin avoids relying on a transient callback after rotation.
 */
@Serializable
@SerialName("com.example.rnd_transit_mtl.ReviewOrigin")
sealed class ReviewOrigin {
    /** Returns the [ScreenKey] to navigate back to when editing finishes. */
    abstract fun destination(): ScreenKey

    @Serializable
    @SerialName("com.example.rnd_transit_mtl.ReviewOrigin.History")
    data object History : ReviewOrigin() {
        override fun destination(): ScreenKey = HistoryScreenKey
    }

    /**
     * Returns to a specific saved trip's details screen.
     *
     * @property tripId Stable trip identifier for the target details screen.
     */
    @Serializable
    @SerialName("com.example.rnd_transit_mtl.ReviewOrigin.Details")
    data class Details(
        val tripId: TripId,
    ) : ReviewOrigin() {
        override fun destination(): ScreenKey = TripDetailsScreenKey(tripId)
    }
}

/**
 * Trip review entry/edit destination.
 *
 * @property tripId Stable identifier of the trip being reviewed.
 * @property mode Initial post-trip review versus editing from History or Details.
 * @property origin Return target when [mode] is [TripReviewMode.EDIT].
 */
@Serializable
@SerialName("com.example.rnd_transit_mtl.TripReviewScreenKey")
data class TripReviewScreenKey(
    val tripId: TripId,
    val mode: TripReviewMode,
    val origin: ReviewOrigin = ReviewOrigin.History,
) : ScreenKey() {
    override val screenTitle get() = Res.string.title_rate_trip
}

/**
 * Explicit polymorphic serializer configuration for every concrete [ScreenKey] in the back stack.
 */
@Serializable
@SerialName("com.example.rnd_transit_mtl.SharedScreenKey")
data object SharedScreenKey : ScreenKey() {
    override val screenTitle get() = Res.string.title_shared
}

@Serializable
@SerialName("com.example.rnd_transit_mtl.EmptyTripScreenKey")
internal data object EmptyTripScreenKey : ScreenKey() {
    override val screenTitle get() = Res.string.title_current_trip
}

val backStackConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(MainScreenKey::class, MainScreenKey.serializer())
            subclass(SharedScreenKey::class, SharedScreenKey.serializer())
            subclass(EmptyTripScreenKey::class, EmptyTripScreenKey.serializer())
            subclass(CompassScreenKey::class, CompassScreenKey.serializer())
            subclass(TogetherScreenKey::class, TogetherScreenKey.serializer())
            subclass(ProfileScreenKey::class, ProfileScreenKey.serializer())
            subclass(AuthScreenKey::class, AuthScreenKey.serializer())
            subclass(AboutScreenKey::class, AboutScreenKey.serializer())
            subclass(SettingsScreenKey::class, SettingsScreenKey.serializer())
            subclass(PersonalStatisticsKey::class, PersonalStatisticsKey.serializer())
            subclass(LeaderboardKey::class, LeaderboardKey.serializer())
            subclass(HistoryScreenKey::class, HistoryScreenKey.serializer())
            subclass(CurrentTripScreenKey::class, CurrentTripScreenKey.serializer())
            subclass(TripReviewScreenKey::class, TripReviewScreenKey.serializer())
            subclass(TripDetailsScreenKey::class, TripDetailsScreenKey.serializer())
        }
    }
}
