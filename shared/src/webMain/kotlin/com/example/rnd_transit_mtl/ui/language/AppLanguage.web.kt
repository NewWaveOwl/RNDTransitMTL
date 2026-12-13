package com.example.rnd_transit_mtl.ui.language

// Defined in webApp's language.js: makes navigator.languages report the chosen language.
private external fun rndSetAppLanguage(tag: String?)

internal actual fun applyPlatformLanguage(tag: String?) {
    rndSetAppLanguage(tag)
}
