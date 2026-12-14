/*
 * Main author(s): Jimmy (96%)
 * AI-generated: ~50% (source: Jimmy ML4B AI usage summary)
 */

package com.example.rnd_transit_mtl.View.compass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSLog
import platform.Foundation.create
import rnd_transit_mtl.shared.generated.resources.Res

@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
@Composable
internal actual fun rememberCompassSound(): () -> Unit {
    val sound = produceState<AVAudioPlayer?>(null) {
        val bytes = Res.readBytes("files/compass-feedback.wav")
        val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        val player = memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            error.value = null
            if (!AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryAmbient, error = error.ptr)) {
                NSLog("Could not configure compass audio: %@", error.value?.localizedDescription ?: "Unknown error")
                return@memScoped null
            }
            error.value = null
            val player = AVAudioPlayer(data = data, error = error.ptr)
            error.value?.let {
                NSLog("Could not create the compass audio player: %@", it.localizedDescription)
                return@memScoped null
            }
            player
        } ?: return@produceState
        if (!player.prepareToPlay()) NSLog("Could not prepare the compass audio player")
        value = player
        awaitDispose { player.stop() }
    }
    return {
        sound.value?.let { player ->
            player.currentTime = 0.0
            if (!player.play()) NSLog("Could not play the compass chime")
        }
    }
}
