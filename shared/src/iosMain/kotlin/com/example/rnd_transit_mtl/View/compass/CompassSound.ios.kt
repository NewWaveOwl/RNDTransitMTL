package com.example.rnd_transit_mtl.View.compass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSData
import platform.Foundation.create
import rnd_transit_mtl.shared.generated.resources.Res

@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
@Composable
internal actual fun rememberCompassSound(): () -> Unit {
    val sound = produceState<AVAudioPlayer?>(null) {
        val bytes = Res.readBytes("files/compass-feedback.wav")
        val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        val player = AVAudioPlayer(data = data, error = null)
        value = player
        awaitDispose { player.stop() }
    }
    return {
        sound.value?.let { player ->
            player.currentTime = 0.0
            player.play()
        }
    }
}
