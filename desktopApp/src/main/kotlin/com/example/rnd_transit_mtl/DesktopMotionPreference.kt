/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

package com.example.rnd_transit_mtl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sun.jna.Function
import com.sun.jna.NativeLibrary
import com.sun.jna.Platform
import com.sun.jna.ptr.IntByReference
import java.awt.Window
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun rememberDesktopReducedMotion(window: Window): Boolean {
    var revision by remember(window) { mutableIntStateOf(0) }
    DisposableEffect(window) {
        val listener = object : WindowAdapter() {
            override fun windowGainedFocus(event: WindowEvent) { revision++ }
        }
        window.addWindowFocusListener(listener)
        onDispose { window.removeWindowFocusListener(listener) }
    }
    return produceState(false, window, revision) {
        value = withContext(Dispatchers.IO) { desktopReducedMotion() }
    }.value
}

private const val GetClientAreaAnimation = 0x1042

private val windowsMotionQuery by lazy {
    NativeLibrary.getInstance("user32").getFunction("SystemParametersInfoW", Function.ALT_CONVENTION)
}

private fun desktopReducedMotion(): Boolean = runCatching {
    when {
        Platform.isWindows() -> {
            val enabled = IntByReference()
            windowsMotionQuery.invokeInt(arrayOf(GetClientAreaAnimation, 0, enabled, 0)) != 0 && enabled.value == 0
        }
        Platform.isMac() -> readPreference("/usr/bin/defaults", "read", "com.apple.universalaccess", "reduceMotion") == "1"
        Platform.isLinux() -> readPreference("gsettings", "get", "org.gnome.desktop.interface", "enable-animations") == "false"
        else -> false
    }
}.getOrDefault(false)

private fun readPreference(vararg command: String): String? {
    val process = ProcessBuilder(*command).redirectErrorStream(true).start()
    try {
        if (!process.waitFor(750, TimeUnit.MILLISECONDS) || process.exitValue() != 0) return null
        return process.inputStream.bufferedReader().use { it.readText().trim() }
    } finally {
        process.destroy()
    }
}
