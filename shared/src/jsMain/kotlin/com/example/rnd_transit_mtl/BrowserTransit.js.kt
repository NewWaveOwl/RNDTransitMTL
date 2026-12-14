/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.browser.window
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.PortableTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.TransitMapData

internal actual val browserTransitMap: (@Composable (TransitMapData, Modifier) -> Unit)? =
    { data, modifier -> PortableTransitMap(data, modifier, isOffline = { !window.navigator.onLine }) }
