/*
 * Main author(s): Artiom (97%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.profile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.rnd_transit_mtl.View.current_trip.ARRIVAL_CELEBRATION_MILLIS
import com.example.rnd_transit_mtl.View.current_trip.ArrivalCelebration
import com.example.rnd_transit_mtl.View.current_trip.ArrivalEaseOut
import com.example.rnd_transit_mtl.data.trips.ProfileAchievement
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.achievement_earned_short
import rnd_transit_mtl.shared.generated.resources.achievement_unlocked

internal class AchievementUnlockQueue {
    class Entry(val badge: Badge)

    private val entries = mutableStateListOf<Entry>()
    private val announced = mutableSetOf<Badge>()
    val current: Entry? get() = entries.firstOrNull()

    fun earned(ids: Set<String>) {
        for (badge in Badge.entries) {
            if (badge.id in ids && announced.add(badge)) entries.add(Entry(badge))
        }
    }

    fun preview(badge: Badge) {
        entries.add(Entry(badge))
    }

    fun complete(entry: Entry) {
        if (current === entry) entries.removeAt(0)
    }
}

internal val LocalAchievementPreviewQueue = staticCompositionLocalOf<AchievementUnlockQueue?> { null }

private const val Landing = 296
private const val Rebound = 424
private const val FillStart = 544
private const val FillEnd = 984
private const val SlideStart = 1064
private const val SlideEnd = 1320
private const val TextStart = 1415
internal const val AchievementEntranceMillis = 1725
private const val HoldMillis = 3000L
internal const val AchievementExitMillis = 300
private const val ConfettiEnd = Landing + ARRIVAL_CELEBRATION_MILLIS

private val TileSize = 88.dp
private val BannerInk = Color(0xFF25454C)
private val GrayBadge = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
private val DropEasing = CubicBezierEasing(0.44f, 0f, 0.80f, 0.65f)
private val EaseIn = CubicBezierEasing(0.42f, 0f, 1f, 1f)
private val EaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
private val ExpandEasing = CubicBezierEasing(0.2f, 0.76f, 0.25f, 1f)

private fun fraction(time: Float, start: Int, end: Int) = ((time - start) / (end - start)).coerceIn(0f, 1f)

internal data class AchievementMotion(
    val drop: Float,
    val bounceDp: Float,
    val scale: Float,
    val color: Float,
    val slide: Float,
    val expand: Float,
    val text: Float,
    val dismiss: Float,
    val confetti: Float,
)

internal fun achievementMotion(entrance: Float, exit: Float): AchievementMotion {
    val fall = DropEasing.transform(fraction(entrance, 0, Landing))
    val rebound = ArrivalEaseOut.transform(fraction(entrance, Landing, Rebound))
    val settle = EaseIn.transform(fraction(entrance, Rebound, FillStart))
    return AchievementMotion(
        drop = 1f - fall,
        bounceDp = lerp(lerp(13f * fall, -6f, rebound), 0f, settle),
        scale = 1f + 0.08f * fall * (1f - rebound),
        color = EaseInOut.transform(fraction(entrance, FillStart, FillEnd)),
        slide = EaseInOut.transform(fraction(entrance, SlideStart, SlideEnd)),
        expand = ExpandEasing.transform(fraction(entrance, SlideEnd, AchievementEntranceMillis)),
        text = ExpandEasing.transform(fraction(entrance, TextStart, AchievementEntranceMillis)),
        dismiss = EaseIn.transform(exit),
        confetti = (entrance - Landing) / ARRIVAL_CELEBRATION_MILLIS,
    )
}

/** Non-modal root overlay. Neither the particles nor the banner handle pointer or focus input. */
@Composable
internal fun AchievementUnlockOverlay(
    queue: AchievementUnlockQueue,
    stats: Map<String, ProfileAchievement>,
    foreground: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val entry = queue.current ?: return
    if (!foreground) return
    key(entry, reduceMotion) {
        val entrance = remember { Animatable(0f) }
        val exit = remember { Animatable(0f) }
        val earnedPercentage = remember { stats[entry.badge.id]?.earnedPercentage() }
        val percentage = earnedPercentage?.let { stringResource(Res.string.achievement_earned_short, it) }
        LaunchedEffect(Unit) {
            val durationScale = currentCoroutineContext()[MotionDurationScale]
            if (reduceMotion || durationScale?.scaleFactor == 0f) {
                entrance.snapTo(ConfettiEnd.toFloat())
                delay(HoldMillis)
            } else {
                entrance.animateTo(AchievementEntranceMillis.toFloat(), tween(AchievementEntranceMillis, easing = LinearEasing))
                coroutineScope {
                    launch {
                        entrance.animateTo(ConfettiEnd.toFloat(), tween(ConfettiEnd - AchievementEntranceMillis, easing = LinearEasing))
                    }
                    delay(HoldMillis)
                }
            }
            if (!reduceMotion && durationScale?.scaleFactor != 0f) {
                exit.animateTo(1f, tween(AchievementExitMillis, easing = LinearEasing))
            }
            queue.complete(entry)
        }
        val motion = achievementMotion(entrance.value, exit.value)
        AchievementUnlockBanner(entry.badge, percentage, motion, modifier)
    }
}

