/*
 * Main author(s): Artiom (99%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.rnd_transit_mtl.layout.LocalPlannerNavigation
import com.example.rnd_transit_mtl.layout.PhoneIslandBottom
import com.example.rnd_transit_mtl.layout.PlannerNavigationOrigin
import com.example.rnd_transit_mtl.navigation.LocalNavigator
import com.example.rnd_transit_mtl.navigation.MainScreenKey
import com.example.rnd_transit_mtl.ui.global_ui_ellements.location.LocationAccuracyNotice
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

// Layout settings — reference dp insets scaled by the planner's responsive factor.
internal val PlannerOriginFieldTopPadding = 16.dp
private val PlannerOriginFieldHorizontalPadding = 16.dp
private val OriginStatusHorizontalPadding = 8.dp
private val OriginStatusVerticalPadding = 4.dp
private val OriginStatusCornerRadius = 4.dp
private val OriginAccuracyNoticeTopGap = 8.dp

// Animation settings — milliseconds for the starting-point field slide and fade transition.
private const val PLANNER_ORIGIN_FIELD_ANIMATION_DURATION_MILLIS = 300

/**
 * Animated starting-point field, origin availability status pill, and inline accuracy notice.
 *
 * @param visible Whether the sheet position leaves sufficient map height to show the field.
 * @param scale Responsive planner width scale factor (`0.7f..1.5f`).
 * @param originValue Formatted starting-point label displayed inside the field.
 * @param originStatus Optional automatic-origin availability message shown beneath the field.
 * @param enabled Whether tapping the starting-point field or accuracy notice is permitted.
 * @param onEditOrigin Opens the origin selection options without mutating saved choices.
 * @param onMeasuredHeight Reports the rendered height in pixels for map camera top-inset calculation.
 * @param preferencesTop Top of the planner controls, relative to the safe area, when visible.
 */
@Composable
internal fun PlannerOriginOverlay(
    visible: Boolean,
    scale: Float,
    originValue: String,
    originStatus: String?,
    enabled: Boolean,
    onEditOrigin: () -> Unit,
    onMeasuredHeight: (Int) -> Unit,
    preferencesTop: Dp? = null,
) {
    val navigation = LocalPlannerNavigation.current
    if (navigation != null) {
        val navigator = LocalNavigator.current
        val origin = rememberUpdatedState(PlannerNavigationOrigin(originValue, enabled, onEditOrigin, preferencesTop))
        SideEffect { navigation.lastOriginLabel = originValue }
        DisposableEffect(navigation, navigator) {
            val source = { origin.value }
            navigation.origin = source
            navigation.showsPlanner = true
            onDispose {
                if (navigation.origin === source) {
                    navigation.origin = null
                    // Keep the last Main presentation while its destination is offscreen.
                    if (navigator.current == MainScreenKey) navigation.showsPlanner = false
                }
            }
        }
    }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = tween(PLANNER_ORIGIN_FIELD_ANIMATION_DURATION_MILLIS),
            initialOffsetY = { -it },
        ) + fadeIn(tween(PLANNER_ORIGIN_FIELD_ANIMATION_DURATION_MILLIS)),
        exit = slideOutVertically(
            animationSpec = tween(PLANNER_ORIGIN_FIELD_ANIMATION_DURATION_MILLIS),
            targetOffsetY = { -it },
        ) + fadeOut(tween(PLANNER_ORIGIN_FIELD_ANIMATION_DURATION_MILLIS)),
        modifier = Modifier
            .padding(horizontal = PlannerOriginFieldHorizontalPadding * scale)
            .offset(y = plannerOriginOverlayTop(scale)),
    ) {
        Column(Modifier.onSizeChanged { onMeasuredHeight(it.height) }) {
            if (navigation == null) {
                Surface(color = TransitMain, shape = RoundedCornerShape(20.dp)) {
                    Text(
                        originValue, color = TransitWhite,
                        modifier = Modifier.clickable(
                            enabled = enabled,
                            role = Role.Button,
                            onClickLabel = stringResource(Res.string.planner_choose_start),
                            onClick = onEditOrigin,
                        ).padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
            if (originStatus != null) {
                Surface(color = TransitWhite, shape = RoundedCornerShape(OriginStatusCornerRadius)) {
                    Text(
                        originStatus,
                        modifier = Modifier.padding(
                            horizontal = OriginStatusHorizontalPadding,
                            vertical = OriginStatusVerticalPadding,
                        ),
                        color = TransitComplementary,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            LocationAccuracyNotice(Modifier.padding(top = OriginAccuracyNoticeTopGap), enabled = enabled)
        }
    }
}

@Composable
internal fun plannerOriginOverlayTop(scale: Float) =
    if (LocalPlannerNavigation.current == null) PlannerOriginFieldTopPadding * scale
    else WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding() + PhoneIslandBottom + 8.dp
