package com.example.rnd_transit_mtl.View.main.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ViewModels.main.DEFAULT_ROUTE_SHAPE
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.route_shape_puzzled
import rnd_transit_mtl.shared.generated.resources.route_shape_straight
import org.jetbrains.compose.resources.stringResource
import rnd_transit_mtl.shared.generated.resources.*

@Composable
internal fun RouteShapePanel(value: Int, onChange: (Int) -> Unit, enabled: Boolean, scale: Float) {
    Column(
        Modifier.fillMaxWidth().background(TransitComplementary)
            .padding(start = 24.dp * scale, top = 24.dp * scale, end = 24.dp * scale, bottom = 13.dp * scale),
        verticalArrangement = Arrangement.spacedBy(12.dp * scale),
    ) {
        Text(stringResource(Res.string.route_shape), color = TransitWhite, fontWeight = FontWeight.Bold, fontSize = 20.sp * scale, lineHeight = 28.sp * scale, letterSpacing = 0.sp)
        Text(stringResource(Res.string.route_shape_body), color = TransitWhite, fontSize = 15.sp * scale, lineHeight = 21.sp * scale, letterSpacing = 0.sp)
        val shapeState = when {
            value < DEFAULT_ROUTE_SHAPE -> stringResource(Res.string.route_shape_toward_straight, value)
            value > DEFAULT_ROUTE_SHAPE -> stringResource(Res.string.route_shape_toward_puzzled, value)
            else -> stringResource(Res.string.route_shape_default)
        }
        IntensitySlider(
            layoutScale = scale,
            intensity = value.toFloat(),
            onIntensityChange = { onChange(it.roundToInt()) },
            label = stringResource(Res.string.route_shape),
            enabled = enabled,
            roundFilledEnd = true,
            trackColor = TransitWhite,
            minimumFillWidth = 24.dp * scale,
            modifier = Modifier.fillMaxWidth().height(64.dp * scale).alpha(if (enabled) 1f else 0.45f).semantics {
                stateDescription = shapeState
            },
        ) {
            Image(
                painter = painterResource(Res.drawable.route_shape_straight),
                contentDescription = null,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp * scale).size(40.dp * scale),
            )
            Image(
                painter = painterResource(Res.drawable.route_shape_puzzled),
                contentDescription = null,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp * scale).size(40.dp * scale),
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(Res.string.route_shape_straight), color = TransitWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp * scale, lineHeight = 22.sp * scale, letterSpacing = 0.sp)
            Text(stringResource(Res.string.route_shape_puzzled), color = TransitWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp * scale, lineHeight = 22.sp * scale, letterSpacing = 0.sp)
        }
    }
}
