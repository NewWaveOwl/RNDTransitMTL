package com.example.rnd_transit_mtl

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    val configuredRemote = document.querySelector("meta[name=compass-remote-origin]")?.getAttribute("content")?.trim()
    val compassRemoteOrigin = configuredRemote?.takeIf {
        Regex("""https://[A-Za-z0-9.-]+(:[0-9]{1,5})?/?""").matches(it)
    } ?: if (browserDebugBuild() && window.location.hostname in listOf("localhost", "127.0.0.1", "[::1]")) {
        "${window.location.protocol}//${window.location.hostname}:8081"
    } else null
    afterBrowserGraphicsReady {
        ComposeViewport(app) {
            val preference = remember { window.matchMedia("(prefers-reduced-motion: reduce)") }
            var reduceMotion by remember { mutableStateOf(preference.matches) }
            DisposableEffect(preference) {
                val listener: (org.w3c.dom.events.Event) -> Unit = { reduceMotion = preference.matches }
                preference.addEventListener("change", listener)
                onDispose { preference.removeEventListener("change", listener) }
            }
            BrowserApp(
                generationEndpoint = "${window.location.origin}/v1/trips/generate",
                achievementPreviewsEnabled = browserDebugBuild(),
                reduceMotion = reduceMotion,
                compassRemoteOrigin = compassRemoteOrigin,
            )
        }
    }
}

internal expect fun afterBrowserGraphicsReady(content: () -> Unit)
internal expect fun browserDebugBuild(): Boolean
