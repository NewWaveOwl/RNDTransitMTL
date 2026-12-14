/*
 * Main author(s): Caio (100%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3)
 */

package com.example.rnd_transit_mtl.ui.language

// Defined in webApp's language.js: makes navigator.languages report the chosen language.
private external fun rndSetAppLanguage(tag: String?)

internal actual fun applyPlatformLanguage(tag: String?) {
    rndSetAppLanguage(tag)
}
