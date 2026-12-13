package com.example.achievementtracker

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.achievementtracker.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToLong

private val screenSlide = tween<IntOffset>(durationMillis = 480, easing = FastOutSlowInEasing)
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
    val refresh = { launch(TransitAction.ShareStatistics) }
    MaterialTheme(
        colorScheme = darkColorScheme(primary = lime, onPrimary = teal, background = teal,
            surface = teal, onSurface = white),
        typography = Typography(fontFamily = font)
    ) {
        Surface(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 460.dp).fillMaxSize().padding(horizontal = 16.dp)) {
                    val personalScroll = rememberScrollState()
                    val pager = rememberPagerState(initialPage = Ranking.entries.size * 500) { Ranking.entries.size * 1000 }
                    val screens = rememberSaveableStateHolder()
                    AnimatedContent(
                        targetState = global,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        transitionSpec = {
                            val direction = if (targetState) SlideDirection.Left else SlideDirection.Right
                            slideIntoContainer(direction, screenSlide) togetherWith
                                slideOutOfContainer(direction, screenSlide)
                        },
                        label = "Launcher tabs",
                    ) { showLeaderboard ->
                        screens.SaveableStateProvider(showLeaderboard) {
                            Column(Modifier.fillMaxSize()) {
                                Row(Modifier.fillMaxWidth().heightIn(min = 66.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { launch(TransitAction.OpenApp) }) {
                                        Image(painterResource(Res.drawable.rnd_logo_on_blue),
                                            "Open RND Transit", Modifier.size(46.dp))
                                    }
                                    Text(if (showLeaderboard) "leaderboard" else "personal statistics", Modifier.weight(1f).padding(start = 8.dp),
                                        fontSize = if (showLeaderboard) 24.sp else 20.sp, fontWeight = bold)
                                    IconButton(onClick = refresh, modifier = Modifier.semantics { contentDescription = "Refresh from RND Transit" }) {
                                        Icon(painterResource(Res.drawable.refresh), null, tint = white)
                                    }
                                }
                                if (showLeaderboard) {
                                    val ranking = Ranking.entries[pager.settledPage % Ranking.entries.size]
                                    IconWheel(pager, ranking)
                                    Text("Trip rankings use self-reported history.",
                                        Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                        color = white, fontSize = 14.sp, textAlign = TextAlign.Center)
                                    key(ranking) { Leaderboard(stats, ranking) }
                                } else {
                                    Column(Modifier.verticalScroll(personalScroll).padding(vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)) { Personal(stats) }
                                }
                            }
                        }
                    }
                    if (message.isNotBlank()) Text(message, fontSize = 13.sp)
                    if (stats == null) {
                        Button(onClick = refresh, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("Load statistics", fontWeight = bold)
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("personal statistics", "leaderboard").forEachIndexed { index, title ->
                            val selected = global == (index == 1)
                            val ink = if (selected) teal else white
                            Row(Modifier.weight(if (index == 0) 1.12f else .88f).heightIn(min = 50.dp).clip(CircleShape)
                                .background(if (selected) lime else Color.Transparent)
                                .selectable(selected, role = Role.Tab) { global = index == 1 }.padding(horizontal = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(painterResource(if (index == 0) Res.drawable.ic_account_circle else Res.drawable.mode_groups),
                                    null, Modifier.size(21.dp), tint = ink)
                                Text(title, color = ink, fontWeight = bold, fontSize = 12.sp, lineHeight = 16.sp,
                                    textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun kilometres(value: Double?) = value?.let { "${(it / 100).roundToLong() / 10.0} km" } ?: "—"

@Composable
private fun Personal(stats: Statistics?) {
    Row(Modifier.fillMaxWidth().background(lime, RoundedCornerShape(22.dp)).padding(6.dp, 20.dp)) {
        listOf("trips" to (stats?.trips?.toString() ?: "—"), "walked" to kilometres(stats?.walked),
            "travelled" to kilometres(stats?.metres)).forEach { (label, value) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(value, color = teal, fontSize = 18.sp, fontWeight = bold, textAlign = TextAlign.Center)
                Text(label, color = teal, fontSize = 14.sp)
            }
        }
    }
    val earned = stats?.badges.orEmpty()
    val count = badges.count { it.id in earned }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("achievements", Modifier.weight(1f), fontWeight = bold, fontSize = 20.sp)
        if (stats != null) Text("$count of ${badges.size} earned", color = lime, fontWeight = bold, fontSize = 14.sp)
    }
    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color(0xFF48666B))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(count.toFloat() / badges.size).background(lime, CircleShape))
    }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val featured = badges.find { it.id == chosen } ?: badges.lastOrNull { it.id in earned } ?: badges.first()
    Row(Modifier.fillMaxWidth().background(white, RoundedCornerShape(24.dp)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        BadgeImage(featured, earned, 92)
        Column {
            Text(when {
                stats == null -> "Load statistics to see your badges"
                featured.id in earned -> "featured achievement"
                else -> "locked achievement"
            }, color = blue, fontWeight = bold, fontSize = 13.sp)
            Text(featured.label, fontWeight = bold, fontSize = 22.sp, color = teal)
        }
    }
    badges.filterNot { it == featured }.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { badge ->
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(20.dp)).background(white)
                    .clickable { chosen = badge.id }.padding(4.dp, 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    BadgeImage(badge, earned, 74)
                    Text(badge.label, fontWeight = bold, fontSize = 13.sp, lineHeight = 17.sp,
                        color = teal, textAlign = TextAlign.Center, minLines = 2)
                }
            }
        }
    }
}

