/*
 * Main author(s): Artiom (96%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ui.theme.TransitHighlight
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*

@Composable
internal fun PhonePageHeading(title: String) {
    Text(
        if (LocalBrowserPlatform.current) title.lowercase() else title, color = com.example.rnd_transit_mtl.ui.theme.TransitComplementary,
        fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold,
    )
}

/**
 * Shared title and optional Back action.
 *
 * Back is supplied by shared navigation and shown only above a previous entry.
 */
@Composable
internal fun PageTitle(
    title: String,
    layoutScale: Float,
    highlighted: Boolean,
    showBack: Boolean = false,
    onBack: () -> Unit = {},
    onTitleClick: (() -> Unit)? = null,
    browserTitle: String = title,
) {
    if (LocalBrowserLayout.current) {
        Text(browserTitle.lowercase(),
            color = com.example.rnd_transit_mtl.ui.theme.TransitComplementary, fontSize = 39.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().background(TransitWhite).padding(24.dp))
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp * layoutScale)
            .background(
                if (highlighted) TransitHighlight else TransitMain
            )
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBack) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(Res.string.nav_back),
                    color = if (highlighted) TransitMain else TransitWhite
                )
            }
        }

        Text(
            text = if (LocalBrowserPlatform.current) title.lowercase() else title,
            color = if (highlighted) TransitMain else TransitWhite,
            fontSize = (
                    if (highlighted) 40.sp else 26.sp
                    ) * layoutScale,
            textAlign = TextAlign.End,
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp)
                .then(
                    if (onTitleClick != null) {
                        Modifier.clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(Res.string.nav_show_trip_information),
                            onClick = onTitleClick
                        ).padding(vertical = 8.dp)
                    } else {
                        Modifier
                    }
                )
        )
    }
}
