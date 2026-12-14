/*
 * Main author(s): Artiom (85%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.authentication.LocalAccountSession
import com.example.rnd_transit_mtl.data.trips.FIRST_WILD_MODE_BADGE
import com.example.rnd_transit_mtl.data.trips.LocalProfileAchievementCache
import com.example.rnd_transit_mtl.data.trips.LocalWildModeAchievement
import com.example.rnd_transit_mtl.data.trips.PROFILE_ACHIEVEMENT_REFRESH_MILLIS
import com.example.rnd_transit_mtl.data.trips.ProfileAchievement
import com.example.rnd_transit_mtl.data.trips.tryCloudAction
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.ui.theme.*
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.language.stringResource
import org.jetbrains.compose.resources.StringResource

internal enum class Badge(val id: String, val label: StringResource, val active: DrawableResource, val locked: DrawableResource) {
    FirstTrip("first_trip", Res.string.badge_first_trip, Res.drawable.web_badge_first_trip_active, Res.drawable.web_badge_first_trip_inactive),
    FirstKm("first_km", Res.string.badge_first_km, Res.drawable.web_badge_first_km_active, Res.drawable.web_badge_first_km_inactive),
    HundredKm("hundred_km", Res.string.badge_hundred_km, Res.drawable.web_badge_hundred_km_active, Res.drawable.web_badge_hundred_km_inactive),
    Group("group", Res.string.badge_group, Res.drawable.web_badge_group_active, Res.drawable.web_badge_group_inactive),
    TenTrips("ten_trips", Res.string.badge_ten_trips, Res.drawable.web_badge_ten_trips_active, Res.drawable.web_badge_ten_trips_inactive),
    Night("night", Res.string.badge_night, Res.drawable.web_badge_night_active, Res.drawable.web_badge_night_inactive),
    WildMode(FIRST_WILD_MODE_BADGE, Res.string.badge_wild_mode, Res.drawable.web_badge_wild_mode_active, Res.drawable.web_badge_wild_mode_inactive),
}

/** [ProfileAchievement.detail] in the app's language. */
@Composable
private fun achievementDetail(stat: ProfileAchievement?): String {
    val percentage = stat?.percentage
    if (stat == null || stat.totalUsers <= 0 || percentage == null) return stringResource(Res.string.badge_stats_unavailable)
    return stringResource(Res.string.badge_earned_share, percentage.toString().removeSuffix(".0"))
}

// Servers can still return the original badges during a staggered Wild Mode rollout.
internal val requiredProfileBadges = Badge.entries.filterNot { it == Badge.WildMode }.map { it.id }

@Composable
internal fun ProfileAchievements(web: Boolean) {
    val session = LocalAccountSession.current
    val cache = LocalProfileAchievementCache.current
    val wildAchievement = LocalWildModeAchievement.current
    val progress = LocalTripsStore.current.state.value.guestAchievements
    val stats = cache?.rows
    var failed by remember(cache) { mutableStateOf(false) }
    var attempt by remember(cache) { mutableIntStateOf(0) }
    LaunchedEffect(cache, cache?.revision, attempt) {
        if (cache == null) return@LaunchedEffect
        while (true) {
            failed = false
            failed = !tryCloudAction { cache.refreshIfNeeded(requiredProfileBadges) }
            val nextRefresh = if (failed) PROFILE_ACHIEVEMENT_REFRESH_MILLIS else cache.millisUntilRefresh(requiredProfileBadges)
            delay(nextRefresh.coerceAtLeast(1L))
        }
    }
    val earned = if (session == AccountSession.Guest) remember(progress) { progress?.earnedBadges().orEmpty() }
        else stats?.filterValues { it.earned }?.keys
    val wildEarned = wildAchievement?.earned == true
    val earnedWithWild = if (wildEarned) earned?.plus(FIRST_WILD_MODE_BADGE) else earned
    key(session) {
        AchievementCollection(web, earnedWithWild, wildEarned, stats.orEmpty(), failed) { attempt++ }
    }
}

