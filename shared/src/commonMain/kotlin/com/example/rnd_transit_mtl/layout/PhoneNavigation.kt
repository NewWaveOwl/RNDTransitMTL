/*
 * Main author(s): Artiom (95%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.layout

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.rnd_transit_mtl.ui.global_ui_ellements.debug.rememberDebugLogoClick
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import rnd_transit_mtl.shared.generated.resources.rnd_island_brand
import rnd_transit_mtl.shared.generated.resources.rnd_island_history
import rnd_transit_mtl.shared.generated.resources.rnd_island_profile
import rnd_transit_mtl.shared.generated.resources.rnd_island_settings
import rnd_transit_mtl.shared.generated.resources.rnd_overlap_profile
import rnd_transit_mtl.shared.generated.resources.rnd_overlap_settings

internal val PhoneIslandBottom = 64.dp
internal val PhonePageNavigationClearance = 80.dp
private val IslandShadowClearance = 8.dp
private val IslandLiftStartsAt = 116.dp
private val IslandHiddenAt = 24.dp
private val CompactNavigationWidth = 76.dp
private val CompactNavigationHeight = 103.dp
private const val IslandMotionMillis = 460
private const val IslandTextMotionMillis = 400

internal data class PlannerNavigationOrigin(
    val label: String,
    val enabled: Boolean,
    val open: () -> Unit,
    val preferencesTop: Dp?,
)

internal class PlannerNavigation {
    var origin by mutableStateOf<(() -> PlannerNavigationOrigin)?>(null)
    var showsPlanner by mutableStateOf(false)
    var lastOriginLabel by mutableStateOf<String?>(null)
}

internal val LocalPlannerNavigation = staticCompositionLocalOf<PlannerNavigation?> { null }

@Composable
internal fun PhoneNavigation(
    planner: Boolean,
    origin: PlannerNavigationOrigin?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onMap: () -> Unit,
    onProfile: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    navigationKey: Any? = Unit,
    visible: Boolean = true,
    plannerLabel: String? = origin?.label,
    profilePage: Boolean = false,
) {
    var compactEndFraction by rememberSaveable { mutableFloatStateOf(0f) }
    var compactTopFraction by rememberSaveable { mutableFloatStateOf(0f) }

    // Compass uses its own full-screen layout. Keep the saved circle without running an island exit.
    if (!visible) return

    val wide = planner || expanded
    val transition = updateTransition(wide, label = "Phone navigation")
    val compactness by transition.animateFloat(
        transitionSpec = { tween(IslandMotionMillis, easing = FastOutSlowInEasing) },
        label = "Island compression",
    ) { if (it) 0f else 1f }
    val actionsAlpha = (1f - compactness * 2f).coerceAtLeast(0f)
    val compact = !wide && compactness == 1f
    val wideActionsEnabled = wide && (planner || compactness == 0f)
    val startingPoint = plannerLabel.takeIf { planner }
    val resetProfilePosition = {
        compactEndFraction = 0f
        compactTopFraction = 0f
        if (expanded) onExpandedChange(false)
    }

    val logoAction = rememberDebugLogoClick(resetKey = navigationKey, onSingleClick = onMap)
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val density = LocalDensity.current
    val islandEdge = PhoneIslandBottom + IslandShadowClearance
    val preferencesProgress = origin?.preferencesTop?.takeIf { planner }?.let { top ->
        val fraction = ((IslandLiftStartsAt - top) / (IslandLiftStartsAt - IslandHiddenAt)).coerceIn(0f, 1f)
        FastOutSlowInEasing.transform(fraction)
    } ?: 0f
    val safeTop = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()

    BoxWithConstraints(modifier.fillMaxSize()) {
        if (preferencesProgress >= 1f) return@BoxWithConstraints

        val horizontalTravel = (maxWidth - CompactNavigationWidth).coerceAtLeast(0.dp)
        val verticalTravel = (maxHeight - CompactNavigationHeight).coerceAtLeast(0.dp)
        val width = lerp(maxWidth, CompactNavigationWidth.coerceAtMost(maxWidth), compactness)
        val labelWidth = (maxWidth - 236.dp).coerceAtLeast(0.dp)
        Box(
            Modifier.align(Alignment.TopEnd)
                .offset(
                    x = -horizontalTravel * (compactEndFraction * compactness),
                    y = verticalTravel * (compactTopFraction * compactness) -
                        (safeTop + islandEdge) * preferencesProgress,
                )
                .width(width).height(CompactNavigationHeight),
        ) {
            Box(
                Modifier.fillMaxWidth()
                    .padding(start = lerp(12.dp, 0.dp, compactness), end = lerp(12.dp, 16.dp, compactness))
                    .offset(y = 8.dp).height(lerp(56.dp, 60.dp, compactness))
                    .shadow(4.dp, CircleShape).background(TransitMain, CircleShape),
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 168.dp)
                    .offset(y = 12.dp).height(48.dp).alpha(actionsAlpha),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (actionsAlpha > 0f) {
                    NavigationAction(
                        label = stringResource(Res.string.nav_return_to_main), icon = Res.drawable.rnd_island_brand, iconSize = 35.dp,
                        onClick = logoAction, enabled = wideActionsEnabled, modifier = Modifier.size(48.dp),
                    )
                } else Spacer(Modifier.size(48.dp))
                val originAction = if (wideActionsEnabled && origin?.enabled == true && planner) {
                    Modifier.clickable(
                        role = Role.Button, onClickLabel = stringResource(Res.string.planner_choose_start), onClick = origin.open,
                    )
                } else Modifier.clearAndSetSemantics {}
                Box(Modifier.weight(1f).fillMaxHeight().clipToBounds().then(originAction)) {
                    AnimatedContent(
                        targetState = startingPoint,
                        modifier = Modifier.wrapContentWidth(Alignment.Start, unbounded = true)
                            .width(labelWidth).fillMaxHeight(),
                        transitionSpec = {
                            (
                                slideInHorizontally(tween(IslandTextMotionMillis, easing = FastOutSlowInEasing)) {
                                    -(it * direction).toInt()
                                } togetherWith slideOutHorizontally(
                                    tween(IslandTextMotionMillis, easing = FastOutSlowInEasing),
                                ) { -(it * direction).toInt() }
                            ).using(null)
                        },
                        label = "Island starting point",
                    ) { label ->
                        if (label != null) Column(
                            Modifier.fillMaxSize().padding(start = 4.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                stringResource(Res.string.label_starting_point), color = TransitWhite, fontSize = 12.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                label, color = TransitWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            if (actionsAlpha > 0f) {
                NavigationAction(
                    label = stringResource(Res.string.nav_history), icon = Res.drawable.rnd_island_history, iconSize = 20.dp,
                    onClick = onHistory, enabled = wideActionsEnabled,
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 116.dp).offset(y = 12.dp)
                        .size(48.dp).alpha(actionsAlpha),
                )
            }

            Box(
                Modifier.align(Alignment.TopEnd)
                    .padding(end = lerp(68.dp, 7.dp, compactness)).offset(y = lerp(12.dp, 55.dp, compactness))
                    .size(48.dp).navigationTarget(stringResource(Res.string.settings_title), wideActionsEnabled || compact, onSettings),
                contentAlignment = Alignment.Center,
            ) {
                if (compactness > 0f) {
                    Box(
                        Modifier.size(36.dp).alpha(compactness)
                            .shadow(4.dp, CircleShape).background(TransitWhite, CircleShape),
                    )
                }
                NavigationGlyph(
                    Res.drawable.rnd_island_settings, Res.drawable.rnd_overlap_settings,
                    21.dp, 19.dp, compactness,
                )
            }

            val dragProfile = if (compact) {
                val horizontalPx = with(density) { horizontalTravel.toPx() }
                val verticalPx = with(density) { verticalTravel.toPx() }
                Modifier.pointerInput(horizontalPx, verticalPx, direction) {
                    detectDragGestures { _, delta ->
                        if (horizontalPx > 0f) {
                            compactEndFraction = (compactEndFraction - direction * delta.x / horizontalPx).coerceIn(0f, 1f)
                        }
                        if (verticalPx > 0f) {
                            compactTopFraction = (compactTopFraction + delta.y / verticalPx).coerceIn(0f, 1f)
                        }
                    }
                }
            } else Modifier
            val toggleNavigation = if (planner) null else ({ onExpandedChange(!wide) })
            val textProfile = stringResource(Res.string.title_profile)
            val textResetProfile = stringResource(Res.string.nav_reset_profile_position)
            val textExpand = stringResource(Res.string.nav_expand)
            val textCollapse = stringResource(Res.string.nav_collapse)
            val profileClickLabel = when {
                !profilePage -> stringResource(Res.string.nav_open_profile)
                !wide -> textExpand
                else -> null
            }
            Box(
                Modifier.align(Alignment.TopEnd).zIndex(1f)
                    .padding(end = lerp(20.dp, 16.dp, compactness)).offset(y = lerp(12.dp, 8.dp, compactness))
                    .size(lerp(48.dp, 60.dp, compactness)).then(dragProfile)
                    .clip(CircleShape)
                    .semantics {
                        contentDescription = textProfile
                        if (!planner) {
                            customActions = listOf(CustomAccessibilityAction(textResetProfile) {
                                resetProfilePosition()
                                true
                            })
                        }
                    }
                    .combinedClickable(
                        role = Role.Button,
                        onClickLabel = profileClickLabel,
                        onClick = {
                            if (profilePage) onExpandedChange(true) else onProfile()
                        },
                        onLongClickLabel = if (wide) textCollapse else textExpand,
                        onLongClick = toggleNavigation,
                        onDoubleClick = resetProfilePosition.takeUnless { planner },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                NavigationGlyph(
                    Res.drawable.rnd_island_profile, Res.drawable.rnd_overlap_profile,
                    21.dp, 28.dp, compactness,
                )
            }
        }
    }
}

@Composable
private fun NavigationGlyph(
    wideIcon: DrawableResource,
    compactIcon: DrawableResource,
    wideSize: Dp,
    compactSize: Dp,
    compactness: Float,
) {
    val size = lerp(wideSize, compactSize, compactness)
    if (compactness < 1f) {
        Image(painterResource(wideIcon), contentDescription = null, Modifier.size(size).alpha(1f - compactness))
    }
    if (compactness > 0f) {
        Image(painterResource(compactIcon), contentDescription = null, Modifier.size(size).alpha(compactness))
    }
}

private fun Modifier.navigationTarget(label: String, enabled: Boolean, onClick: () -> Unit): Modifier =
    clip(CircleShape).semantics { contentDescription = label }
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)

@Composable
private fun NavigationAction(
    label: String,
    icon: DrawableResource,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier.navigationTarget(label, enabled, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(iconSize))
    }
}
