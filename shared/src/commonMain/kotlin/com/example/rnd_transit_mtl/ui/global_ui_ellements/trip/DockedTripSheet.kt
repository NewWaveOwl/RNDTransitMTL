/*
 * Main author(s): Artiom (98%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.ui.global_ui_ellements.trip

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import kotlin.math.roundToInt
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

private val TripSheetHandleHeight = 20.dp
internal val TripSheetTopPadding = 4.dp
internal val TripSheetMinimumHeight = TripSheetTopPadding + TripSheetHandleHeight

@Composable
internal fun TripSheetHandle(modifier: Modifier = Modifier, color: Color = TransitWhite) {
    val textHandle = stringResource(Res.string.sheet_handle)
    Box(
        modifier.fillMaxWidth().height(TripSheetHandleHeight)
            .semantics { contentDescription = textHandle },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(48.dp).height(4.dp).background(color, RoundedCornerShape(2.dp)))
    }
}

/** Drag the whole sheet continuously, leaving just the handle at its lowest position. */
@Composable
internal fun DockedTripSheet(
    description: String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    handleColor: Color = TransitWhite,
    content: @Composable ColumnScope.(ScrollState) -> Unit,
) {
    var expansion by rememberSaveable { mutableFloatStateOf(1f) }
    var measuredRange by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val initialRange = with(density) { 120.dp.roundToPx() }
    val minimumHeightPx = with(density) { TripSheetMinimumHeight.roundToPx() }
    val range = (measuredRange.takeIf { it > 0 } ?: initialRange).coerceAtLeast(1).toFloat()
    val motion = rememberTripSheetMotion(enabled = true, rangePx = range)
    val resize: (Float) -> Float = { delta ->
        motion.stop()
        val previous = expansion
        expansion = (previous - delta / range).coerceIn(0f, 1f)
        (previous - expansion) * range
    }
    val fling: (Float) -> Unit = { velocity ->
        motion.fling(expansion, velocity) { expansion = it }
    }
    val scroll = rememberScrollState()
    val nestedScroll = rememberTripSheetNestedScrollConnection(
        { scroll.canScrollBackward }, true, expansion, resize, fling,
    )
    Column(
        modifier.fillMaxWidth()
            .clipToBounds()
            .nestedScroll(nestedScroll)
            .draggable(
                state = rememberDraggableState { resize(it) },
                orientation = Orientation.Vertical,
                onDragStarted = { motion.stop() },
                onDragStopped = { fling(it) },
            )
            .semantics {
                contentDescription = description
                stateDescription = "${(expansion * 100).roundToInt()} percent open"
            }
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val minimumHeight = TripSheetMinimumHeight.roundToPx().coerceAtMost(placeable.height)
                val visibleHeight = minimumHeight + ((placeable.height - minimumHeight) * expansion).roundToInt()
                layout(placeable.width, visibleHeight) { placeable.placeRelative(0, 0) }
            }
            .onSizeChanged {
                val range = it.height - minimumHeightPx
                if (range > 0) measuredRange = range
            },
    ) {
        TripSheetHandle(modifier = Modifier.padding(top = TripSheetTopPadding), color = handleColor)
        if (expansion > 0f) {
            Column(Modifier.fillMaxWidth().padding(contentPadding)) { content(scroll) }
        }
    }
}

/** Coordinates vertical scroll boundaries inside a trip sheet with sheet drag resizing. */
@Composable
internal fun rememberTripSheetNestedScrollConnection(
    canScrollBackward: () -> Boolean,
    dragEnabled: Boolean,
    panelExpansion: Float,
    resizePanel: (Float) -> Float,
    flingPanel: ((Float) -> Unit)? = null,
): NestedScrollConnection {
    val latestResizePanel by rememberUpdatedState(resizePanel)
    val latestDragEnabled by rememberUpdatedState(dragEnabled)
    val latestPanelExpansion by rememberUpdatedState(panelExpansion)
    val latestCanScrollBackward by rememberUpdatedState(canScrollBackward)
    val latestFlingPanel by rememberUpdatedState(flingPanel)
    return remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!latestDragEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
                return if (available.y < 0f || !latestCanScrollBackward()) {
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

            override suspend fun onPreFling(available: Velocity): Velocity {
                val fling = latestFlingPanel
                val sheetConsumesVelocity = latestPanelExpansion < 1f ||
                    (fling != null && available.y > 0f && !latestCanScrollBackward())
                if (!latestDragEnabled || !sheetConsumesVelocity) return Velocity.Zero
                fling?.invoke(available.y)
                return Velocity(0f, available.y)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (!latestDragEnabled || available.y <= 0f || latestCanScrollBackward()) return Velocity.Zero
                val fling = latestFlingPanel ?: return Velocity.Zero
                fling(available.y)
                return Velocity(0f, available.y)
            }
        }
    }
}
