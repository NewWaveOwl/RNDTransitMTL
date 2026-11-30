package com.example.rnd_transit_mtl

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document
import kotlinx.browser.window

/**
 * Mounts the shared transit application in the browser Compose viewport.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val app = document.getElementById("web-app") ?: return
    afterBrowserGraphicsReady {
        ComposeViewport(app) {
            BrowserApp(generationEndpoint = "${window.location.origin}/v1/trips/generate")
        }
    }
}

internal expect fun afterBrowserGraphicsReady(content: () -> Unit)