@Composable
private fun BadgeImage(badge: Badge, earned: Set<String>, size: Int) {
    val active = badge.id in earned
    Image(painterResource(if (active) badge.active else badge.locked),
        if (active) "Earned" else "Locked", Modifier.size(size.dp))
}

private val Ranking.icon get() = when (this) {
    Ranking.Walk -> Res.drawable.mode_walk
    Ranking.Bike -> Res.drawable.mode_bike
    Ranking.Total -> Res.drawable.mode_compass
    Ranking.Train -> Res.drawable.mode_train
    Ranking.Metro -> Res.drawable.mode_metro
    Ranking.Bus -> Res.drawable.mode_bus
    Ranking.Time -> Res.drawable.mode_history
    Ranking.Trips -> Res.drawable.mode_flag
    Ranking.Badges -> Res.drawable.mode_star
}

@Composable
private fun IconWheel(pager: PagerState, ranking: Ranking) {
    val scope = rememberCoroutineScope()
    fun go(page: Int, afterTouch: Boolean = false) {
        scope.launch {
            if (afterTouch) withFrameNanos { }
            pager.animateScrollToPage(page.coerceIn(0, pager.pageCount - 1), animationSpec = wheelTap)
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PageArrow(false) { go(pager.currentPage - 1) }
        BoxWithConstraints(Modifier.weight(1f)) {
            val slot = maxWidth / 5
            val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
            val wheel = Modifier.fillMaxWidth().height(84.dp).pointerInput(pager, direction) {
                awaitEachGesture {
                    // Capture the icon under the finger before the pager can stop a fling
                    // or move the page away from the original touch point.
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val touch = direction * (down.position.x - size.width / 2f) / pager.layoutInfo.pageSize.coerceAtLeast(1)
                    val target = pager.currentPage + wheelTapOffset(touch, pager.currentPageOffsetFraction)
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.singleOrNull() ?: break
                        if (change.id != down.id || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                        if (!change.pressed) {
                            change.consume()
                            // Let the pager release its drag before starting the selected animation.
                            go(target, afterTouch = true)
                            break
                        }
                    }
                }
            }
            HorizontalPager(pager, wheel, pageSize = PageSize.Fixed(slot),
                flingBehavior = PagerDefaults.flingBehavior(state = pager, snapAnimationSpec = wheelSnap),
                snapPosition = SnapPosition.Center) { page ->
                val item = Ranking.entries[page % Ranking.entries.size]
                Box(Modifier.fillMaxSize().selectable(page == pager.currentPage, role = Role.Tab) { go(page) },
                    contentAlignment = Alignment.Center) {
                    // Read the fractional offset during drawing so each frame skips layout.
                    Box(Modifier.size(slot).graphicsLayer {
                        val offset = pager.getOffsetDistanceInPages(page)
                        scaleX = wheelScale(offset)
                        scaleY = scaleX
                        translationX = size.width * wheelShift(offset)
                    }.drawBehind {
                        val weight = selectionWeight(pager.getOffsetDistanceInPages(page))
                        drawCircle(lerp(white, lime, weight))
                    }, contentAlignment = Alignment.Center) {
                        Icon(painterResource(item.icon), item.title, Modifier.fillMaxSize(.54f), tint = teal)
                    }
                }
            }
        }
        PageArrow(true) { go(pager.currentPage + 1) }
    }
    Text(ranking.title, Modifier.fillMaxWidth().padding(bottom = 10.dp), color = white,
        fontSize = 20.sp, fontWeight = bold, textAlign = TextAlign.Center)
}

@Composable
private fun PageArrow(next: Boolean, onClick: () -> Unit) {
    IconButton(onClick, Modifier.semantics { contentDescription = if (next) "Next ranking" else "Previous ranking" }) {
        Icon(painterResource(Res.drawable.chevron), null, Modifier.rotate(if (next) 0f else 180f), tint = white)
    }
}

@Composable
private fun Leaderboard(stats: Statistics?, ranking: Ranking) {
    val rows = stats?.boards?.get(ranking.key)
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (stats?.guest == true) {
            Text("Guests can view rankings. Sign in to RND Transit to appear on the leaderboard.",
                Modifier.fillMaxWidth().background(Color(0xFF375962), RoundedCornerShape(16.dp)).padding(12.dp),
                color = white, fontSize = 14.sp, lineHeight = 20.sp)
        }
        when {
            stats == null -> Text("Tap Load statistics, then Return achievements to load rankings.")
            rows == null -> Text("Rankings are unavailable. Tap refresh to try again.")
            rows.isEmpty() -> Text("No riders have recorded a score in this category yet.")
            else -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.Bottom) {
                    for (index in listOf(1, 0, 2)) {
                        val rider = rows.getOrNull(index) ?: continue
                        val background = when {
                            rider.mine -> lime
                            rider.place == 1 -> Color(0xFFFFBA00)
                            else -> white
                        }
                        Column(Modifier.weight(1f, fill = false).widthIn(max = 135.dp).fillMaxWidth()
                            .heightIn(min = listOf(172, 144, 124)[index].dp)
                            .background(background, RoundedCornerShape(22.dp)).padding(4.dp, 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text("#${rider.place}", fontSize = if (index == 0) 36.sp else 24.sp, fontWeight = bold, color = teal)
                            Text(rider.label, color = teal, fontWeight = bold, fontSize = 14.sp,
                                lineHeight = 18.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            val unit = if (ranking == Ranking.Time) "" else " ${ranking.unit}"
                            Text(ranking.format(rider.score) + unit, color = teal, fontSize = 13.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
                if (rows.size > 3) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        Text("rank", Modifier.width(48.dp), fontSize = 12.sp)
                        Text("rider", Modifier.weight(1f), fontSize = 12.sp)
                        Text(ranking.unit, fontSize = 12.sp)
                    }
                    rows.drop(3).forEach { rider ->
                        val ink = if (rider.mine) teal else white
                        Row(Modifier.fillMaxWidth().background(if (rider.mine) lime else Color(0xFF375962),
                            RoundedCornerShape(16.dp)).padding(16.dp, 13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(rider.place.toString(), Modifier.widthIn(min = 48.dp), fontWeight = bold, color = ink)
                            Text(rider.label, Modifier.weight(1f).padding(end = 8.dp), color = ink,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(ranking.format(rider.score), fontWeight = bold, color = ink)
                        }
                    }
                }
            }
        }
        Text("Swipe the selector to change rankings", Modifier.fillMaxWidth().padding(vertical = 8.dp),
            fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

internal enum class TransitAction { OpenApp, ShareStatistics }

@Composable
internal expect fun rememberExternalAppLauncher(onResult: (String) -> Unit): (TransitAction) -> Unit
