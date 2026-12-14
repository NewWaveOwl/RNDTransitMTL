/*
 * Main author(s): Artiom (67%), Jimmy (30%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: mockup-based UI (#79) and AI level-up (compass #116), ~15% of the lines
 */

package com.example.rnd_transit_mtl.View.compass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitSelected
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.exp
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

// Layout settings — dp ring geometry and cardinal label inset for the compass dial.
private val CompassDialOuterInset = 4.dp
private val CompassDialRingStrokeWidth = 6.dp
private val CompassDialCardinalPadding = 14.dp
private const val NeedleTimeConstantSeconds = 0.16f
private const val NeedleRestToleranceDegrees = 0.1f
private const val MaximumNeedleFrameSeconds = 0.05f

private fun normalizeNeedleAngle(angle: Float): Float = ((angle % 360f) + 360f) % 360f
private fun shortestNeedleDelta(from: Float, to: Float): Float = normalizeNeedleAngle(to - from + 180f) - 180f

/** Uses elapsed frame time and follows the shortest arc across north. */
internal fun advanceCompassNeedle(current: Float, target: Float, deltaSeconds: Float): Float {
    val delta = shortestNeedleDelta(current, target)
    if (abs(delta) < NeedleRestToleranceDegrees) return target
    val seconds = deltaSeconds.coerceIn(0f, MaximumNeedleFrameSeconds)
    val blend = 1f - exp(-seconds / NeedleTimeConstantSeconds)
    return normalizeNeedleAngle(current + delta * blend)
}

/**
 * Vector compass dial whose needle rotates independently of the stationary cardinal labels.
 *
 * @param directionDegrees Pointer angle clockwise from the top of the screen, or null to hide it.
 * @param northUp Whether the dial uses stationary geographic cardinal labels.
 * @param modifier Size and placement constraints for the square dial container.
 */
@Composable
fun CompassDial(
    directionDegrees: Float?,
    modifier: Modifier = Modifier,
    northUp: Boolean = true,
    showIdleNeedle: Boolean = false,
) {
    val feedback = LocalCompassFeedbackPresentation.current
    val angle = directionDegrees?.takeIf { it.isFinite() }?.let(::normalizeNeedleAngle)
    val hasDirection = angle != null
    val renderedAngle = remember(hasDirection) { mutableFloatStateOf(angle ?: 0f) }
    val latestAngle by rememberUpdatedState(angle)

    LaunchedEffect(renderedAngle) {
        if (!hasDirection) return@LaunchedEffect
        while (true) {
            // A stationary needle needs no frame callbacks.
            snapshotFlow { latestAngle }.first { target ->
                target != null && abs(shortestNeedleDelta(renderedAngle.floatValue, target)) >= NeedleRestToleranceDegrees
            }
            var previousFrame = withFrameNanos { it }
            while (true) {
                val frame = withFrameNanos { it }
                val target = latestAngle ?: break
                val deltaSeconds = (frame - previousFrame) / 1_000_000_000f
                val next = advanceCompassNeedle(renderedAngle.floatValue, target, deltaSeconds)
                renderedAngle.floatValue = next
                previousFrame = frame
                if (next == target) break
            }
        }
    }
    val dialDescription = if (angle == null) stringResource(Res.string.compass_dial) else {
        stringResource(if (northUp) Res.string.compass_dial_north else Res.string.compass_dial_top, angle.toInt())
    }
    Box(
        modifier.semantics { contentDescription = dialDescription },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val needleAngle = if (hasDirection) renderedAngle.floatValue else 52f.takeIf { showIdleNeedle }
            val radius = size.minDimension / 2f - CompassDialOuterInset.toPx()
            drawCircle(TransitWhite, radius)
            drawCircle(TransitMain, radius, style = Stroke(CompassDialRingStrokeWidth.toPx()))
            val pulse = feedback?.pulse?.value ?: 0f
            if (pulse > 0f) {
                drawCircle(
                    color = TransitSelected,
                    radius = radius * (0.78f + 0.17f * pulse),
                    alpha = pulse,
                    style = Stroke((4.dp + 6.dp * pulse).toPx()),
                )
            }
            // Keep graduations within the rim, clear of both the pointer and cardinal labels.
            val rimHalfWidth = CompassDialRingStrokeWidth.toPx() / 2f
            val tickOuterRadius = radius + rimHalfWidth * 0.7f
            for (degrees in 0 until 360 step 10) {
                val majorTick = degrees % 30 == 0
                val tickLength = rimHalfWidth * if (majorTick) 1.5f else 0.9f
                rotate((needleAngle ?: 0f) + degrees) {
                    drawLine(
                        color = TransitWhite,
                        start = Offset(center.x, center.y - tickOuterRadius),
                        end = Offset(center.x, center.y - tickOuterRadius + tickLength),
                        strokeWidth = if (majorTick) 1.5.dp.toPx() else 1.dp.toPx(),
                    )
                }
            }
            if (needleAngle != null) rotate(needleAngle) {
                val tip = Offset(center.x, center.y - radius * 0.7f)
                val tail = Offset(center.x + radius * 0.42f, center.y + radius * 0.32f)
                drawPath(
                    Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(center.x - radius * 0.42f, center.y + radius * 0.32f)
                        lineTo(center.x, center.y + radius * 0.15f)
                        close()
                    },
                    TransitSelected,
                )
                drawPath(
                    Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(tail.x, tail.y)
                        lineTo(center.x, center.y + radius * 0.15f)
                        close()
                    },
                    TransitMain,
                )
            }
        }
        if (!northUp) return@Box
        listOf(
            "N" to Alignment.TopCenter,
            "E" to Alignment.CenterEnd,
            "S" to Alignment.BottomCenter,
            "W" to Alignment.CenterStart,
        ).forEach { (label, alignment) ->
            Text(
                label,
                color = TransitComplementary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(alignment).padding(CompassDialCardinalPadding),
            )
        }
    }
}
