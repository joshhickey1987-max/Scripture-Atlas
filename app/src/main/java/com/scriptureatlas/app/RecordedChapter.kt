package com.scriptureatlas.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

internal enum class Narrator(val label: String, val folder: String, val fileSuffix: String) {
    SOUER("Bob Souer", "souer", ""),
    HAYS("Barry Hays", "hays", "_H"),
    GILBERT("Jordan Scott Gilbert", "gilbert", "_G")
}

internal fun recordingManifest(bookName: String, chapter: Int, narrator: Narrator = Narrator.SOUER): String {
    val book = if (bookName == "Psalm") "psalms" else bookName.lowercase(Locale.ROOT).replace(" ", "")
    return "https://biblehub.com/audio/player/timing_" + narrator.folder + "/" + book + "_" + chapter + ".json"
}

internal fun recordingUrl(filename: String, narrator: Narrator = Narrator.SOUER): String {
    require(Regex("BSB_[0-9]{2}_[A-Za-z0-9]+_[0-9]{3}" + narrator.fileSuffix + "\\.mp3").matches(filename))
    return "https://openbible.com/audio/" + narrator.folder + "/" + filename
}

private suspend fun resolveRecording(bookName: String, chapter: Int, narrator: Narrator): String = withContext(Dispatchers.IO) {
    val connection = URL(recordingManifest(bookName, chapter, narrator)).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 8_000
        connection.readTimeout = 8_000
        val manifest = connection.inputStream.bufferedReader().use { it.readText() }
        recordingUrl(JSONObject(manifest).getString("audio"), narrator)
    } finally {
        connection.disconnect()
    }
}

private enum class Playback { IDLE, BUFFERING, PLAYING, PAUSED, FAILED }

private val playbackSpeeds = listOf(0.85f, 1.0f, 1.25f, 1.5f)

private fun formatDuration(ms: Int): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
}

