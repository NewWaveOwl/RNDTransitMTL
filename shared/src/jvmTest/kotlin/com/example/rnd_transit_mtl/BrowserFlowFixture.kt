package com.example.rnd_transit_mtl

import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import com.example.rnd_transit_mtl.View.compass.CompassFeedbackHost
import com.example.rnd_transit_mtl.View.compass.CompassSoundPreference
import com.example.rnd_transit_mtl.View.compass.CompassTripFeedback
import com.example.rnd_transit_mtl.View.compass.LocalBrowserCompassPermission
import com.example.rnd_transit_mtl.View.compass.LocalCompassHeadings
import com.example.rnd_transit_mtl.View.compass.LocalCompassSound
import com.example.rnd_transit_mtl.View.compass.LocalCompassSoundPreference
import com.example.rnd_transit_mtl.View.compass.LocalCompassTripFeedback
import com.example.rnd_transit_mtl.View.compass.WebCompassScreen
import com.example.rnd_transit_mtl.View.main.TransitOpeningScreen
import com.example.rnd_transit_mtl.View.main.Trip33Sample
import com.example.rnd_transit_mtl.View.main.rememberMainPlannerSession
import com.example.rnd_transit_mtl.ViewModels.compass.CompassHeading
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerViewModel
import com.example.rnd_transit_mtl.data.generation.BackendTripGenerator
import com.example.rnd_transit_mtl.data.generation.LocalBackendTripGenerator
import com.example.rnd_transit_mtl.data.location.BrowserLocationStart
import com.example.rnd_transit_mtl.data.location.LocalBrowserLocationStart
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.data.location.LocationUpdate
import com.example.rnd_transit_mtl.data.location.PlannerLocation
import com.example.rnd_transit_mtl.layout.BrowserLayout
import com.example.rnd_transit_mtl.layout.LocalBrowserPlannerActions
import com.example.rnd_transit_mtl.layout.LocalBrowserPlatform
import com.example.rnd_transit_mtl.layout.MainLayout
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.navigation.*
import com.example.rnd_transit_mtl.state.debug.DebugModeState
import com.example.rnd_transit_mtl.state.debug.LocalDebugModeState
import com.example.rnd_transit_mtl.state.trip.*
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.LocalTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme
import com.russhwolf.settings.PropertiesSettings
import java.io.File
import java.util.Properties
import kotlin.test.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.yield

/** Hosts a browser session with controlled input, location and rendering. */
@OptIn(ExperimentalComposeUiApi::class)
abstract class BrowserFlowFixture {
    private class BackInput : NavigationEventInput() {
        fun back() = dispatchOnBackCompleted()
    }