@Composable
private fun AchievementUnlockBanner(
    badge: Badge,
    percentage: String?,
    motion: AchievementMotion,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val insets = WindowInsets.safeDrawing
    val top = with(density) { insets.getTop(this).toDp() } + 14.dp
    val margin = with(density) { maxOf(insets.getLeft(this, direction), insets.getRight(this, direction)).toDp() } + 16.dp
    val baseStyle = LocalTextStyle.current
    val labelStyle = baseStyle.copy(color = TransitMain, fontSize = 11.sp, lineHeight = 14.sp,
        letterSpacing = 1.1.sp, fontWeight = FontWeight.Bold)
    val nameStyle = baseStyle.copy(color = BannerInk, fontSize = 20.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
    val statsStyle = baseStyle.copy(color = BannerInk, fontSize = 14.sp, lineHeight = 18.sp)
    val measurer = rememberTextMeasurer()
    val label = stringResource(Res.string.achievement_unlocked)
    val name = stringResource(badge.label)
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds(), contentAlignment = AbsoluteAlignment.TopLeft) {
        val width = (maxWidth - margin * 2).coerceIn(0.dp, 420.dp)
        val tile = minOf(TileSize, width)
        val textStart = tile + 10.dp
        val textWidth = (width - textStart - 18.dp).coerceAtLeast(0.dp)
        val height = with(density) {
            val constraints = Constraints(maxWidth = textWidth.roundToPx())
            val textHeight = if (textWidth > 0.dp) {
                measurer.measure(label, labelStyle, maxLines = 2, constraints = constraints).size.height +
                    measurer.measure(name, nameStyle, maxLines = 2, constraints = constraints).size.height +
                    (percentage?.let { measurer.measure(it, statsStyle, maxLines = 2, constraints = constraints).size.height } ?: 0)
            } else 0
            maxOf(TileSize, textHeight.toDp() + 12.dp)
        }
        val left = (maxWidth - width) / 2
        val centeredX = (maxWidth - tile) / 2
        val badgeLeft = lerp(centeredX, left, motion.slide)
        val bannerTop = top - (top + height + 16.dp) * motion.dismiss
        val badgeTop = bannerTop + (height - tile) / 2 - (top + height) * motion.drop + motion.bounceDp.dp
        val ovalWidth = lerp(tile, width, motion.expand)
        val opacity = 1f - motion.dismiss
        if (motion.confetti in 0f..<0.8f && motion.dismiss == 0f) {
            ArrivalCelebration(
                progress = motion.confetti,
                modifier = Modifier.align(Alignment.TopCenter).absoluteOffset(y = top - 14.dp)
                    .width(minOf(maxWidth, 412.dp)),
            )
        }
        if (motion.expand > 0f) {
            Box(Modifier.absoluteOffset(left, bannerTop).size(ovalWidth, height)
                .graphicsLayer { alpha = opacity * (motion.expand * 8f).coerceAtMost(1f) }
                .shadow(5.dp, CircleShape, clip = false).background(Color.White, CircleShape))
        }
        if (motion.text > 0f && textWidth > 0.dp) {
            val visible = (ovalWidth - textStart - 10.dp).coerceIn(0.dp, textWidth)
            val accessibility = if (motion.text == 1f) Modifier.semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
            } else Modifier.clearAndSetSemantics {}
            Box(Modifier.absoluteOffset(left + textStart, bannerTop).width(textWidth).height(height)
                .graphicsLayer { alpha = motion.text * opacity }
                .drawWithContent {
                    clipRect(right = minOf(visible.toPx(), size.width * motion.text)) { this@drawWithContent.drawContent() }
                }.then(accessibility),
                contentAlignment = Alignment.CenterStart,
            ) {
                Column {
                    Text(label, style = labelStyle, maxLines = 2)
                    Text(name, style = nameStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (percentage != null) Text(percentage, style = statsStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        AchievementArtwork(badge, motion.color, Modifier.absoluteOffset(badgeLeft, badgeTop).size(tile)
            .graphicsLayer { alpha = opacity; scaleX = motion.scale; scaleY = motion.scale })
    }
}

@Composable
private fun AchievementArtwork(badge: Badge, color: Float, modifier: Modifier) {
    val artwork = painterResource(badge.active)
    Box(modifier.drawWithCache {
        // Use the artwork's inner disc and original checkmark without its decorative rings.
        val mask = Path().apply {
            addOval(Rect(Offset(size.width / 2, size.height / 2), size.width * 31.5f / 88f))
            addOval(Rect(Offset(size.width * 0.8516f, size.height * 0.8516f), size.width * 7.5f / 88f))
        }
        onDrawWithContent { clipPath(mask) { this@onDrawWithContent.drawContent() } }
    }) {
        if (color < 1f) Image(artwork, null, Modifier.fillMaxSize(), colorFilter = GrayBadge)
        if (color > 0f) Image(artwork, null, Modifier.fillMaxSize().drawWithContent {
            clipRect(top = size.height * (1f - color)) { this@drawWithContent.drawContent() }
        })
    }
}
