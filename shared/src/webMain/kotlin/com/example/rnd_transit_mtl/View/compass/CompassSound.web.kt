/*
 * Main author(s): Jimmy (95%)
 * AI-generated: ~50% (source: Jimmy ML4B AI usage summary)
 */

@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.example.rnd_transit_mtl.View.compass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.js.JsAny

@Composable
internal actual fun rememberCompassSound(): () -> Unit {
    var audio by remember { mutableStateOf<JsAny?>(null) }
    DisposableEffect(Unit) {
        val browserAudio = createCompassAudio()
        audio = browserAudio
        onDispose {
            audio = null
            controlCompassAudio(browserAudio, true)
        }
    }
    return { audio?.let { controlCompassAudio(it, false) } }
}

@JsFun("""
() => {
    var AudioContextClass = globalThis.AudioContext || globalThis.webkitAudioContext;
    if (!AudioContextClass) return function () {};
    var context;
    function unlock() {
        try {
            if (!context) context = new AudioContextClass();
            if (context.state !== "running") context.resume().catch(function () {});
        } catch (_) {}
    }
    var gestures = ["pointerup", "keydown", "click"];
    gestures.forEach(function (event) { document.addEventListener(event, unlock, true); });
    return function (dispose) {
        if (dispose) {
            gestures.forEach(function (event) { document.removeEventListener(event, unlock, true); });
            if (context) context.close().catch(function () {});
            return;
        }
        if (!context || context.state !== "running") return;
        var start = context.currentTime;
        var oscillator = context.createOscillator();
        var gain = context.createGain();
        oscillator.frequency.setValueAtTime(660, start);
        oscillator.frequency.setValueAtTime(880, start + 0.065);
        gain.gain.setValueAtTime(0, start);
        gain.gain.linearRampToValueAtTime(0.14, start + 0.012);
        gain.gain.linearRampToValueAtTime(0, start + 0.15);
        oscillator.connect(gain);
        gain.connect(context.destination);
        oscillator.start(start);
        oscillator.stop(start + 0.15);
    };
}
""")
private external fun createCompassAudio(): JsAny

@JsFun("(audio, dispose) => audio(dispose)")
private external fun controlCompassAudio(audio: JsAny, dispose: Boolean)
