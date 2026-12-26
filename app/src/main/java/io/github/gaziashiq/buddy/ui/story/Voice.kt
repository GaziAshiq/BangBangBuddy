package io.github.gaziashiq.buddy.ui.story

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import android.widget.Toast
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.ui.AppIcon
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.tr
import java.io.IOException

private enum class VoiceState { SILENT, LOADING, SPEAKING }

/** Plays the hero's line from [address]. Leaving the page or the app stops it. */
@Composable
fun VoiceButton(address: String, hero: String) {
    var state by remember(address) { mutableStateOf(VoiceState.SILENT) }
    var player by remember(address) { mutableStateOf<MediaPlayer?>(null) }
    val context = LocalContext.current
    val failed = tr("Could not play the voice. Check your internet.", "গলা শোনানো গেল না। Internet আছে কিনা দেখো।")
    fun stop() {
        player?.release()
        player = null
        state = VoiceState.SILENT
    }
    fun fail() {
        stop()
        Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
    }
    fun play() {
        state = VoiceState.LOADING
        player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),
            )
            setOnPreparedListener { state = VoiceState.SPEAKING; it.start() }
            setOnCompletionListener { stop() }
            setOnErrorListener { _, _, _ -> fail(); true }
        }
        try {
            player?.setDataSource(address)
            player?.prepareAsync()
        } catch (_: IOException) {
            fail()
        }
    }
    DisposableEffect(address) { onDispose { player?.release() } }
    LifecycleStartEffect(address) { onStopOrDispose { stop() } }

    IconButton({ if (state == VoiceState.SILENT) play() else stop() }, Modifier.background(Palette.Night.copy(alpha = 0.6f), CircleShape)) {
        if (state == VoiceState.LOADING) CircularProgressIndicator(Modifier.size(22.dp), Palette.Sunrise, 2.dp)
        else AppIcon(
            R.drawable.ic_sound,
            if (state == VoiceState.SPEAKING) tr("Stop the voice", "গলা থামাও") else tr("Hear $hero", "$hero-এর গলা শোনো"),
            if (state == VoiceState.SPEAKING) Palette.Sunrise else Palette.Moonlight,
        )
    }
}
