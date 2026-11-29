package com.example.rnd_transit_mtl.layout

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.View.compass.LocalCompassControlsVisible
import com.example.rnd_transit_mtl.View.compass.LocalSetCompassControlsVisible
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.state.trip.LocalTripsStore
import com.example.rnd_transit_mtl.ui.global_ui_ellements.transitions.COMPASS_NAVIGATION_MILLIS
import com.example.rnd_transit_mtl.ui.theme.TransitMain

internal val LocalNavigationBarPadding = staticCompositionLocalOf<PaddingValues?> { null }

/**
 * Places shared navigation around the current destination.
 *
 * @param selectedTab Optional main-view selection supplied by future
 * Compass or Together navigation.
 * @param onOpenCompass Working Compass navigation callback, or null
 * while that feature is unavailable.
 * @param onOpenTogether Working Together navigation callback, or null
 * while that feature is unavailable.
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
    val showBottomBar = !isCompass || controlsVisible
    val motion = tween<Float>(COMPASS_NAVIGATION_MILLIS, easing = FastOutSlowInEasing)
    val topBarOffset = animateFloatAsState(if (isCompass) -1f else 0f, motion, label = "Compass header slide")
    val bottomBarOffset = animateFloatAsState(if (showBottomBar) 0f else 1f, motion, label = "Compass bottom bar slide")
    var previousHeaderKey by remember { mutableStateOf<ScreenKey?>(MainScreenKey) }
    SideEffect { if (!isCompass) previousHeaderKey = currentKey as? ScreenKey }

    val displayedTab = selectedTab ?: when (currentKey) {
        CompassScreenKey -> MainViewTab.Compass
        MainScreenKey -> MainViewTab.Map
        is CurrentTripScreenKey -> MainViewTab.Map
        else -> null
    }

    val enabledTabs = buildSet {
        add(MainViewTab.Map)
        add(MainViewTab.Compass)
        if (onOpenTogether != null) add(MainViewTab.Together)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().clipToBounds(),
        containerColor = TransitMain,
        // Top and bottom bars handle their respective system insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (showTopBar && (contentHandlesBarPadding || !isCompass)) {
                Box(
                    Modifier.graphicsLayer { translationY = size.height * topBarOffset.value }
                        .then(if (isCompass) Modifier.clearAndSetSemantics {} else Modifier)
                ) {
                    SharedTopBar(if (isCompass) previousHeaderKey else currentKey as? ScreenKey)
                }
            }
        },
        bottomBar = {
            if (contentHandlesBarPadding || showBottomBar) SharedBottomBar(
                selectedTab = displayedTab,
                enabledTabs = enabledTabs,
                modifier = Modifier.graphicsLayer { translationY = size.height * bottomBarOffset.value }
                    .then(if (showBottomBar) Modifier else Modifier.clearAndSetSemantics {}),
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
                                onOpenTogether?.invoke()
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val contentInsets = if (contentHandlesBarPadding) Modifier else {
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

/** Normal routes keep their measured viewport even while the bars slide off the window. */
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
