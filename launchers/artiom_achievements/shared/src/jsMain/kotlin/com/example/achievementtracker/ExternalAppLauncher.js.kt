/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

package com.example.achievementtracker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.browser.window
import org.w3c.dom.events.Event

@Composable
internal actual fun rememberExternalAppLauncher(onResult: (String) -> Unit): (TransitAction) -> Unit {
    val latestResult = rememberUpdatedState(onResult)
    DisposableEffect(Unit) {
        fun readResult() {
            val hash = window.location.hash
            if (hash.startsWith("#/callback?result=")) {
                val encoded = hash.substringAfter("result=").substringBefore('&')
                val decoded = decodeURIComponent(encoded)
                latestResult.value(decoded)
                window.history.replaceState(null, "", window.location.pathname)
            }
        }
        readResult()
        val listener: (Event) -> Unit = { readResult() }
        window.addEventListener("hashchange", listener)
        window.addEventListener("popstate", listener)
        onDispose {
            window.removeEventListener("hashchange", listener)
            window.removeEventListener("popstate", listener)
        }
    }
    return { action ->
        window.location.href = when (action) {
            TransitAction.OpenApp -> "http://localhost:8080/"
            TransitAction.ShareStatistics -> "http://localhost:8080/#/achievements/history?sendResult=true"
        }
    }
}

private external fun decodeURIComponent(value: String): String
