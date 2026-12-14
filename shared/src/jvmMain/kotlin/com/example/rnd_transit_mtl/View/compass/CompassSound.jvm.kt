/*
 * Main author(s): Jimmy (95%)
 * AI-generated: ~50% (source: Jimmy ML4B AI usage summary)
 */

package com.example.rnd_transit_mtl.View.compass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext
import rnd_transit_mtl.shared.generated.resources.Res
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip

@Composable
internal actual fun rememberCompassSound(): () -> Unit {
    val sound = produceState<Clip?>(null) {
        val bytes = Res.readBytes("files/compass-feedback.wav")
        withContext(Dispatchers.IO) {
            val clip = runCatching { AudioSystem.getClip() }.getOrNull() ?: return@withContext
            try {
                if (runCatching {
                    AudioSystem.getAudioInputStream(bytes.inputStream()).use { clip.open(it) }
                }.isSuccess) {
                    withContext(Dispatchers.Main) {
                        value = clip
                        awaitCancellation()
                    }
                }
            } finally {
                clip.close()
            }
        }
    }
    return {
        sound.value?.let { clip ->
            clip.stop()
            clip.framePosition = 0
            clip.start()
        }
    }
}
