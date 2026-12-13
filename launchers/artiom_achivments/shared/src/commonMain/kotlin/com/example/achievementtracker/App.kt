package com.example.achievementtracker

import androidx.compose.foundation.Image
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.achievementtracker.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToLong

private val blue = Color(0xFF0076B3)
private val teal = Color(0xFF28454C)
private val white = Color(0xFFF8F8F8)
private val lime = Color(0xFF98CA45)
private val bold = FontWeight.Bold

private data class Badge(val id: String, val label: String, val active: DrawableResource, val locked: DrawableResource)
private val badges = listOf(
    Badge("first_trip", "First trip", Res.drawable.first_trip_earned, Res.drawable.first_trip_locked),
    Badge("first_km", "First kilometre", Res.drawable.first_km_earned, Res.drawable.first_km_locked),
    Badge("hundred_km", "100 kilometres", Res.drawable.hundred_km_earned, Res.drawable.hundred_km_locked),
    Badge("group", "First group trip", Res.drawable.group_earned, Res.drawable.group_locked),
    Badge("ten_trips", "10 trips", Res.drawable.ten_trips_earned, Res.drawable.ten_trips_locked),
    Badge("night", "Night trip", Res.drawable.night_earned, Res.drawable.night_locked),
    Badge("first_wild_mode", "First Wild Mode trip", Res.drawable.wild_mode_earned, Res.drawable.wild_mode_locked),
)

@Composable
fun App() {
    val font = FontFamily(Font(Res.font.line_seed_jp_regular), Font(Res.font.line_seed_jp_bold, bold))
    var global by rememberSaveable { mutableStateOf(false) }
    var raw by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    val stats = remember(raw) { readStatistics(raw) }
    val launch = rememberExternalAppLauncher { result ->
        if (readStatistics(result) != null) {
            raw = result
            message = ""
        } else {
            message = if (result.startsWith("{") || '|' in result) "Couldn’t read statistics." else result
        }
    }
    MaterialTheme(
        colorScheme = lightColorScheme(primary = blue, onPrimary = white, background = white,
            surface = white, onSurface = teal, secondary = teal),
        typography = Typography(fontFamily = font)
    ) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().background(blue).padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(painterResource(Res.drawable.rnd_logo_on_blue), null, Modifier.size(44.dp))
                    Column {
                        Text("RND TRANSIT", color = white, fontWeight = bold, fontSize = 18.sp)
                        Text("Achievement tracker", color = white, fontSize = 13.sp)
                    }
                }
                val personalScroll = rememberScrollState()
                val pager = rememberPagerState(initialPage = Ranking.entries.size * 500) { Ranking.entries.size * 1000 }
                val panel = Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth()
                if (global) {
                    Column(panel.padding(horizontal = 20.dp)) {
                        Text("leaderboard", Modifier.padding(vertical = 16.dp), fontSize = 25.sp, fontWeight = bold)
                        val scope = rememberCoroutineScope()
                        Row(Modifier.fillMaxWidth().background(teal, RoundedCornerShape(20.dp)),
                            verticalAlignment = Alignment.CenterVertically) {
                            fun step(delta: Int) {
                                scope.launch { pager.animateScrollToPage(pager.currentPage + delta) }
                            }
                            PageArrow(false) { step(-1) }
                            HorizontalPager(pager, Modifier.weight(1f)) { page ->
                                val index = page % Ranking.entries.size
                                Column(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(Ranking.entries[index].title, color = white, fontWeight = bold)
                                    Text("${index + 1} of ${Ranking.entries.size}", color = lime, fontSize = 12.sp)
                                }
                            }
                            PageArrow(true) { step(1) }
                        }
                        val ranking = Ranking.entries[pager.currentPage % Ranking.entries.size]
                        key(ranking) { Leaderboard(stats, ranking) }
                    }
                } else {
                    Column(panel.verticalScroll(personalScroll).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("personal statistics", fontSize = 25.sp, fontWeight = bold)
                        if (stats == null) Text("Open RND Transit and tap Return achievements to load your statistics.")
                        Personal(stats)
                    }
                }
                if (message.isNotBlank()) Text(message, Modifier.padding(horizontal = 20.dp), fontSize = 13.sp)
                Button(onClick = { launch("rndtransit://achievements/history?sendResult=true") },
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(16.dp, 8.dp).heightIn(min = 48.dp)) {
                    Text(if (stats == null) "Open RND Transit" else "Refresh from RND Transit", fontWeight = bold)
                }
                NavigationBar(containerColor = blue, windowInsets = WindowInsets(0)) {
                    listOf("personal statistics", "leaderboard").forEachIndexed { index, title ->
                        val selected = global == (index == 1)
                        NavigationBarItem(selected, onClick = { global = index == 1 },
                            icon = {
                                Icon(painterResource(if (index == 0) Res.drawable.ic_account_circle else Res.drawable.rnd_nav_groups),
                                    null, Modifier.size(24.dp))
                            }, label = { Text(title, fontWeight = if (selected) bold else FontWeight.Normal) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = teal, indicatorColor = lime,
                                selectedTextColor = white, unselectedIconColor = white, unselectedTextColor = white))
                    }
                }
            }
        }
    }
}

