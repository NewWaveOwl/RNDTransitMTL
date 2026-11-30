package com.example.rnd_transit_mtl.View.main
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.*
import androidx.compose.ui.semantics.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import com.example.rnd_transit_mtl.layout.LocalBrowserPlannerActions
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.CompassScreenKey
import com.example.rnd_transit_mtl.model.ids.ZoneId
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerViewModel
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.layout.BrandedGo
import com.example.rnd_transit_mtl.model.ids.TransportId
import com.example.rnd_transit_mtl.model.transport.TransportType
import com.example.rnd_transit_mtl.model.trip.TripPoint
import com.example.rnd_transit_mtl.data.generation.TripGenerationBounds
import com.example.rnd_transit_mtl.data.assets.toSampleMapPoint
import com.example.rnd_transit_mtl.data.location.LocalPlannerLocation
import com.example.rnd_transit_mtl.model.geo.GeoPoint
import com.example.rnd_transit_mtl.model.trip.Place
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.*
import com.example.rnd_transit_mtl.ui.theme.*
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.*

@Composable
private fun TimeInput(label: String, value: String, enabled: Boolean, modifier: Modifier, commit: (String) -> Unit) {
    var draft by remember(value) { mutableStateOf(value) }
    var wasFocused by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    Column(modifier) {
        Text(label,color = TransitComplementary,fontSize = 17.sp,fontWeight = FontWeight.Bold)
        OutlinedTextField(value = draft,onValueChange = { draft = it },singleLine = true,enabled = enabled,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label }.onFocusChanged {
                if (wasFocused && !it.isFocused) { commit(draft); draft = value }
                wasFocused = it.isFocused
            }.onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.key == Key.Enter) { focus.clearFocus(); true } else false
            },
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            textStyle = LocalTextStyle.current.copy(color = TransitComplementary,fontSize = 22.sp,fontWeight = FontWeight.Bold))
    }
}

