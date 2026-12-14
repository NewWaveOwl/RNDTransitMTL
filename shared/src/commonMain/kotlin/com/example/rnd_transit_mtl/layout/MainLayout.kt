/*
 * Main author(s): Artiom (92%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: mockup-based UI (#79) and AI level-up (live group trips #122), ~7% of the lines
 */

package com.example.rnd_transit_mtl.layout

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.rnd_transit_mtl.View.compass.LocalCompassControlsVisible
import com.example.rnd_transit_mtl.View.compass.LocalSetCompassControlsVisible
import com.example.rnd_transit_mtl.model.ids.TripId
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.ui.theme.TransitWhite

internal val LocalNavigationBarPadding = staticCompositionLocalOf<PaddingValues?> { null }
internal val LocalPhoneScrollTopPadding = staticCompositionLocalOf { 0.dp }

internal class PhoneDirectionsLayout(val tripId: TripId) {
    var height by mutableStateOf(0.dp)
}

internal val LocalPhoneDirectionsLayout = staticCompositionLocalOf<PhoneDirectionsLayout?> { null }

/**
 * Places shared navigation around the current destination.
 *
 * @param selectedTab Optional main-view selection supplied by future
 * Compass or Together navigation.
 * @param onOpenCompass Working Compass navigation callback, or null
 * while that feature is unavailable.
 * @param onOpenTogether Together navigation callback; null opens the
 * Together screen.
 * @param showTopBar Whether to show shared header navigation; false at the initial account gate.
 * @param contentHandlesBarPadding Whether Router applies the shared bar insets per destination.
 * @param content Destination content.
 */
