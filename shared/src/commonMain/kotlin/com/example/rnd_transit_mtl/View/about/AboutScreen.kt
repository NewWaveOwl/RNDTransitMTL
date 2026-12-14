/*
 * Main author(s): Artiom (96%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.View.about.components.TeamMember
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.layout.PageTitle
import com.example.rnd_transit_mtl.layout.PhonePageHeading
import com.example.rnd_transit_mtl.layout.scrollablePhoneTopPadding
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.MapSourceLinks
import com.example.rnd_transit_mtl.ui.language.APP_DISPLAY_NAME
import com.example.rnd_transit_mtl.ui.language.stringResource
import com.example.rnd_transit_mtl.ui.theme.*
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.*

@Composable
fun AboutScreen() {
    val web = LocalBrowserLayout.current
    val title = stringResource(Res.string.title_about)
    Column(Modifier.fillMaxSize().background(TransitWhite)) {
        if (web) PageTitle(title, 1f, false)
        Column(
            modifier = Modifier.weight(1f).widthIn(max = 1000.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).scrollablePhoneTopPadding()
                .padding(horizontal = if (web) 24.dp else PhonePageInset, vertical = PhoneSectionSpacing),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!web) PhonePageHeading(title)
            Column(
                Modifier.fillMaxWidth().background(TransitMain, RoundedCornerShape(20.dp)).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(painterResource(Res.drawable.rnd_logo_on_blue), null, Modifier.size(48.dp))
                    Text(APP_DISPLAY_NAME, color = TransitWhite, fontSize = 24.sp,
                        lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                }
                Text(stringResource(Res.string.about_intro), color = TransitWhite,
                    fontSize = 16.sp, lineHeight = 23.sp)
            }
            Text(stringResource(Res.string.about_people), Modifier.semantics { heading() },
                color = TransitComplementary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val people = listOf("Caio" to Res.drawable.caio_profile,
                    "Artiom" to Res.drawable.artiom_profile, "Jimmy" to Res.drawable.jim_profile)
                if (maxWidth >= 640.dp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        people.forEach { (name, photo) -> TeamMember(name, photo, Modifier.weight(1f), wide = true) }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(PhoneSectionSpacing)) {
                        people.forEach { (name, photo) -> TeamMember(name, photo, Modifier.fillMaxWidth()) }
                    }
                }
            }
            Text(stringResource(Res.string.map_sources), Modifier.semantics { heading() },
                color = TransitComplementary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            MapSourceLinks(Modifier.padding(bottom = 16.dp))
        }
    }
}
