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
    val endpoint = document.querySelector("meta[name=trip-generation-endpoint]")?.getAttribute("content")
        ?.trim()?.takeIf { it.isNotEmpty() } ?: "${window.location.origin}/v1/trips/generate"
    afterBrowserGraphicsReady {
        ComposeViewport {
            BrowserApp(generationEndpoint = endpoint)
        }
    }
}

internal expect fun afterBrowserGraphicsReady(content: () -> Unit)
