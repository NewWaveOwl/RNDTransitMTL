/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl

import androidx.compose.ui.ExperimentalComposeUiApi
import org.jetbrains.skiko.wasm.onWasmReady
import org.maplibre.compose.browser.installMaplibreCompose

internal actual fun browserDebugBuild(): Boolean =
    js("typeof RND_ACHIEVEMENT_DEBUG !== 'undefined' && RND_ACHIEVEMENT_DEBUG")

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun afterBrowserGraphicsReady(content: () -> Unit) {
    onWasmReady {
        installMaplibreCompose()
        content()
    }
}
