package com.example.rnd_transit_mtl

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeUIViewController
import com.example.rnd_transit_mtl.data.location.LocalBackgroundTracking
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.ProvideMobileTransitMap
import com.example.rnd_transit_mtl.ui.global_ui_ellements.map.rememberIosPlannerMapSession

private const val MapStyleUrl = "https://tiles.openfreemap.org/styles/liberty"

/** Hosts the shared mobile application in UIKit. */
fun MainViewController(generationEndpoint: String, generationRequiresAuth: Boolean, showStartup: Boolean) =
    ComposeUIViewController {
        val session = rememberIosPlannerMapSession()
        var mapReady by remember { mutableStateOf(false) }
        CompositionLocalProvider(LocalBackgroundTracking provides session) {
            ProvideMobileTransitMap(
                styleUrl = MapStyleUrl,
                session = session,
                compassHeadings = session.headings,
                onMapReady = { mapReady = true },
            ) {
                Box(Modifier.fillMaxSize()) {
                    App(
                        generationEndpoint = generationEndpoint.takeIf { it.isNotBlank() },
                        generationRequiresAuth = generationRequiresAuth,
                    )
                    if (showStartup) AnimatedStartupOverlay(readyToReveal = { mapReady })
                }
            }
        }
    }