@Composable
internal fun RecordedChapter(bookName: String, chapter: Int, narrator: Narrator) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("reader", 0) }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    var state by remember { mutableStateOf(Playback.IDLE) }
    var requested by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var speed by remember { mutableFloatStateOf(prefs.getFloat("audio_speed", 1.0f).takeIf { it in playbackSpeeds } ?: 1.0f) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }
    val lifecycle = (LocalActivity.current as? ComponentActivity)?.lifecycle

    fun pauseIfPlaying() {
        when (state) {
            Playback.PLAYING -> {
                try { player?.pause() } catch (_: IllegalStateException) {}
                state = Playback.PAUSED
            }
            Playback.BUFFERING -> {
                requested = false
                state = Playback.IDLE
            }
            else -> Unit
        }
    }

    val focusRequest = remember(audioManager) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS ||
                    change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT ||
                    change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK
                ) {
                    pauseIfPlaying()
                }
            }
            .build()
    }

    DisposableEffect(context, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                pauseIfPlaying()
                audioManager?.abandonAudioFocusRequest(focusRequest)
            }
        }
        val noisyReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) pauseIfPlaying()
            }
        }
        val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(noisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(noisyReceiver, filter)
        }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            try { context.unregisterReceiver(noisyReceiver) } catch (_: IllegalArgumentException) {}
            audioManager?.abandonAudioFocusRequest(focusRequest)
        }
    }

    LaunchedEffect(state, player) {
        while (state == Playback.PLAYING) {
            val active = player
            if (active != null) {
                try {
                    positionMs = active.currentPosition
                    durationMs = active.duration.coerceAtLeast(0)
                } catch (_: IllegalStateException) {
                }
            }
            delay(500)
        }
    }

    // A request owns its player until it is canceled, completes, or leaves the reader.
    LaunchedEffect(requested, bookName, chapter) {
        if (!requested) {
            positionMs = 0
            durationMs = 0
            return@LaunchedEffect
        }
        state = Playback.BUFFERING
        var ownedPlayer: MediaPlayer? = null
        try {
            val source = resolveRecording(bookName, chapter, narrator)
            val media = MediaPlayer().also { ownedPlayer = it }
            player = media
            media.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            media.setOnPreparedListener {
                if (requested && player === it) {
                    audioManager?.requestAudioFocus(focusRequest)
                    try { it.playbackParams = it.playbackParams.setSpeed(speed) } catch (_: Exception) {}
                    durationMs = it.duration.coerceAtLeast(0)
                    it.start()
                    state = Playback.PLAYING
                }
            }
            media.setOnCompletionListener {
                if (player === it) {
                    state = Playback.IDLE
                    requested = false
                    positionMs = 0
                    audioManager?.abandonAudioFocusRequest(focusRequest)
                }
            }
            media.setOnErrorListener { failed, _, _ ->
                if (player === failed) {
                    state = Playback.FAILED
                    requested = false
                    audioManager?.abandonAudioFocusRequest(focusRequest)
                }
                true
            }
            media.setDataSource(source)
            media.prepareAsync()
            delay(25_000)
            if (state == Playback.BUFFERING) {
                state = Playback.FAILED
                requested = false
            }
            kotlinx.coroutines.awaitCancellation()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            state = Playback.FAILED
            requested = false
        } finally {
            if (player === ownedPlayer) player = null
            ownedPlayer?.release()
            audioManager?.abandonAudioFocusRequest(focusRequest)
        }
    }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                when (state) {
                    Playback.PLAYING -> {
                        try { player?.pause() } catch (_: IllegalStateException) {}
                        state = Playback.PAUSED
                        audioManager?.abandonAudioFocusRequest(focusRequest)
                    }
                    Playback.PAUSED -> {
                        audioManager?.requestAudioFocus(focusRequest)
                        try {
                            player?.playbackParams = player?.playbackParams?.setSpeed(speed) ?: return@TextButton
                            player?.start()
                            state = Playback.PLAYING
                        } catch (_: Exception) {
                            state = Playback.FAILED
                        }
                    }
                    Playback.BUFFERING -> {
                        requested = false
                        state = Playback.IDLE
                    }
                    Playback.IDLE, Playback.FAILED -> {
                        state = Playback.BUFFERING
                        requested = true
                    }
                }
            }) {
                Text(when (state) {
                    Playback.IDLE -> "Play Chapter · " + narrator.label
                    Playback.BUFFERING -> "Loading narration… Cancel"
                    Playback.PLAYING -> "Pause Narration"
                    Playback.PAUSED -> "Resume Narration"
                    Playback.FAILED -> "Retry Narration"
                })
            }
            if (state == Playback.PLAYING || state == Playback.PAUSED) {
                TextButton(onClick = {
                    val next = playbackSpeeds[(playbackSpeeds.indexOf(speed) + 1) % playbackSpeeds.size]
                    speed = next
                    prefs.edit().putFloat("audio_speed", next).apply()
                    if (state == Playback.PLAYING) {
                        try { player?.let { it.playbackParams = it.playbackParams.setSpeed(next) } } catch (_: Exception) {}
                    }
                }) {
                    Text(String.format(Locale.ROOT, "%.2g×", speed))
                }
            }
        }
        if ((state == Playback.PLAYING || state == Playback.PAUSED) && durationMs > 0) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(formatDuration(positionMs), style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = positionMs.coerceIn(0, durationMs).toFloat(),
                    onValueChange = { target ->
                        positionMs = target.toInt()
                        try { player?.seekTo(positionMs) } catch (_: IllegalStateException) {}
                    },
                    valueRange = 0f..durationMs.toFloat(),
                    modifier = Modifier.weight(1f)
                )
                Text(formatDuration(durationMs), style = MaterialTheme.typography.labelSmall)
            }
        }
        if (state == Playback.FAILED) {
            Text(
                "Recording unavailable. Check your connection or switch to Natural Female Voice.",
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