    internal class Host(
        initialOutcome: Trip33Sample,
        liveMap: Boolean = false,
        backend: BackendTripGenerator? = null,
        providedLocation: PlannerLocation? = null,
        width: Int = 1280,
        density: Float = 1f,
        phoneBrowser: Boolean = false,
        supportsHeadingPermission: Boolean = phoneBrowser,
    ) : AutoCloseable {
        val locationStart = mutableStateOf(BrowserLocationStart.Automatic)
        var locationRequests = 0
        lateinit var browserActions: com.example.rnd_transit_mtl.layout.BrowserPlannerActions
        var outcome by mutableStateOf(initialOutcome)
        val headings = MutableStateFlow<CompassHeading?>(null)
        var headingPermissionRequests = 0
            private set
        var compassSounds = 0
            private set
        var mapData = TransitMapData()
            private set
        private val location = object : PlannerLocation {
            override val fix: LocationUpdate.Fix? = null
            override val containsPoint: (GeoPoint) -> Boolean = { true }
            override fun request(onResult: ((LocationUpdate.Fix?) -> Unit)?) {
                locationRequests++
                onResult?.invoke(null)
            }
        }
        private val lifecycleOwner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this).apply {
                currentState = Lifecycle.State.RESUMED
            }
        }
        private val models = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
        val debugMode = DebugModeState()
        val store = TripsStore(nowEpochMillis = { 2_000L })
        private val backStack = NavBackStack<NavKey>(MainScreenKey)
        val navigator = Navigator(backStack)
        val navigation = TripNavigation(navigator, store)
        private val input = BackInput()
        private val soundPreference = CompassSoundPreference(PropertiesSettings(Properties()))
        private val scene = ImageComposeScene(
            (width * density).toInt(), (780 * density).toInt(),
            density = androidx.compose.ui.unit.Density(density),
        ) {
            val dispatcher = rememberNavigationEventDispatcherOwner(parent = null)
            val tripId = store.activeTrip?.id
            val feedback = remember(tripId) { tripId?.let(::CompassTripFeedback) }
            DisposableEffect(dispatcher) {
                dispatcher.navigationEventDispatcher.addInput(input)
                onDispose { dispatcher.navigationEventDispatcher.removeInput(input) }
            }
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides dispatcher,
                LocalLifecycleOwner provides lifecycleOwner,
                LocalViewModelStoreOwner provides models,
                com.example.rnd_transit_mtl.layout.LocalBrowserLayout provides !phoneBrowser,
                LocalBrowserPlatform provides true,
                LocalBrowserLocationStart provides locationStart,
                LocalCompassHeadings provides headings,
                LocalBrowserCompassPermission provides if (supportsHeadingPermission) ({ headingPermissionRequests++ }) else null,
                LocalCompassTripFeedback provides feedback,
                LocalCompassSoundPreference provides soundPreference,
                LocalCompassSound provides { compassSounds++ },
                LocalDebugModeState provides debugMode,
                LocalTripsStore provides store,
                LocalNavigator provides navigator,
                LocalTripNavigation provides navigation,
                LocalBackendTripGenerator provides backend,
                LocalPlannerLocation provides (providedLocation ?: location).takeIf { liveMap },
                LocalTransitMap provides if (liveMap) ({ data, _ -> SideEffect { mapData = data } }) else null
            ) {
                RNDTransitTheme {
                    val transports = listOf(
                        TransportType(TransportId("walk"), "Walk", false),
                        TransportType(TransportId("bus"), "Bus", true),
                        TransportType(TransportId("metro"), "Metro", true),
                    )
                    if (phoneBrowser) {
                        MainLayout(contentHandlesBarPadding = true) {
                            Router(backStack, transports, emptyList(), false, false, {})
                        }
                    } else BrowserLayout {
                        val plannerSession = rememberMainPlannerSession()
                        browserActions = LocalBrowserPlannerActions.current
                        when (navigator.current) {
                            TogetherScreenKey -> com.example.rnd_transit_mtl.View.together.TogetherScreen(
                                viewModel = null, currentUserId = null,
                                onSignIn = { navigator.open(AuthScreenKey()) }, onOpenTrip = {},
                            )
                            PersonalStatisticsKey -> com.example.rnd_transit_mtl.View.profile.WebStatisticsScreen(false)
                            LeaderboardKey -> com.example.rnd_transit_mtl.View.profile.WebStatisticsScreen(true)
                            MainScreenKey -> TransitOpeningScreen(
                                transports, emptyList(), plannerSession = plannerSession,
                                onOpenCurrentTrip = { navigation.openCurrentTrip(it) }, sampleOutcome = outcome,
                            )
                            EmptyTripScreenKey -> com.example.rnd_transit_mtl.layout.WebEmptyTripContent { navigation.returnToPlanner() }
                            CompassScreenKey -> if (store.activeTrip != null || store.pendingReviewTripId != null) {
                                CompassFeedbackHost(tripId, store.pendingReviewTripId, visible = true) {
                                    WebCompassScreen(
                                        trip = store.activeTrip,
                                        onReview = store.pendingReviewTripId?.let {
                                            { navigation.recoverPendingReview() }
                                        },
                                        onOpenMap = { navigation.returnToPlanner() },
                                    )
                                }
                            } else {
                                TransitOpeningScreen(
                                    transports, emptyList(), plannerSession = plannerSession,
                                    onReturnToMap = { navigation.returnToPlanner() }, sampleOutcome = outcome,
                                )
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
        private var time = 0L
        val planner: MainPlannerViewModel
            get() = models.viewModelStore.keys().mapNotNull {
                models.viewModelStore[it] as? MainPlannerViewModel
            }.single()
        suspend fun render(frames: Int = 8) {
            repeat(frames) { yield(); time += 16_000_000; scene.render(time).close() }
        }
        private fun all(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::all)
        private fun nodes() = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
        private fun SemanticsNode.matches(label: String) =
            config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true ||
                config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true ||
                config.getOrNull(SemanticsActions.OnClick)?.label == label
        fun has(label: String) = nodes().any { it.matches(label) }
        fun count(label: String) = nodes().count { it.matches(label) }
        fun click(label: String) {
            val node = nodes().first { it.matches(label) }
            tap(node.boundsInRoot.center)
        }
        // Popups and dialogs have separate semantics roots and local pointer coordinates.
        fun activate(label: String) {
            val target = nodes().first { it.matches(label) }
            val action = generateSequence(target) { it.parent }
                .firstNotNullOf { it.config.getOrNull(SemanticsActions.OnClick)?.action }
            assertTrue(action())
        }
        fun tap(point: Offset) {
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = time / 1_000_000)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = time / 1_000_000 + 1)
        }
        suspend fun back() { input.back(); render() }
        suspend fun await(label: String, ready: () -> Boolean = { has(label) }) {
            repeat(100) {
                render(2)
                if (ready()) return
                delay(5)
            }
            snapshot("Trip33-test-failure.png")
            error("Screen did not show $label; visible: " + nodes().mapNotNull { it.config.getOrNull(SemanticsProperties.Text) }.flatten().joinToString { it.text })
        }
        fun snapshot(name: String) {
            val folder = File("build/planner-previews").apply { mkdirs() }
            scene.render(time + 1).use { image ->
                image.encodeToData()!!.use { File(folder, name).writeBytes(it.bytes) }
            }
        }
        override fun close() {
            scene.close()
            models.viewModelStore.clear()
        }
    }
}
