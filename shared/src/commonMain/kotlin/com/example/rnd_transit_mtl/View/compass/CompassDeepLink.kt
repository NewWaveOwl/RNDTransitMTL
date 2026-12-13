package com.example.rnd_transit_mtl.View.compass

import androidx.compose.runtime.Composable
import com.example.rnd_transit_mtl.ui.theme.RNDTransitTheme

/** Opens the shared Compass destination directly from an external launcher. */
@Composable
fun CompassDeepLink(onReturnHeading: (Double?) -> Unit) {
    RNDTransitTheme {
        CompassScreen(onReturnHeading = onReturnHeading)
    }
}