@Composable
private fun AchievementCollection(
    web: Boolean,
    earned: Set<String>?,
    wildEarned: Boolean,
    stats: Map<String, ProfileAchievement>,
    failed: Boolean,
    retry: () -> Unit,
) {
    var selected by remember { mutableStateOf<Badge?>(null) }
    val summary = earned?.let { set -> "${Badge.entries.count { it.id in set }} of ${Badge.entries.size} earned" }
    val visibleBadges = when {
        earned != null -> Badge.entries
        wildEarned -> listOf(Badge.WildMode)
        else -> emptyList()
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (web) 16.dp else PhoneSectionSpacing)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.achievements_title), color = TransitComplementary, fontSize = if (web) 27.sp else 20.sp, fontWeight = FontWeight.Bold)
            if (!web && summary != null) Text(summary, color = TransitMain, fontSize = 12.sp)
        }
        if (web && summary != null) Text(summary, color = TransitMain, fontWeight = FontWeight.Bold)
        if (failed) {
            Text(stringResource(if (stats.isEmpty()) Res.string.achievements_load_failed else Res.string.achievements_refresh_failed), color = TransitComplementary)
            TextButton(onClick = retry) { Text(stringResource(Res.string.action_retry)) }
        } else if (earned == null) {
            Text(stringResource(Res.string.achievements_loading), color = TransitComplementary)
        }
        if (visibleBadges.isNotEmpty()) BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = if (web) 10.dp else PhoneSectionSpacing
            val minimum = if (web) 150.dp else 96.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
            val columns = ((maxWidth + gap) / (minimum + gap)).toInt().coerceIn(1, 3)
            Column(Modifier.widthIn(max = if (web) 599.dp else 520.dp),
                verticalArrangement = Arrangement.spacedBy(if (web) 14.dp else PhoneTightSpacing)) {
                for (badges in visibleBadges.chunked(columns)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (badge in badges) {
                            AchievementBadge(badge, badge.id in earned.orEmpty() || (wildEarned && badge == Badge.WildMode), web, selected == badge,
                                achievementDetail(stats[badge.id]),
                                onToggle = { selected = if (selected == badge) null else badge },
                                onDismiss = { selected = null }, modifier = Modifier.weight(1f))
                        }
                        repeat(columns - badges.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementBadge(
    badge: Badge, isEarned: Boolean, web: Boolean, expanded: Boolean,
    detail: String, onToggle: () -> Unit, onDismiss: () -> Unit, modifier: Modifier,
) {
    val disclosure = LocalWebBadgeDisclosure.current
    val previews = LocalAchievementPreviewQueue.current
    val trigger = remember { FocusRequester() }
    var labelBounds by remember { mutableStateOf(Rect.Zero) }
    val open = disclosure?.let { it.anchor?.id == badge.id } ?: expanded
    val style = if (web) Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFF1F5F3))
        else Modifier
    val textBadgeState = stringResource(if (isEarned) Res.string.badge_earned else Res.string.badge_locked)
    val toggleDetails = {
        if (disclosure == null) onToggle()
        else disclosure.anchor = if (open) null else WebBadgeAnchor(badge.id, labelBounds, detail, trigger)
    }
    val interaction = if (previews == null) {
        Modifier.clickable(role = Role.Button, onClick = toggleDetails)
    } else {
        Modifier.combinedClickable(
            role = Role.Button,
            onClick = toggleDetails,
            onDoubleClick = { previews.preview(badge) },
        )
    }
    Column(modifier.then(style).focusRequester(trigger).then(interaction)
        .semantics { stateDescription = textBadgeState }
        .padding(vertical = if (web) 8.dp else 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(if (isEarned) badge.active else badge.locked), null,
            Modifier.size(if (web) 87.dp else 56.dp))
        if (web) Spacer(Modifier.height(10.dp))
        else if (badge == Badge.WildMode) Spacer(Modifier.height(4.dp))
        Box(Modifier.onGloballyPositioned { labelBounds = it.boundsInWindow() }, contentAlignment = Alignment.Center) {
            Text(stringResource(badge.label),
                color = TransitComplementary,
                fontSize = if (web) 14.sp else 12.sp, lineHeight = 17.sp,
                fontWeight = if (web) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center)
            if (disclosure == null && expanded) DropdownMenu(expanded = true, onDismissRequest = onDismiss,
                containerColor = TransitWhite, shape = RoundedCornerShape(12.dp)) {
                Text(detail,
                    modifier = Modifier.width(252.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                    color = TransitComplementary, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
        if (web) Spacer(Modifier.height(17.dp))
    }
}
