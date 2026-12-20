package com.scriptureatlas.app

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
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

@Composable
internal fun RecordedChapter(bookName: String, chapter: Int, narrator: Narrator) {
    var state by remember { mutableStateOf(Playback.IDLE) }
    var requested by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    val lifecycle = (LocalActivity.current as? ComponentActivity)?.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                when (state) {
                    Playback.PLAYING -> {
                        player?.pause()
                        state = Playback.PAUSED
                    }
                    Playback.BUFFERING -> {
                        requested = false
                        state = Playback.IDLE
                    }
                    else -> Unit
                }
            }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }

    // A request owns its player until it is canceled, completes, or leaves the reader.
    LaunchedEffect(requested, bookName, chapter) {
        if (!requested) return@LaunchedEffect
        state = Playback.BUFFERING
        var ownedPlayer: MediaPlayer? = null
        try {
            val source = resolveRecording(bookName, chapter, narrator)
            val media = MediaPlayer().also { ownedPlayer = it }
            player = media
            media.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build())
            media.setOnPreparedListener {
                if (requested && player === it) {
                    it.start()
                    state = Playback.PLAYING
                }
            }
            media.setOnCompletionListener {
                if (player === it) {
                    state = Playback.IDLE
                    requested = false
                }
            }
            media.setOnErrorListener { failed, _, _ ->
                if (player === failed) {
                    state = Playback.FAILED
                    requested = false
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
        }
    }

    Column {
        TextButton(onClick = {
            when (state) {
                Playback.PLAYING -> {
                    player?.pause()
                    state = Playback.PAUSED
                }
                Playback.PAUSED -> {
                    player?.start()
                    state = Playback.PLAYING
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
        if (state == Playback.FAILED) {
            Text("Recording unavailable. Check your connection or choose Device voice.",
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

