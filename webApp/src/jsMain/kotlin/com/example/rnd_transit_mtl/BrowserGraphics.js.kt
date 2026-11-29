package com.example.rnd_transit_mtl

import androidx.compose.ui.ExperimentalComposeUiApi
import org.jetbrains.skiko.wasm.onWasmReady
import org.maplibre.compose.browser.installMaplibreCompose

@OptIn(ExperimentalComposeUiApi::class)
internal actual fun afterBrowserGraphicsReady(content: () -> Unit) {
    onWasmReady {
        installMaplibreCompose()
        content()
    }
}
