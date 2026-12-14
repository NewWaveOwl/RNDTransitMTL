/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.about.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun TeamMember(name: String, photo: DrawableResource, modifier: Modifier, wide: Boolean = false) {
    Surface(modifier, shape = RoundedCornerShape(18.dp), color = TransitMain.copy(alpha = 0.08f)) {
        val portrait: @Composable () -> Unit = {
            Image(painterResource(photo), contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(if (wide) 128.dp else 72.dp).clip(RoundedCornerShape(14.dp)))
        }
        val label: @Composable () -> Unit = {
            Text(name, color = TransitComplementary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        if (wide) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                portrait()
                label()
            }
        } else {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                portrait()
                label()
            }
        }
    }
}
