package com.example.rnd_transit_mtl.ui.global_ui_ellements.trip

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal val TripSheetHandleHeight = 20.dp

@Composable
internal fun TripSheetHandle(modifier: Modifier = Modifier, color: Color = TransitWhite) {
    Box(
        modifier.fillMaxWidth().height(TripSheetHandleHeight)
            .semantics { contentDescription = "Trip panel handle" },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(48.dp).height(4.dp).background(color, RoundedCornerShape(2.dp)))
    }
}

/** The map and sheet are laid out in one column. Dragging changes the visible detail height. */
@Composable
internal fun DockedTripSheet(
    collapseLabel: String,
    expandLabel: String,
    modifier: Modifier = Modifier,
    handleColor: Color = TransitWhite,
    header: @Composable ColumnScope.(expanded: Boolean, toggle: () -> Unit) -> Unit = { _, _ -> },
    details: @Composable ColumnScope.(ScrollState) -> Unit,
    footer: @Composable ColumnScope.() -> Unit,
) {
    var fraction by rememberSaveable { mutableFloatStateOf(1f) }
    var settlingTo by remember { mutableStateOf<Float?>(null) }
    var tapAnimation by remember { mutableStateOf<Job?>(null) }
    var detailsHeight by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val initialDragHeight = with(LocalDensity.current) { 120.dp.roundToPx() }
    val expanded = (settlingTo ?: fraction) > 0f
    val toggle: () -> Unit = {
        tapAnimation?.cancel()
        val target = if (expanded) 0f else 1f
        settlingTo = target
        tapAnimation = scope.launch {
            animate(fraction, target, animationSpec = tween(260)) { value, _ -> fraction = value }
            settlingTo = null
        }
    }
    val resize: (Float) -> Float = { delta ->
        val range = if (detailsHeight > 0) detailsHeight else initialDragHeight
        tapAnimation?.cancel()
        settlingTo = null
        val previous = fraction
        fraction = (previous - delta / range).coerceIn(0f, 1f)
        (previous - fraction) * range
    }
    val scroll = rememberScrollState()
    val nestedScroll = rememberTripSheetNestedScrollConnection(scroll, true, fraction, resize)
    Column(
        modifier.fillMaxWidth()
            .nestedScroll(nestedScroll)
            .draggable(rememberDraggableState { resize(it) }, Orientation.Vertical),
    ) {
        TripSheetHandle(
            modifier = Modifier.height(32.dp)
                .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
                .clickable(
                    role = Role.Button,
                    onClickLabel = if (expanded) collapseLabel else expandLabel,
                    onClick = toggle,
                ),
            color = handleColor,
        )
        header(expanded, toggle)
        if (fraction > 0f) {
            Column(
                Modifier.weight(1f, fill = false).fillMaxWidth().clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minHeight = 0))
                        val visible = (placeable.height * fraction).roundToInt()
                        layout(placeable.width, visible) {
                            if (visible > 0) placeable.placeRelative(0, 0)
                        }
                    }
                    .onSizeChanged { detailsHeight = it.height },
            ) { details(scroll) }
        }
        footer()
    }
}

/** Coordinates vertical scroll boundaries inside a trip sheet with sheet drag resizing. */
@Composable
internal fun rememberTripSheetNestedScrollConnection(
    panelScroll: ScrollState,
    dragEnabled: Boolean,
    panelExpansion: Float,
    resizePanel: (Float) -> Float,
): NestedScrollConnection {
    val latestResizePanel by rememberUpdatedState(resizePanel)
    val latestDragEnabled by rememberUpdatedState(dragEnabled)
    val latestPanelExpansion by rememberUpdatedState(panelExpansion)
    return remember(panelScroll) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!latestDragEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
                return if (available.y < 0f || !panelScroll.canScrollBackward) {
                    Offset(0f, latestResizePanel(available.y))
                } else Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = if (latestDragEnabled && source == NestedScrollSource.UserInput) {
                Offset(0f, latestResizePanel(available.y))
            } else Offset.Zero

            override suspend fun onPreFling(available: Velocity): Velocity =
                if (latestDragEnabled && latestPanelExpansion < 1f) Velocity(0f, available.y) else Velocity.Zero
        }
    }
}
