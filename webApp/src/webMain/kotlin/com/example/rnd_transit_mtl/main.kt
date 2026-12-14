/*
 * Main author(s): Artiom (72%)
 * AI-generated: [to confirm]
 */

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
    val compassRemoteOrigin = companionOrigin("compass-remote-origin")
    val travelJournalOrigin = companionOrigin("travel-journal-origin")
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
                travelJournalOrigin = travelJournalOrigin,
            )
        }
    }
}

/**
 * A companion site's HTTPS origin from the served page's `<meta name=...>` tag.
 * Local debug builds on loopback use port 8081, where the companions run during development.
 */
private fun companionOrigin(metaName: String): String? =
    document.querySelector("meta[name=$metaName]")?.getAttribute("content")?.trim()?.takeIf {
        Regex("""https://[A-Za-z0-9.-]+(:[0-9]{1,5})?/?""").matches(it)
    } ?: if (browserDebugBuild() && window.location.hostname in listOf("localhost", "127.0.0.1", "[::1]")) {
        "${window.location.protocol}//${window.location.hostname}:8081"
    } else null

internal expect fun afterBrowserGraphicsReady(content: () -> Unit)
internal expect fun browserDebugBuild(): Boolean
