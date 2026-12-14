/*
 * Main author(s): Artiom (96%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.achievementtracker.*
import com.example.rnd_transit_mtl.data.authentication.AccountSession
import com.example.rnd_transit_mtl.data.authentication.LocalAccountSession
import com.example.rnd_transit_mtl.data.trips.tryCloudAction
import com.example.rnd_transit_mtl.fetchAchievementStatistics
import com.example.rnd_transit_mtl.layout.PageTitle
import com.example.rnd_transit_mtl.navigation.AuthScreenKey
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.ui.theme.*
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

@Composable
internal fun WebStatisticsScreen(leaderboard: Boolean) {
    val session = LocalAccountSession.current
    val signedIn = session is AccountSession.SignedIn
    val navigator = LocalNavigator.current
    var attempt by remember { mutableIntStateOf(0) }
    var data by remember(session, attempt) { mutableStateOf<Statistics?>(null) }
    var failed by remember(session, attempt) { mutableStateOf(false) }
    LaunchedEffect(session, attempt) {
        if (signedIn) failed = !tryCloudAction {
            data = requireNotNull(readStatistics(fetchAchievementStatistics().toString()))
        }
    }
    Column(Modifier.fillMaxSize().background(TransitWhite)) {
        PageTitle(stringResource(if (leaderboard) Res.string.leaderboard else Res.string.personal_statistics), 1f, false)
        Column(
            Modifier.verticalScroll(rememberScrollState()).widthIn(max = 960.dp).fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                !signedIn && leaderboard -> {
                    Text(stringResource(Res.string.stats_guest))
                    Button(onClick = { navigator.navigate(AuthScreenKey()) }) {
                        Text(stringResource(Res.string.settings_sign_in))
                    }
                }
                failed -> {
                    Text(stringResource(Res.string.stats_retry))
                    OutlinedButton(onClick = { attempt++ }) { Text(stringResource(Res.string.action_retry)) }
                }
                signedIn && data == null -> CircularProgressIndicator()
                leaderboard -> RankingTable(requireNotNull(data).boards)
                else -> {
                    val progress = LocalTripsStore.current.state.value.guestAchievements
                    val units = LocalDistanceFormat.current
                    val totals = data
                    val trips = totals?.trips ?: progress?.receipts?.size ?: 0
                    val walked = if (signedIn) totals?.walked else progress?.walkingMeters ?: 0.0
                    val metres = totals?.metres ?: progress?.totalMeters ?: 0.0
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard(stringResource(Res.string.stats_completed), trips.toString())
                        MetricCard(stringResource(Res.string.stats_walked), walked?.let { units.distance(it / 1000, 2) } ?: "—")
                        MetricCard(stringResource(Res.string.stats_total), units.distance(metres / 1000, 2))
                    }
                    ProfileAchievements(web = true)
                }
            }
            if (signedIn && data != null) {
                OutlinedButton(onClick = { attempt++ }) { Text(stringResource(Res.string.stats_refresh)) }
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String) {
    Column(Modifier.width(210.dp).background(TransitMain, RoundedCornerShape(16.dp)).padding(18.dp)) {
        Text(label, color = TransitWhite)
        Text(value, color = TransitWhite, fontWeight = FontWeight.Bold, fontSize = 24.sp)
    }
}

private val Ranking.label get() = when (this) {
    Ranking.Walk -> Res.string.rank_walk
    Ranking.Bike -> Res.string.rank_bike
    Ranking.Total -> Res.string.rank_total
    Ranking.Train -> Res.string.rank_train
    Ranking.Metro -> Res.string.rank_metro
    Ranking.Bus -> Res.string.rank_bus
    Ranking.Time -> Res.string.rank_time
    Ranking.Trips -> Res.string.rank_trips
    Ranking.Badges -> Res.string.rank_badges
}

@Composable
internal fun RankingTable(boards: Map<String, List<Rider>>) {
    var category by rememberSaveable { mutableStateOf(Ranking.Walk.key) }
    val selected = Ranking.entries.first { it.key == category }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Ranking.entries.forEach { rank ->
            FilterChip(selected = selected == rank, onClick = { category = rank.key },
                label = { Text(stringResource(rank.label)) })
        }
    }
    Text(stringResource(Res.string.stats_source), style = MaterialTheme.typography.bodySmall)
    val riders = boards[category].orEmpty()
    if (riders.isEmpty()) Text(stringResource(Res.string.stats_empty))
    Column {
        riders.forEach { rider ->
            val name = when {
                rider.mine && rider.nickname != null -> stringResource(Res.string.stats_named_you, rider.nickname)
                rider.mine -> stringResource(Res.string.stats_you)
                else -> rider.nickname ?: stringResource(Res.string.stats_rider, rider.position)
            }
            val score = when (selected) {
                Ranking.Trips, Ranking.Badges, Ranking.Time -> selected.format(rider.score)
                else -> LocalDistanceFormat.current.distance(rider.score / 1000, 2)
            }
            Row(
                Modifier.fillMaxWidth().background(if (rider.mine) TransitMain else TransitWhite)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val color = if (rider.mine) TransitWhite else TransitComplementary
                Text("#${rider.place}", color = color, modifier = Modifier.widthIn(min = 44.dp))
                Text(name, color = color, modifier = Modifier.weight(1f))
                Text(score, color = color, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider()
        }
    }
}
