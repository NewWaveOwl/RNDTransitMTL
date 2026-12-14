/*
 * Main author(s): Caio (68%), Artiom (32%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl.View.settings.SettingsContent

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import com.example.rnd_transit_mtl.ui.units.DistanceUnit
import com.example.rnd_transit_mtl.ui.units.LocalDistanceFormat
import com.example.rnd_transit_mtl.ui.units.fromKilometres
import com.example.rnd_transit_mtl.ui.units.toKilometres

/** Wide enough for a speed such as "12.5" and no wider. */
private val SpeedFieldWidth = 76.dp
private val SpeedFieldHeight = 48.dp
private const val SpeedMaxLength = 4

/**
 * A label, then a number box only as wide as a short speed, then the unit (km/h or mph).
 *
 * The box shows and accepts the speed in the chosen unit; the speed itself stays in km/h.
 *
 * @param label Name of the speed, shown on the left.
 * @param speedKmh Speed in km/h, or null while the box doesn't hold a number.
 * @param onSpeedKmhChange Reports the typed speed in km/h, or null when it isn't a number.
 */
@Composable
internal fun SpeedRow(label: String, speedKmh: Double?, onSpeedKmhChange: (Double?) -> Unit) {
    val format = LocalDistanceFormat.current
    val distanceUnit = format.unit
    val unit = format.speedSymbol
    // The text is kept as typed ("5." stays "5.") and only rebuilt when the unit
    // changes or the speed changes from outside, such as when the account loads.
    var text by remember(distanceUnit) { mutableStateOf(speedText(speedKmh, distanceUnit)) }
    LaunchedEffect(speedKmh, distanceUnit) {
        if (parseSpeedKmh(text, distanceUnit) != speedKmh) text = speedText(speedKmh, distanceUnit)
    }
    val shape = RoundedCornerShape(SettingsFieldCornerRadius)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(label, color = TransitComplementary, fontSize = 15.sp, modifier = Modifier.weight(1f))
        BasicTextField(
            value = text,
            onValueChange = { typed ->
                if (isSpeedInput(typed)) {
                    text = typed
                    onSpeedKmhChange(parseSpeedKmh(typed, distanceUnit))
                }
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = TransitComplementary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            cursorBrush = SolidColor(TransitMain),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.width(SpeedFieldWidth).semantics { contentDescription = "$label, $unit" },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .heightIn(min = SpeedFieldHeight)
                        .background(TransitWhite, shape)
                        .border(1.dp, TransitMain, shape)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) { innerTextField() }
            },
        )
        Text(unit, color = TransitComplementary, fontSize = 15.sp)
    }
}

/** Digits with at most one decimal separator (French keyboards type a comma), kept short. */
internal fun isSpeedInput(text: String): Boolean =
    text.length <= SpeedMaxLength &&
        text.all { it.isDigit() || it == '.' || it == ',' } &&
        text.count { it == '.' || it == ',' } <= 1

/** [speedKmh] in [unit], rounded to one decimal without a trailing ".0" ("4.8", "3", "4.2"). */
private fun speedText(speedKmh: Double?, unit: DistanceUnit): String {
    if (speedKmh == null) return ""
    val tenths = kotlin.math.round(unit.fromKilometres(speedKmh) * 10).toLong()
    return if (tenths % 10 == 0L) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
}

/**
 * A range bound in [unit] at the box's one-decimal precision, rounded inwards so that typing
 * it back gives a speed inside the range: 30 km/h shows as "18.6" mph, 1 km/h as "0.7" mph.
 *
 * @param lower Whether this is the lowest allowed speed (rounded up) or the highest (rounded down).
 */
internal fun speedBoundText(boundKmh: Double, unit: DistanceUnit, lower: Boolean): String {
    val tenths = unit.fromKilometres(boundKmh) * 10
    val rounded = if (lower) kotlin.math.ceil(tenths - 1e-9).toLong() else kotlin.math.floor(tenths + 1e-9).toLong()
    return if (rounded % 10 == 0L) "${rounded / 10}" else "${rounded / 10}.${rounded % 10}"
}

/** The typed speed in km/h, or null when [text] isn't a number. */
internal fun parseSpeedKmh(text: String, unit: DistanceUnit): Double? =
    text.replace(',', '.').toDoubleOrNull()?.let(unit::toKilometres)
