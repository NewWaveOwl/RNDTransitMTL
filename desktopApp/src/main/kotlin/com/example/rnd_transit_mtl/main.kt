/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.res.painterResource

/**
 * Launches the shared application in a desktop window.
 */
fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "RND Tranzit MTL",
        icon = painterResource("app_icon.png"),
    ) {
        App(
            achievementPreviewsEnabled = window.javaClass.classLoader.getResource("achievement-preview.debug") != null,
            reduceMotion = rememberDesktopReducedMotion(window),
        )
    }
}
