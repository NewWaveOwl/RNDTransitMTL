/*
 * Main author(s): Artiom (92%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.landing

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ui.global_ui_ellements.debug.rememberDebugLogoClick
import com.example.rnd_transit_mtl.ui.theme.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.language.APP_DISPLAY_NAME
import com.example.rnd_transit_mtl.ui.language.stringResource

@Composable
internal fun WebEntryHeader(action: String, onAction: () -> Unit, enabled: Boolean = true) {
    Row(
        Modifier.fillMaxWidth().background(TransitMain).height(72.dp).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(painterResource(Res.drawable.web_vector_brand), stringResource(Res.string.nav_rnd_transit_logo),
                Modifier.size(48.dp).clickable(onClick = rememberDebugLogoClick()))
            Text(APP_DISPLAY_NAME, color = TransitWhite, fontWeight = FontWeight.Bold, fontSize = 21.sp, maxLines = 2)
        }
        Button(onClick = onAction, enabled = enabled, colors = ButtonDefaults.buttonColors(
            containerColor = TransitWhite, contentColor = TransitComplementary,
        )) { Text(action) }
    }
}

@Composable
internal fun WebLandingPage(onSignIn: () -> Unit, onContinueAsGuest: () -> Unit) {
    Column(Modifier.fillMaxSize().background(TransitWhite)) {
        WebEntryHeader(stringResource(Res.string.settings_sign_in), onSignIn)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 860.dp
            val heroHeight = (maxHeight - 128.dp).coerceIn(430.dp, 780.dp)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                if (wide) {
                    Row(Modifier.fillMaxWidth().height(heroHeight)) {
                        LandingIntro(true, onContinueAsGuest, Modifier.weight(1f).fillMaxHeight())
                        WebRouteArtwork(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    LandingIntro(false, onContinueAsGuest, Modifier.fillMaxWidth())
                    WebRouteArtwork(Modifier.fillMaxWidth().height(220.dp))
                }
                if (wide) {
                    Row(Modifier.fillMaxWidth()) {
                        MapGuide(Modifier.weight(1f))
                        CompassGuide(Modifier.weight(1f))
                    }
                } else {
                    MapGuide(Modifier.fillMaxWidth())
                    CompassGuide(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun LandingIntro(wide: Boolean, onContinueAsGuest: () -> Unit, modifier: Modifier) {
    Column(
        modifier.background(TransitComplementary)
            .padding(horizontal = if (wide) 48.dp else 24.dp, vertical = if (wide) 28.dp else 36.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(buildAnnotatedString {
            append(stringResource(Res.string.landing_explore) + "\n")
            withStyle(SpanStyle(color = TransitSelected)) { append("montréal.") }
        }, color = TransitWhite, fontWeight = FontWeight.Bold,
            fontSize = if (wide) 68.sp else 48.sp, lineHeight = if (wide) 72.sp else 52.sp,
            modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(20.dp))
        Text(stringResource(Res.string.landing_pitch),
            Modifier.widthIn(max = 415.dp), color = TransitWhite, fontSize = 19.sp, lineHeight = 28.sp)
        Spacer(Modifier.height(30.dp))
        Button(
            onClick = onContinueAsGuest,
            colors = ButtonDefaults.buttonColors(containerColor = TransitMain, contentColor = TransitWhite),
        ) {
            Text(stringResource(Res.string.auth_continue_guest))
        }
    }
}

/** Web-only vector illustration, independent of the interactive planner map. */
@Composable
internal fun WebRouteArtwork(modifier: Modifier = Modifier) {
    Box(modifier.clipToBounds().background(TransitWhite)) {
        Image(painterResource(Res.drawable.web_montreal_schematic), null, Modifier.matchParentSize(),
            contentScale = ContentScale.Crop)
        Text(stringResource(Res.string.landing_illustrative),
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                .background(TransitWhite, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp),
            fontSize = 12.sp, lineHeight = 16.sp, color = TransitComplementary)
    }
}

@Composable
private fun MapGuide(modifier: Modifier) = ModeGuide(stringResource(Res.string.nav_map), stringResource(Res.string.landing_map_guide),
    Res.drawable.web_vector_map, modifier)

@Composable
private fun CompassGuide(modifier: Modifier) = ModeGuide(stringResource(Res.string.title_compass), stringResource(Res.string.landing_compass_guide),
    Res.drawable.web_vector_compass, modifier)

@Composable
private fun ModeGuide(title: String, summary: String, icon: DrawableResource, modifier: Modifier) {
    Row(modifier.padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).background(TransitSelected.copy(alpha = 0.24f), CircleShape),
            contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, Modifier.size(24.dp), tint = TransitComplementary)
        }
        Column {
            Text(title, color = TransitComplementary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(summary, color = TransitComplementary, fontSize = 15.sp, lineHeight = 21.sp)
        }
    }
}
