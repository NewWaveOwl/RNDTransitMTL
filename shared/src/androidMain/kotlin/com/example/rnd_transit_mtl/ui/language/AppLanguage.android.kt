/*
 * Main author(s): Caio (100%)
 * AI-generated: ~65% (source: ML4B decision log M4B-A3)
 */

package com.example.rnd_transit_mtl.ui.language

import java.util.Locale

// Compose reads LocaleList.getDefault(), which follows Locale.setDefault.
private val deviceLocale: Locale = Locale.getDefault()

internal actual fun applyPlatformLanguage(tag: String?) {
    Locale.setDefault(if (tag == null) deviceLocale else Locale.forLanguageTag(tag))
}
