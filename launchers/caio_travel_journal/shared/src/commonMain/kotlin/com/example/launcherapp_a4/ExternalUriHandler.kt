package com.example.launcherapp_a4

object ExternalUriHandler {
  // Stores a URI if it arrives before the UI listener is attached
  private var cached: String? = null
  var listener: ((uri: String) -> Unit)? = null
    set(value) {
      field = value
      if (value != null) {
        // Immediately deliver any cached URI once the listener is ready
        cached?.let { value.invoke(it) }
        cached = null
      }
    }
  // Called by platform entry points (Desktop main, Web window, etc.) when a URI arrives
  fun onNewUri(uri: String) {
    cached = uri
    listener?.let {
      it.invoke(uri)
      cached = null
    }
  }
}
