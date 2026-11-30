package com.example.rnd_transit_mtl.layout

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.rnd_transit_mtl.View.compass.LocalCompassControlsVisible
import com.example.rnd_transit_mtl.View.compass.LocalSetCompassControlsVisible
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.ui.theme.TransitMain

internal val LocalNavigationBarPadding = staticCompositionLocalOf<PaddingValues?> { null }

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

    val isCompass = currentKey == CompassScreenKey
    var controlsVisible by remember(currentKey) { mutableStateOf(false) }
    val openCompass = onOpenCompass ?: { navigator.open(CompassScreenKey) }
    val openTogether = onOpenTogether ?: { navigator.open(TogetherScreenKey) }
    val showBottomBar = !isCompass || controlsVisible
    var previousHeaderKey by remember { mutableStateOf<ScreenKey?>(MainScreenKey) }

    val displayedTab = selectedTab ?: when (currentKey) {
        CompassScreenKey -> MainViewTab.Compass
        TogetherScreenKey -> MainViewTab.Together
        MainScreenKey -> MainViewTab.Map
        is CurrentTripScreenKey -> MainViewTab.Map
        else -> null
    }
    var previousTab by remember { mutableStateOf(displayedTab) }
    SideEffect {
        if (!isCompass) {
            previousHeaderKey = currentKey as? ScreenKey
            previousTab = displayedTab
        }
    }

    val enabledTabs = buildSet {
        add(MainViewTab.Map)
        add(MainViewTab.Compass)
        add(MainViewTab.Together)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().clipToBounds(),
        containerColor = TransitMain,
        // Top and bottom bars handle their respective system insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (showTopBar && (contentHandlesBarPadding || !isCompass)) {
                Box(if (isCompass) Modifier.clearAndSetSemantics {} else Modifier) {
                    SharedTopBar(if (isCompass) previousHeaderKey else currentKey as? ScreenKey)
                }
            }
        },
        bottomBar = {
            if (contentHandlesBarPadding || showBottomBar) SharedBottomBar(
                selectedTab = if (showBottomBar) displayedTab else previousTab,
                enabledTabs = enabledTabs,
                modifier = if (showBottomBar) Modifier else Modifier.clearAndSetSemantics {},
                onSelect = { tab ->
                    if (showBottomBar && navigator.current == currentKey) {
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
            // Normal routes leave room for the bars. Fullscreen Compass paints over both
            // of them on the same frame as its horizontal slide.
            Modifier.zIndex(1f)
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
                LocalCompassControlsVisible provides controlsVisible,
                LocalSetCompassControlsVisible provides if (isCompass) {
                    { visible: Boolean -> controlsVisible = visible }
                } else null,
            ) { content() }
        }
    }
}

/** Normal routes keep their measured viewport while Compass covers the bars. */
internal fun Modifier.navigationBarPadding(padding: PaddingValues): Modifier =
    padding(padding).consumeWindowInsets(padding)

@Composable
internal fun Modifier.aboveNavigationBar(): Modifier {
    val padding = LocalNavigationBarPadding.current ?: return this
    val compass = LocalNavigator.current.current == CompassScreenKey
    val bottom = if (!compass || LocalCompassControlsVisible.current) padding.calculateBottomPadding() else 0.dp
    return navigationBarPadding(PaddingValues(bottom = bottom))
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
}
