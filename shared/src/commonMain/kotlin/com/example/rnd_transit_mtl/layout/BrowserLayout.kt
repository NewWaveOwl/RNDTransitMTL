package com.example.rnd_transit_mtl.layout

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.View.compass.LocalCompassControlsVisible
import com.example.rnd_transit_mtl.View.compass.LocalSetCompassControlsVisible
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.ui.global_ui_ellements.debug.rememberDebugLogoClick
import com.example.rnd_transit_mtl.ui.theme.*
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

// Browser capabilities remain available when a phone uses the shared mobile layout.
internal val LocalBrowserPlatform = staticCompositionLocalOf { false }
val LocalBrowserLayout = staticCompositionLocalOf { false }

class BrowserPlannerActions {
    var compassSetupRequested by mutableStateOf(false)
    var mapRequest by mutableStateOf(0)
    var revealedTripIds by mutableStateOf<Set<String>>(emptySet())
}

val LocalBrowserPlannerActions = staticCompositionLocalOf { BrowserPlannerActions() }

@Composable
internal fun BrandedGo(label: String, enabled: Boolean, onClick: () -> Unit) {
    val focus = LocalFocusManager.current
    Row(
        Modifier.alpha(if (enabled) 1f else 0.45f).semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button) { focus.clearFocus(); onClick() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(80.dp, 48.dp)
            .background(Brush.horizontalGradient(0.264423f to TransitMain, 1f to TransitSelected), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center) {
            Text("GO", color = TransitWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun BrowserLayout(content: @Composable () -> Unit) {
    val navigator = LocalNavigator.current
    val navigation = LocalTripNavigation.current
    val store = LocalTripsStore.current
    val focus = LocalFocusManager.current
    val actions = remember { BrowserPlannerActions() }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val isCompass = navigator.current == CompassScreenKey
    var compassControlsVisible by remember(isCompass) { mutableStateOf(false) }

    fun map() {
        actions.compassSetupRequested = false
        actions.mapRequest++
        navigation.returnToPlanner(preserveReviewDraft = true)
    }

    CompositionLocalProvider(
        LocalBrowserPlannerActions provides actions,
        LocalContentColor provides TransitComplementary,
        LocalCompassControlsVisible provides compassControlsVisible,
        LocalSetCompassControlsVisible provides if (isCompass) {
            { visible: Boolean -> compassControlsVisible = visible }
        } else null,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().background(TransitWhite)) {
            val overlayDrawer = maxWidth < 1000.dp
            val showRail = maxWidth >= 540.dp
            val showLogo = maxWidth >= 600.dp
            val compactHeader = maxWidth < 700.dp
            val smallHeader = maxWidth < 540.dp
            val modeWidth = when {
                maxWidth < 360.dp -> 74.dp
                smallHeader -> 88.dp
                compactHeader -> 104.dp
                else -> 136.dp
            }
            val headerHeight = if (smallHeader) 60.dp else 72.dp
            val drawerWidth = 248.dp.coerceAtMost(maxWidth)

            val entries = buildList {
                // The first value identifies the entry; only the label is translated.
                add(Triple("Map", Res.string.nav_map, Res.drawable.web_vector_map))
                if (store.activeTrip != null) add(Triple("Current trip", Res.string.title_current_trip, Res.drawable.web_vector_flag))
                add(Triple("Trip History", Res.string.title_trip_history, Res.drawable.web_vector_history))
                add(Triple("Statistics", Res.string.personal_statistics, Res.drawable.web_vector_statistics))
                add(Triple("Leaderboard", Res.string.leaderboard, Res.drawable.web_vector_leaderboard))
                add(Triple("Settings", Res.string.settings_title, Res.drawable.web_vector_settings))
            }
            val menuLabel = stringResource(Res.string.nav_menu)
            val expandedLabel = stringResource(Res.string.nav_expanded)
            val collapsedLabel = stringResource(Res.string.nav_collapsed)
            val closeMenuLabel = stringResource(Res.string.nav_close_menu)
            val onLogoClick = rememberDebugLogoClick(resetKey = navigator.current)
            val drawer: @Composable (Boolean) -> Unit = { showLabels ->
                Column(
                    Modifier.width(if (showLabels) drawerWidth else 72.dp).fillMaxHeight().background(TransitWhite)
                        .verticalScroll(rememberScrollState()).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (showLabels && !showLogo) {
                        Image(
                            painterResource(Res.drawable.web_vector_brand),
                            stringResource(Res.string.nav_rnd_transit_logo),
                            Modifier.size(48.dp).clickable(role = Role.Button, onClick = onLogoClick),
                        )
                    }
                    entries.forEach { (id, labelText, icon) ->
                        val label = stringResource(labelText)
                        val selected = when (id) {
                            "Map" -> navigator.current == MainScreenKey
                            "Current trip" -> navigator.current is CurrentTripScreenKey
                            "Trip History" -> navigator.current == HistoryScreenKey
                            "Statistics" -> navigator.current == PersonalStatisticsKey
                            "Leaderboard" -> navigator.current == LeaderboardKey
                            else -> navigator.current == SettingsScreenKey
                        }
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .background(if (selected) Color(0xFFDBEEF7) else TransitWhite, RoundedCornerShape(13.dp))
                                .clickable(role = Role.Button) {
                                    focus.clearFocus()
                                    if (overlayDrawer) expanded = false
                                    actions.compassSetupRequested = false
                                    when (id) {
                                        "Map" -> map()
                                        "Current trip" -> store.activeTrip?.let { navigation.openCurrentTrip(it, preserveReviewDraft = true) }
                                        "Trip History" -> navigation.openSection(HistoryScreenKey, preserveReviewDraft = true)
                                        "Statistics" -> navigation.openSection(PersonalStatisticsKey, preserveReviewDraft = true)
                                        "Leaderboard" -> navigation.openSection(LeaderboardKey, preserveReviewDraft = true)
                                        else -> navigation.openSection(SettingsScreenKey, preserveReviewDraft = true)
                                    }
                                }
                                .semantics { contentDescription = label; this.selected = selected },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(painterResource(icon), null, Modifier.padding(12.dp).size(24.dp), tint = TransitComplementary)
                            if (showLabels) Text(label)
                        }
                    }
                }
            }

            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(headerHeight).background(TransitMain)) {
                    Row(
                        Modifier.align(Alignment.CenterStart).padding(start = if (smallHeader) 2.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IconButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier.size(if (smallHeader) 40.dp else 48.dp).semantics {
                                contentDescription = menuLabel
                                stateDescription = if (expanded) expandedLabel else collapsedLabel
                            },
                        ) { Image(painterResource(Res.drawable.web_vector_menu), null, Modifier.size(24.dp)) }
                        if (showLogo) {
                            Image(
                                painterResource(Res.drawable.web_vector_brand),
                                stringResource(Res.string.nav_rnd_transit_logo),
                                Modifier.size(60.dp).clickable(role = Role.Button, onClick = onLogoClick),
                            )
                        }
                        if (!overlayDrawer) Text("RND Transit", color = TransitWhite, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (smallHeader) 4.dp else 12.dp),
                    ) {
                        val modeModifier = Modifier.width(modeWidth).height(46.dp)
                        val modeColors = ButtonDefaults.buttonColors(containerColor = Color(0xFF005F91))
                        val modePadding = PaddingValues(horizontal = if (compactHeader) 4.dp else 16.dp)
                        Button(
                            modifier = modeModifier, colors = modeColors, contentPadding = modePadding,
                            onClick = {
                                focus.clearFocus()
                                if (overlayDrawer) expanded = false
                                if (navigator.current == MainScreenKey && store.activeTrip == null && store.pendingReviewTripId == null) {
                                    actions.compassSetupRequested = true
                                } else {
                                    if (navigator.current is TripReviewScreenKey) navigator.removeWhere { it == CompassScreenKey }
                                    navigator.open(CompassScreenKey)
                                }
                            },
                        ) { Text(stringResource(Res.string.title_compass), fontSize = if (smallHeader) 14.sp else LocalTextStyle.current.fontSize, maxLines = 1) }
                        Button(
                            modifier = modeModifier, colors = modeColors, contentPadding = modePadding,
                            onClick = {
                                focus.clearFocus()
                                if (overlayDrawer) expanded = false
                                actions.compassSetupRequested = false
                                navigator.open(SharedScreenKey)
                            },
                        ) { Text(stringResource(Res.string.title_shared), fontSize = if (smallHeader) 14.sp else LocalTextStyle.current.fontSize, maxLines = 1) }
                    }
                    IconButton(
                        onClick = {
                            focus.clearFocus()
                            if (overlayDrawer) expanded = false
                            actions.compassSetupRequested = false
                            navigation.openSection(ProfileScreenKey, preserveReviewDraft = true)
                        },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = if (smallHeader) 6.dp else 24.dp)
                            .size(48.dp).background(TransitWhite, RoundedCornerShape(24.dp)),
                    ) {
                        Icon(painterResource(Res.drawable.web_vector_profile), stringResource(Res.string.title_profile),
                            Modifier.size(if (smallHeader) 24.dp else 32.dp), tint = TransitComplementary)
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    val drawerOverContent = overlayDrawer && expanded
                    Row(Modifier.fillMaxSize().then(if (drawerOverContent) Modifier.semantics { hideFromAccessibility() } else Modifier)) {
                        if (showRail) drawer(expanded && !overlayDrawer)
                        Box(Modifier.weight(1f).fillMaxHeight()) { content() }
                    }
                    if (drawerOverContent) {
                        Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.32f))
                            .clickable { expanded = false }.semantics { contentDescription = closeMenuLabel })
                        drawer(true)
                    }
                }
            }
        }
    }
}

