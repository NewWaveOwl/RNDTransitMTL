/*
 * Main author(s): Artiom (99%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.ui.global_ui_ellements.map

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ui.language.stringResource
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import kotlinx.coroutines.delay
import rnd_transit_mtl.shared.generated.resources.*

private enum class CreditState { Initial, Collapsed, Expanded }

/** Live maps show attribution for five seconds. Reopened links stay visible until dismissed. */
@Composable
internal fun MapCredits(modifier: Modifier = Modifier) {
    var state by remember { mutableStateOf(CreditState.Initial) }
    LaunchedEffect(state) {
        if (state == CreditState.Initial) {
            delay(5_000)
            state = CreditState.Collapsed
        }
    }
    val collapsed = state == CreditState.Collapsed
    val action = stringResource(if (collapsed) Res.string.map_sources else Res.string.map_hide_sources)
    Surface(modifier.widthIn(max = 420.dp), color = TransitWhite,
        shape = RoundedCornerShape(20.dp), shadowElevation = 2.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                modifier = Modifier.semantics { contentDescription = action },
                onClick = { state = if (collapsed) CreditState.Expanded else CreditState.Collapsed },
            ) {
                Text(if (collapsed) "i" else "×", color = TransitComplementary,
                    fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            if (!collapsed) MapSourceLinks(Modifier.weight(1f, fill = false).padding(end = 12.dp, top = 6.dp, bottom = 6.dp))
        }
    }
}

@Composable
internal fun MapSourceLinks(modifier: Modifier = Modifier) {
    val links = remember {
        buildAnnotatedString {
            fun source(name: String, url: String) {
                withLink(LinkAnnotation.Url(url)) {
                    withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { append(name) }
                }
            }
            source("OpenFreeMap", "https://openfreemap.org/")
            append(" · ")
            source("© OpenMapTiles", "https://openmaptiles.org/")
            append(" · ")
            source("© OpenStreetMap contributors", "https://www.openstreetmap.org/copyright")
        }
    }
    Text(links, modifier, color = TransitComplementary, fontSize = 12.sp, lineHeight = 17.sp)
}