@Composable
fun MainLayout(
    selectedTab: MainViewTab? = null,
    onOpenCompass: (() -> Unit)? = null,
    onOpenTogether: (() -> Unit)? = null,
    showTopBar: Boolean = true,
    contentHandlesBarPadding: Boolean = false,
    content: @Composable () -> Unit
) {
    if (LocalBrowserLayout.current && showTopBar) { BrowserLayout(content); return }
    val navigator = LocalNavigator.current
    val navigation = LocalTripNavigation.current
    val tripsStore = LocalTripsStore.current
    val tripsState by tripsStore.state
    val currentKey = navigator.current
    val activeTripId = tripsState.activeTrip?.trip?.id
    val directionsLayout = remember(activeTripId, showTopBar, contentHandlesBarPadding) {
        if (showTopBar && contentHandlesBarPadding) activeTripId?.let(::PhoneDirectionsLayout) else null
    }
    val directionsHeight: Dp =
        directionsLayout?.takeIf { it.tripId == (currentKey as? CurrentTripScreenKey)?.trip?.id }?.height ?: 0.dp

    val isCompass = currentKey == CompassScreenKey
    var controlsVisible by remember(currentKey) { mutableStateOf(false) }
    val openCompass = onOpenCompass ?: { navigator.open(CompassScreenKey) }
    val openTogether = onOpenTogether ?: { navigator.open(TogetherScreenKey) }
    val plannerNavigation = remember { PlannerNavigation() }
    val onMain = currentKey == MainScreenKey
    val plannerOrigin = if (onMain) plannerNavigation.origin?.invoke() else null
    var navigationExpanded by remember(currentKey) { mutableStateOf(false) }

    val displayedTab = selectedTab ?: when (currentKey) {
        CompassScreenKey -> MainViewTab.Compass
        TogetherScreenKey -> MainViewTab.Together
        MainScreenKey -> MainViewTab.Map
        is CurrentTripScreenKey -> MainViewTab.Map
        else -> null
    }
    var bottomBarHeight by remember { mutableStateOf(BottomBarMinimumHeight) }
    val density = LocalDensity.current
    val safeBottom = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()

    val enabledTabs = buildSet {
        add(MainViewTab.Map)
        add(MainViewTab.Compass)
        add(MainViewTab.Together)
    }

    Box(Modifier.fillMaxSize().clipToBounds()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = TransitWhite,
            // Top and bottom bars handle their respective system insets.
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (showTopBar && (!isCompass || contentHandlesBarPadding)) {
                    Spacer(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                        .height(PhonePageNavigationClearance))
                }
            },
            bottomBar = {
                SharedBottomBar(
                    selectedTab = displayedTab,
                    enabledTabs = enabledTabs,
                    modifier = Modifier.zIndex(1f).onSizeChanged {
                        bottomBarHeight = with(density) { it.height.toDp() }
                    },
                    onSelect = { tab ->
                        if (navigator.current == currentKey) {
                            when (tab) {
                                MainViewTab.Map -> {
                                    // Keep an already displayed map unchanged.
                                    if (displayedTab != MainViewTab.Map) {
                                        val activeTrip =
                                            tripsState.activeTrip?.trip
                                        val completedId =
                                            tripsState.pendingReviewTripId

                                        when {
                                            activeTrip != null ->
                                                navigation.openCurrentTrip(
                                                    activeTrip
                                                )

                                            completedId != null ->
                                                navigation.openCompletedTrip(
                                                    completedId
                                                )

                                            else ->
                                                navigation.returnToPlanner()
                                        }
                                    }
                                }

                                MainViewTab.Compass -> {
                                    if (!isCompass) openCompass()
                                }

                                MainViewTab.Together ->
                                    openTogether()
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            val contentInsets = if (contentHandlesBarPadding) {
                Modifier
            } else {
                Modifier.padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            if (showTopBar) WindowInsetsSides.Horizontal
                            else WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    )
            }
            Box(Modifier.fillMaxSize().then(contentInsets)) {
                CompositionLocalProvider(
                    LocalNavigationBarPadding provides innerPadding.takeIf { contentHandlesBarPadding },
                    LocalPhoneDirectionsLayout provides directionsLayout,
                    LocalPlannerNavigation provides plannerNavigation.takeIf { showTopBar },
                    LocalCompassControlsVisible provides controlsVisible,
                    LocalSetCompassControlsVisible provides if (isCompass) {
                        { visible: Boolean -> controlsVisible = visible }
                    } else null,
                ) { content() }
            }
        }
        if (showTopBar) {
            // A root sibling above the Scaffold puts profile expansion above maps, sheets and route transitions.
            PhoneNavigation(
                planner = onMain && plannerNavigation.showsPlanner && activeTripId == null,
                origin = plannerOrigin,
                plannerLabel = plannerOrigin?.label ?: plannerNavigation.lastOriginLabel,
                expanded = navigationExpanded,
                onExpandedChange = { navigationExpanded = it },
                onMap = { navigation.returnToPlanner() },
                onProfile = { navigation.openSection(ProfileScreenKey) },
                profilePage = currentKey == ProfileScreenKey,
                onHistory = { navigation.openSection(HistoryScreenKey) },
                onSettings = { navigation.openSection(SettingsScreenKey) },
                navigationKey = currentKey,
                visible = !isCompass,
                modifier = Modifier.align(Alignment.TopCenter).zIndex(2f)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(
                        top = directionsHeight,
                        bottom = (bottomBarHeight - safeBottom).coerceAtLeast(BottomBarMinimumHeight),
                    ),
            )
        }
    }
}

/** Applies the space reserved for shared navigation. */
internal fun Modifier.navigationBarPadding(padding: PaddingValues): Modifier =
    padding(padding).consumeWindowInsets(padding)

/** Adds a scrollable leading inset, even when the page content fits inside the viewport. */
@Composable
internal fun Modifier.scrollablePhoneTopPadding(): Modifier {
    val top = LocalPhoneScrollTopPadding.current
    if (top == 0.dp) return this
    return layout { measurable, constraints ->
        val minimum = (constraints.minHeight + top.roundToPx()).coerceAtMost(constraints.maxHeight)
        val content = measurable.measure(constraints.copy(minHeight = minimum))
        layout(content.width, content.height) { content.placeRelative(0, 0) }
    }.padding(top = top)
}

@Composable
internal fun Modifier.aboveNavigationBar(): Modifier {
    val padding = LocalNavigationBarPadding.current ?: return this
    return navigationBarPadding(PaddingValues(bottom = padding.calculateBottomPadding()))
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
}
