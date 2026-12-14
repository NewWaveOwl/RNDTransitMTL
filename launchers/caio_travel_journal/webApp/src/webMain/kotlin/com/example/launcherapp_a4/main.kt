package com.example.launcherapp_a4

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.window

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
  ExternalUriHandler.onNewUri(window.location.href)

  window.addEventListener("hashchange") {
    ExternalUriHandler.onNewUri(window.location.href)
  }

  window.addEventListener("popstate") {
    ExternalUriHandler.onNewUri(window.location.href)
  }

  ComposeViewport {
    App()
  }
}
