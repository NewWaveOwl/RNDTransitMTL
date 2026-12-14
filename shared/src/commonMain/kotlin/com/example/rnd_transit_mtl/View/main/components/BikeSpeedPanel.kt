/*
 * Main author(s): Artiom (63%), Caio (37%)
 * AI-generated: ~35% (source: README ML3 contribution table; ML4B decision log M4B-A4; ML4B decision log M4B-A3)
 */

package com.example.rnd_transit_mtl.View.main.components

import androidx.compose.ui.unit.em
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ViewModels.main.MainPlannerViewModel
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitSelected
import kotlin.math.roundToInt
import com.example.rnd_transit_mtl.ui.language.stringResource
import rnd_transit_mtl.shared.generated.resources.*
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat
import com.example.rnd_transit_mtl.ui.units.DistanceUnit

// Layout settings — horizontal padding controls the responsive slider width.
private val BikePanelHorizontalPadding = 24.dp
private val BikePanelVerticalPadding = 16.dp
private val BikePanelContentSpacing = 8.dp
private val BikeSpeedSliderHeight = 64.dp
private val BikeSliderWithPaceHeight = 99.dp
private val BikePaceBadgeTopOffset = 36.dp
private val BikePaceBadgeHeight = 63.dp
private val BikePaceBadgeWidthFraction = 147f / 332f
private val BikePaceBadgeCornerRadius = 18.dp
private val BikePaceBadgeTextBottomPadding = 8.dp
private val BikePaceBadgeTextHorizontalPadding = 8.dp
/** The part of the badge below the slider, where its text must fit. */
private val BikePaceBadgeTextHeight =
    BikePaceBadgeHeight - (BikeSpeedSliderHeight - BikePaceBadgeTopOffset) - BikePaceBadgeTextBottomPadding
private val BikePaceBadgeMinFontSize = 6.sp
private val BikeRangeLabelSpacing = 12.dp

/** Keeps a unit such as "km/h" on one line; otherwise a line may break after its slash. */
private fun String.keptTogether() = replace("/", "\u2060/\u2060")

/** Cycling speed preference using the attraction slider's fill and gesture behavior.
 * @param speedKmh Selected whole-number speed in km/h.
 * @param onSpeedChange Requests a new speed; the ViewModel owns bounds and storage.
 * @param scale Responsive size multiplier relative to the 412 px design.
 * @param enabled Whether the user can change speed.
 */
@Composable
internal fun BikeSpeedPanel(speedKmh: Int, onSpeedChange: (Int) -> Unit, scale: Float, enabled: Boolean) {
    val units = LocalDistanceFormat.current
    val miles = units.unit == DistanceUnit.Miles
    Column(Modifier.fillMaxWidth().background(TransitComplementary)
        .padding(horizontal = BikePanelHorizontalPadding * scale, vertical = BikePanelVerticalPadding * scale),
        verticalArrangement = Arrangement.spacedBy(BikePanelContentSpacing * scale)) {
        BandTitle(stringResource(Res.string.bike_speed_with_unit, units.speedSymbol.keptTogether()), TransitWhite, scale)
        Box(Modifier.fillMaxWidth().height(BikeSliderWithPaceHeight * scale)) {
            // Draw the badge first: the slider covers its upper portion, as in PROPER_BIKE_BOXSLIDER.
            Box(Modifier.align(Alignment.TopCenter).offset(y = BikePaceBadgeTopOffset * scale)
                .fillMaxWidth(BikePaceBadgeWidthFraction).height(BikePaceBadgeHeight * scale)
                .clip(RoundedCornerShape(BikePaceBadgeCornerRadius * scale))
                .background(Brush.horizontalGradient(listOf(TransitMain, TransitSelected))),
                contentAlignment = Alignment.BottomCenter) {
                val pace = MainPlannerViewModel.bikePaceLabel(speedKmh)
                val paceText = stringResource(when (pace) {
                    "Slow" -> Res.string.bike_pace_slow
                    "Steady" -> Res.string.bike_pace_steady
                    "Fast" -> Res.string.bike_pace_speedy
                    else -> Res.string.bike_pace_normal
                })
                // Shrinks from 20 sp so the whole "32 - speedy" fits, even with large system text.
                Text(stringResource(Res.string.bike_speed_pace, units.speedNumber(speedKmh.toDouble()), paceText), color = TransitWhite,
                    // The line height follows the shrunk font, so a smaller size really is shorter.
                    fontWeight = FontWeight.Bold, lineHeight = 1.2.em, textAlign = TextAlign.Center, maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = BikePaceBadgeMinFontSize, maxFontSize = 20.sp * scale),
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = BikePaceBadgeTextHorizontalPadding * scale)
                        .padding(bottom = BikePaceBadgeTextBottomPadding * scale)
                        .height(BikePaceBadgeTextHeight * scale)
                        .wrapContentHeight(Alignment.CenterVertically))
            }
            IntensitySlider(scale, speedKmh.toFloat(), { if (it.isFinite()) onSpeedChange(it.roundToInt()) },
                modifier = Modifier.fillMaxWidth().height(BikeSpeedSliderHeight * scale),
                valueRange = MainPlannerViewModel.MIN_BIKE_SPEED_KMH.toFloat()..MainPlannerViewModel.MAX_BIKE_SPEED_KMH.toFloat(),
                label = stringResource(if (miles) Res.string.bike_speed_slider_mph else Res.string.bike_speed_slider),
                valueText = "", enabled = enabled,
                valueFontSizeSp = 26f, roundFilledEnd = true, trackColor = TransitWhite)
        }
        // Each label gets half the row, so with large text they wrap instead of running into each other.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BikeRangeLabelSpacing * scale)) {
            fun bound(kmh: Int) = "${units.speedNumber(kmh.toDouble())}\u00A0${units.speedSymbol.keptTogether()}"
            Text(stringResource(Res.string.bike_slow_range, bound(MainPlannerViewModel.MIN_BIKE_SPEED_KMH)), color = TransitWhite,
                fontSize = 13.sp * scale, modifier = Modifier.weight(1f))
            Text(stringResource(Res.string.bike_fast_range, bound(MainPlannerViewModel.MAX_BIKE_SPEED_KMH)), color = TransitWhite,
                fontSize = 13.sp * scale, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        }
    }
}
