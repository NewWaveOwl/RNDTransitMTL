/*
 * Main author(s): Artiom (98%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import com.example.rnd_transit_mtl.data.authentication.LocalAccountSession
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

internal data class WebBadgeAnchor(
    val id: String,
    val bounds: Rect,
    val text: String,
    val trigger: FocusRequester,
)

internal class WebBadgeDisclosure {
    var anchor by mutableStateOf<WebBadgeAnchor?>(null)
}

internal val LocalWebBadgeDisclosure = staticCompositionLocalOf<WebBadgeDisclosure?> { null }

/** Keep the disclosure in the same browser accessibility tree as its trigger. */
@Composable
internal fun WebAchievementOverlay(content: @Composable () -> Unit) {
    val disclosure = remember(LocalAccountSession.current) { WebBadgeDisclosure() }
    var viewport by remember { mutableStateOf(Rect.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned {
        val bounds = it.boundsInWindow()
        if (viewport != bounds) disclosure.anchor = null
        viewport = bounds
    }) {
        CompositionLocalProvider(LocalWebBadgeDisclosure provides disclosure, content = content)
        val anchor = disclosure.anchor ?: return@BoxWithConstraints
        val density = LocalDensity.current
        val width = minOf(252.dp, maxWidth)
        val left = with(density) { (anchor.bounds.center.x - viewport.left).toDp() - width / 2 }
            .coerceIn(0.dp, maxWidth - width)
        val bottom = with(density) { (anchor.bounds.bottom - viewport.top).toDp() } + 4.dp
        var detailHeight by remember(anchor) { mutableStateOf(72.dp) }
        val top = if (bottom + detailHeight <= maxHeight) bottom else
            with(density) { (anchor.bounds.top - viewport.top).toDp() - detailHeight - 4.dp }.coerceAtLeast(0.dp)
        val detailFocus = remember { FocusRequester() }
        fun dismiss() {
            disclosure.anchor = null
            anchor.trigger.requestFocus()
        }
        Box(Modifier.matchParentSize().pointerInput(anchor) { detectTapGestures { dismiss() } })
        Surface(modifier = Modifier.offset(left, top).width(width)
            .onGloballyPositioned { detailHeight = with(density) { it.size.height.toDp() } }
            .focusRequester(detailFocus).onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyDown && (it.key == Key.Escape || it.key == Key.Tab)) {
                    dismiss()
                    it.key == Key.Escape
                } else false
            }.clickable(role = Role.Button, onClickLabel = stringResource(Res.string.achievement_close_detail), onClick = ::dismiss),
            shape = RoundedCornerShape(12.dp), color = TransitWhite, shadowElevation = 8.dp) {
            Text(anchor.text, Modifier.padding(16.dp), color = TransitComplementary,
                fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp)
        }
        LaunchedEffect(anchor) { detailFocus.requestFocus() }
    }
}
