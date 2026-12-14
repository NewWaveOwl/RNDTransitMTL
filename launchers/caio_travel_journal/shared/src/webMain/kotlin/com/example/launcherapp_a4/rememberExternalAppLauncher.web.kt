package com.example.launcherapp_a4

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import kotlinx.browser.window
@Composable
actual fun rememberExternalAppLauncher(
  onResult: ((String) -> Unit)?
): (uri: String) -> Unit {
  if (onResult != null) {
    // Attach to ExternalUriHandler so cached cold-load URLs from main.kt are delivered immediately
    DisposableEffect(Unit) {
      ExternalUriHandler.listener = { callbackUri ->
         if (callbackUri.contains("result=")) {
           val extractedResult = callbackUri.substringAfter("result=")
             .substringBefore("&")
             .replace("%20", " ")
           onResult(extractedResult)
         }
      }
      onDispose {
         ExternalUriHandler.listener = null
      }
    }
  }
  // Translate example:// to http://localhost:8080/#/ and open
  return { uri ->
    val webUrl = uri.replace("rndtransit://launch/", "http://localhost:8080/#/")
    window.open(webUrl, "_blank")
  }
}