private fun kilometres(value: Double?) = value?.let { "${(it / 100).roundToLong() / 10.0} km" } ?: "—"

@Composable
private fun Personal(stats: Statistics?) {
    Row(Modifier.fillMaxWidth().background(teal, RoundedCornerShape(20.dp)).padding(12.dp, 18.dp)) {
        listOf("Trips" to (stats?.trips?.toString() ?: "—"), "Walked" to kilometres(stats?.walked),
            "Travelled" to kilometres(stats?.metres)).forEach { (label, value) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(value, color = white, fontWeight = bold, textAlign = TextAlign.Center)
                Text(label, color = white, fontSize = 12.sp)
            }
        }
    }
    val count = badges.count { it.id in stats?.badges.orEmpty() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Achievements", Modifier.weight(1f), fontWeight = bold, fontSize = 19.sp)
        if (stats != null) Text("$count of ${badges.size} earned", color = blue, fontSize = 14.sp)
    }
    LinearProgressIndicator(progress = { count.toFloat() / badges.size }, modifier = Modifier.fillMaxWidth(),
        color = lime, trackColor = Color(0xFFE1E7E8))
    badges.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            row.forEach { badge ->
                val earned = badge.id in stats?.badges.orEmpty()
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painterResource(if (earned) badge.active else badge.locked),
                        if (stats == null) null else if (earned) "Earned" else "Locked", Modifier.size(72.dp))
                    Text(badge.label, fontWeight = bold, fontSize = 13.sp, lineHeight = 17.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun PageArrow(next: Boolean, onClick: () -> Unit) {
    IconButton(onClick, Modifier.semantics {
        contentDescription = if (next) "Next ranking" else "Previous ranking"
    }) {
        Text(if (next) "›" else "‹", color = white, fontSize = 28.sp)
    }
}

@Composable
private fun Leaderboard(stats: Statistics?, ranking: Ranking) {
    Row(Modifier.fillMaxWidth().padding(16.dp, 12.dp)) {
        Text("rank", fontSize = 13.sp)
        Text("rider", Modifier.weight(1f).padding(horizontal = 12.dp), fontSize = 13.sp)
        Text(ranking.unit, fontSize = 13.sp)
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val rows = stats?.boards?.get(ranking.key)
        when {
            stats == null -> Text("Open RND Transit and tap Return achievements to load rankings.")
            rows == null -> Text("Rankings are unavailable. Refresh to try again.")
            rows.isEmpty() -> Text("No riders have recorded a score in this category yet.")
            else -> rows.forEach { rider ->
                val background = when {
                    rider.mine -> Color(0xFFE4F2CE)
                    rider.place == 1 -> Color(0xFFFFE8AB)
                    else -> Color(0xFFE8EFF1)
                }
                Row(Modifier.fillMaxWidth().background(background, RoundedCornerShape(16.dp)).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("#${rider.place}", fontWeight = bold, color = teal)
                    Text(if (rider.mine) "You" else "Rider ${rider.position}", Modifier.weight(1f).padding(horizontal = 12.dp))
                    Text(ranking.format(rider.score), fontWeight = bold)
                }
            }
        }
        Text("Top 20 riders • Swipe the header to change rankings", fontSize = 13.sp, color = teal)
    }
}

@Composable
expect fun rememberExternalAppLauncher(onResult: (String) -> Unit): (String) -> Unit
