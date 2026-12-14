/*
 * Main author(s): Jimmy (92%)
 * AI-generated: ~50% (source: Jimmy ML4B AI usage summary)
 */

package com.example.rnd_transit_mtl.View.compass

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberCompassSound(): () -> Unit {
    val context = LocalContext.current
    val sound = remember(context) { CompassTone(context.getSystemService(AudioManager::class.java)) }
    DisposableEffect(sound) { onDispose { sound.release() } }
    return sound::play
}

private class CompassTone(private val audio: AudioManager?) {
    private var generator: ToneGenerator? = null

    fun play() {
        val manager = audio ?: return
        val stream = AudioManager.STREAM_MUSIC
        if (manager.ringerMode != AudioManager.RINGER_MODE_NORMAL ||
            manager.isStreamMute(stream) || manager.getStreamVolume(stream) == 0
        ) return
        val tone = generator ?: try {
            ToneGenerator(stream, 35).also { generator = it }
        } catch (_: RuntimeException) {
            return
        }
        tone.startTone(ToneGenerator.TONE_PROP_ACK, 150)
    }

    fun release() {
        generator?.release()
        generator = null
    }
}