@Composable
internal fun WebPlannerContent(minutes: Int,onMinutesChange: (Int) -> Unit,transportTypes: List<TransportType>,
    selected: List<TransportId>,onToggle: (TransportId) -> Unit,enabled: Boolean,actionEnabled: Boolean,
    origin: TripPoint?,onTapOrigin: (TripPoint) -> Unit,onEditOrigin: () -> Unit,
    validation: String,controlsVisible: Boolean,onHidden: () -> Unit,onBounds: (TripGenerationBounds) -> Unit,
    onGo: () -> Unit,modifier: Modifier = Modifier,
    pendingReviewSummary: String? = null,
    liveOrigin: Place? = null,
    originIsManual: Boolean = true,
    originStatus: String? = null,
    onTapLiveOrigin: (GeoPoint) -> Unit = {},
    roundTrip: Boolean = false,
    onRoundTripChange: (Boolean) -> Unit = {},
    selectedZones: Map<TransportId, List<ZoneId>> = emptyMap(),
    onToggleZone: (TransportId, ZoneId) -> Unit = { _, _ -> },
    preferences: @Composable () -> Unit = {},
) {
    var recenter by rememberSaveable { mutableStateOf(0) }
    var showPreferences by rememberSaveable { mutableStateOf(false) }
    val actions = LocalBrowserPlannerActions.current
    val compassPreferences = actions.compassPreferencesRequested
    var expandedMode by remember { mutableStateOf<TransportId?>(null) }
    val liveMap = LocalTransitMap.current != null
    val location = LocalPlannerLocation.current
    val originLabel = liveOrigin?.label ?: origin?.label ?: "Choose starting point"
    val painter = painterResource(Res.drawable.map_sample)
    val source = validMapSourceSize(painter.intrinsicSize)
    var viewport by remember { mutableStateOf(Size.Zero) }
    LaunchedEffect(viewport,source) { if (viewport.width > 0 && viewport.height > 0) onBounds(plannerTripBounds(viewport,source,0f)) }
    LaunchedEffect(controlsVisible) { if (!controlsVisible) onHidden() }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= 1000.dp
        val compact = maxWidth < 460.dp
        val panelHeight = (if (wide) 250.dp else 490.dp).coerceAtMost(maxHeight * 0.75f)
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth().onSizeChanged { viewport = Size(it.width.toFloat(),it.height.toFloat()) }) {
                TransitMap(
                    data = TransitMapData(
                        sharedTripFlow = true, browsing = true, interactive = enabled, pin = liveOrigin?.point,
                        centerOnPin = originIsManual, recenterRequest = recenter,
                        onPick = onTapLiveOrigin.takeIf { enabled },
                    ),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    FigmaOriginMap(
                        origin = liveOrigin?.let { it.point.toSampleMapPoint(it.label) } ?: origin,
                        enabled = enabled, recenterRequest = recenter, onTap = onTapOrigin,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(Modifier.align(Alignment.TopEnd).padding(16.dp).widthIn(max = 292.dp)) {
                    Surface(color = TransitWhite,shape = RoundedCornerShape(17.dp)) {
                        Row(Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 22.dp),verticalAlignment = Alignment.CenterVertically,horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Icon(painterResource(Res.drawable.web_vector_location),null,Modifier.size(26.dp),tint = TransitComplementary)
                            Column(Modifier.weight(1f)) {
                                Text("Starting point", fontSize = 13.sp)
                                Text(originLabel, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    TextButton(onClick = onEditOrigin,enabled = enabled,modifier = Modifier.matchParentSize().semantics { contentDescription = "Choose starting point" }) { }
                }
                if (!liveMap) {
                    Text("© OpenStreetMap contributors · Sample map",fontSize = 10.sp,color = TransitComplementary,
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = 8.dp, end = 76.dp, bottom = 8.dp).background(TransitWhite,RoundedCornerShape(7.dp)).padding(horizontal = 8.dp,vertical = 4.dp))
                }
                FigmaRecenterButton(enabled, {
                    if (liveMap && location != null) location.request() else recenter++
                }, Modifier.align(Alignment.BottomEnd).padding(16.dp))
            }
            if (controlsVisible) Box(Modifier.fillMaxWidth().heightIn(max = panelHeight).background(TransitWhite).verticalScroll(rememberScrollState())) {
                val transport: @Composable () -> Unit = {
                    Column(Modifier.fillMaxWidth().heightIn(min = if (wide) 250.dp else 0.dp).background(TransitMain)
                        .padding(horizontal = 24.dp, vertical = if (compact) 16.dp else 24.dp)) {
                        Text("Plan from here",fontSize = if (compact) 28.sp else 32.sp,color = TransitWhite,fontWeight = FontWeight.Bold)
                        Text(originStatus ?: originLabel, color = TransitWhite)
                        Spacer(Modifier.height(if (wide) 36.dp else 12.dp))
                        Text("Transport",color = TransitWhite)
                        FlowRow(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.spacedBy(6.dp),verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            transportTypes.sortedBy { listOf("walk","bike","bus","metro","train","rem").indexOf(it.id.value) }.forEach { mode ->
                                val available = com.example.rnd_transit_mtl.ViewModels.main.isPlannerTransportAvailable(mode.id)
                                val chosen = mode.id in selected
                                val icon = when(mode.id.value) { "walk" -> Res.drawable.web_vector_walk; "bike" -> Res.drawable.web_vector_bike; "bus" -> Res.drawable.web_vector_bus; "train", "rem" -> Res.drawable.web_vector_train; else -> Res.drawable.web_vector_metro }
                                Box(Modifier.widthIn(min = 70.dp).weight(1f)) {
                                    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).background(if(chosen) TransitSelected else TransitWhite,RoundedCornerShape(13.dp))
                                        .clickable(enabled = enabled && available, role = if (mode.usesRoutes) Role.DropdownList else Role.Checkbox) {
                                            if (mode.usesRoutes) expandedMode = mode.id else onToggle(mode.id)
                                        }
                                        .semantics { contentDescription = mode.label; this.selected = chosen; if(!available) disabled() }
                                        .padding(horizontal = 5.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)) {
                                        Icon(painterResource(icon),null,Modifier.size(16.dp),tint = TransitComplementary.copy(alpha = if(available) 1f else 0.4f))
                                        Text(mode.label,fontSize = 12.sp,fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            color = TransitComplementary.copy(alpha = if(available) 1f else 0.4f))
                                    }
                                    if (mode.usesRoutes && available) {
                                        DropdownMenu(expanded = expandedMode == mode.id && enabled,
                                            onDismissRequest = { expandedMode = null }) {
                                            Text("${mode.label} zones", Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                                fontWeight = FontWeight.Bold)
                                            MainPlannerViewModel.zoneIds.forEach { zone ->
                                                val checked = zone in selectedZones[mode.id].orEmpty()
                                                DropdownMenuItem(
                                                    text = { Text("Zone ${zone.value}") },
                                                    leadingIcon = { Checkbox(checked = checked, onCheckedChange = null) },
                                                    modifier = Modifier.semantics { this.selected = checked },
                                                    onClick = { onToggleZone(mode.id, zone) },
                                                )
                                            }
                                            DropdownMenuItem(text = { Text("Done") }, onClick = { expandedMode = null })
                                        }
                                    }
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Switch(checked = roundTrip, onCheckedChange = onRoundTripChange, enabled = enabled,
                                modifier = Modifier.semantics { contentDescription = "Round trip" })
                            Text("Round trip", color = TransitWhite)
                        }
                        OutlinedButton(
                            onClick = { showPreferences = true }, enabled = enabled,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TransitWhite),
                            border = BorderStroke(1.dp, TransitWhite),
                        ) { Text("Trip preferences") }
                    }
                }
                val time: @Composable () -> Unit = {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TimeInput("Time available", minutes.toString(), enabled, Modifier.fillMaxWidth()) {
                            it.trim().toIntOrNull()?.takeIf { value -> value in 5..360 }?.let(onMinutesChange)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15,30,45,60).forEach { preset ->
                                val selectedPreset = minutes == preset
                                OutlinedButton(
                                    onClick = { onMinutesChange(preset) }, enabled = enabled,
                                    modifier = Modifier.widthIn(min = 74.dp).weight(1f).semantics { this.selected = selectedPreset },
                                    border = BorderStroke(1.dp, TransitMain.copy(alpha = if (enabled) 1f else 0.35f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (selectedPreset) TransitMain else TransitWhite,
                                        contentColor = if (selectedPreset) TransitWhite else TransitMain,
                                    ),
                                ) { Text("$preset min", maxLines = 1) }
                            }
                        }
                        HorizontalDivider()
                        if (pendingReviewSummary != null) {
                            Text(pendingReviewSummary)
                            Button(onClick = onGo, enabled = actionEnabled) { Text("Review trip") }
                        } else {
                            Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.End) { BrandedGo("Generate trip",actionEnabled,onGo) }
                        }
                        if (validation.isNotBlank()) Text(validation,color = MaterialTheme.colorScheme.error)
                    }
                }
                if (wide) Row { Box(Modifier.weight(0.482f)) { transport() }; Box(Modifier.weight(0.518f)) { time() } }
                else Column { transport(); time() }
            }
        }
    }
    if ((showPreferences || compassPreferences) && controlsVisible) {
        val navigator = LocalNavigator.current
        val focus = LocalFocusManager.current
        fun closePreferences() {
            focus.clearFocus()
            showPreferences = false
            if (compassPreferences) {
                actions.compassPreferencesRequested = false
                navigator.open(CompassScreenKey)
            }
        }
        AlertDialog(
            onDismissRequest = ::closePreferences,
            title = { Text("Trip preferences") },
            text = {
                Column(Modifier.heightIn(max = 420.dp)) {
                    if (compassPreferences) {
                        TimeInput("Time available (minutes)", minutes.toString(), enabled, Modifier.fillMaxWidth()) {
                            it.trim().toIntOrNull()?.takeIf { value -> value in 5..360 }?.let(onMinutesChange)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Box(Modifier.weight(1f, fill = false)) { preferences() }
                }
            },
            confirmButton = { TextButton(onClick = ::closePreferences) { Text("Done") } },
        )
    }
}
