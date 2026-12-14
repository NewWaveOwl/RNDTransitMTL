/*
 * Main author(s): Caio (53%), Artiom (40%)
 * AI-generated: [to confirm]
 * Not counted as human-written code: mockup-based UI (#79) and AI level-up (compass #118), ~7% of the lines
 */

package com.example.rnd_transit_mtl.View.settings.SettingsContent

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ui.language.AppLanguage
import com.example.rnd_transit_mtl.ui.language.LocalAppLanguage
import com.example.rnd_transit_mtl.ui.language.LocalAppLanguageChange
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitSelected
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.settings_language

/**
 * Language picker: one radio chip per [AppLanguage]. Language names are written in
 * their own language so a user can find theirs whatever the app is showing.
 */
@Composable
internal fun LanguageSetting() {
    val selected = LocalAppLanguage.current
    val onSelect = LocalAppLanguageChange.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(Res.string.settings_language),
            color = TransitComplementary,
            style = MaterialTheme.typography.bodyLarge,
        )
        // Intrinsic height plus fillMaxHeight keeps every chip as tall as the tallest,
        // since "System default" can wrap onto two lines.
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppLanguage.entries.forEach { language ->
                val isSelected = language == selected
                val shape = RoundedCornerShape(LanguageChipCornerRadius)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = LanguageChipMinimumHeight)
                        .clip(shape)
                        .background(if (isSelected) TransitSelected else TransitWhite, shape)
                        .border(1.dp, TransitMain, shape)
                        .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(language) }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        language.displayName(),
                        color = if (isSelected) TransitComplementary else TransitMain,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}