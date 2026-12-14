/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
internal actual fun browserDebugBuild(): Boolean =
    js("typeof RND_ACHIEVEMENT_DEBUG !== 'undefined' && RND_ACHIEVEMENT_DEBUG")

internal actual fun afterBrowserGraphicsReady(content: () -> Unit) = content()