@Composable
internal fun WebEmptyTripContent(onOpenMap: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(Res.string.title_current_trip), fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold)
        Text(stringResource(Res.string.nav_no_trip_started))
        Button(onClick = onOpenMap) { Text(stringResource(Res.string.nav_open_map)) }
    }
}

@Composable
internal fun WebSharedContent() {
    val navigation = LocalTripNavigation.current
    Column(Modifier.fillMaxSize().background(Color.White).verticalScroll(rememberScrollState())) {
        Column(
            Modifier.fillMaxWidth().background(TransitComplementary).padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(painterResource(Res.drawable.web_vector_groups), null, Modifier.size(40.dp))
            Text(stringResource(Res.string.shared_explore_together), fontSize = 40.sp, lineHeight = 46.sp, color = TransitWhite, fontWeight = FontWeight.Bold)
            Text(stringResource(Res.string.shared_explore_together_body), color = TransitWhite)
            OutlinedButton(
                onClick = { navigation.returnToPlanner(preserveReviewDraft = true) },
                colors = ButtonDefaults.outlinedButtonColors(containerColor = TransitWhite, contentColor = TransitComplementary),
            ) { Text(stringResource(Res.string.shared_set_choices)) }
        }
        Column(
            Modifier.fillMaxWidth().background(TransitSelected).padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(Res.string.shared_choices), fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(Res.string.shared_choices_body))
        }
        Column(Modifier.fillMaxWidth().padding(26.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.shared_group_access), fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(Res.string.shared_group_access_body))
            Button(onClick = { navigation.openSection(ProfileScreenKey, preserveReviewDraft = true) }) { Text(stringResource(Res.string.shared_open_profile)) }
        }
    }
}
