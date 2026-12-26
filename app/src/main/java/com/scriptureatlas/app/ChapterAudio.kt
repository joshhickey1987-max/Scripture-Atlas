package com.scriptureatlas.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import java.util.Locale

@Composable
internal fun ChapterAudio(
    bookName: String,
    chapter: Int,
    verses: List<Verse>,
    translation: Translation,
    onSpeakingVerse: (Int?) -> Unit = {}
) {
    if (translation != Translation.BSB) {
        DeviceChapterAudio(verses, onSpeakingVerse)
        return
    }
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("reader", 0) }
    var voice by remember {
        mutableStateOf(
            prefs.getString("narrator", null)
                ?: if (prefs.getBoolean("device_voice", false)) "DEVICE" else Narrator.SOUER.name
        )
    }
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.weight(1f)) {
            key(voice) {
                val narrator = Narrator.entries.find { it.name == voice }
                if (narrator == null) DeviceChapterAudio(verses, onSpeakingVerse)
                else {
                    LaunchedEffect(Unit) { onSpeakingVerse(null) }
                    RecordedChapter(bookName, chapter, narrator)
                }
            }
        }
        Box {
            TextButton(onClick = { menu = true }) { Text("Voice") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                val choices = Narrator.entries.map { it.name to (it.label + " · streaming") } +
                    ("DEVICE" to "Device Voice · offline")
                choices.forEach { (id, title) ->
                    DropdownMenuItem(
                        text = { Text(if (voice == id) "✓ " + title else title) },
                        onClick = {
                            voice = id
                            prefs.edit().putString("narrator", id).apply()
                            menu = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceChapterAudio(verses: List<Verse>, onSpeakingVerse: (Int?) -> Unit) {
    val context = LocalContext.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val lifecycle = (LocalActivity.current as? ComponentActivity)?.lifecycle
    val verseCallback by rememberUpdatedState(onSpeakingVerse)
    var status by remember { mutableIntStateOf(0) }
    var speaking by remember { mutableStateOf(false) }
    var engine by remember { mutableStateOf<TextToSpeech?>(null) }

    val focusRequest = remember(audioManager) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                    engine?.stop()
                    speaking = false
                    verseCallback(null)
                }
            }
            .build()
    }

    DisposableEffect(context, lifecycle) {
        lateinit var speech: TextToSpeech
        speech = TextToSpeech(context) { result -> status = if (result == TextToSpeech.SUCCESS) 1 else -1 }
        speech.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                speaking = true
                verseCallback(utteranceId?.toIntOrNull())
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == verses.lastOrNull()?.id?.toString()) {
                    speaking = false
                    verseCallback(null)
                    audioManager?.abandonAudioFocusRequest(focusRequest)
                }
            }

            @Deprecated("Deprecated in Android API")
            override fun onError(utteranceId: String?) {
                speaking = false
                verseCallback(null)
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                speaking = false
                verseCallback(null)
            }
        })
        engine = speech
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                speech.stop()
                speaking = false
                verseCallback(null)
                audioManager?.abandonAudioFocusRequest(focusRequest)
            }
        }
        val noisyReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                    speech.stop()
                    speaking = false
                    verseCallback(null)
                }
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
            speech.stop()
            speech.shutdown()
            verseCallback(null)
            audioManager?.abandonAudioFocusRequest(focusRequest)
        }
    }

    TextButton(enabled = status == 1 && verses.isNotEmpty(), onClick = {
        val speech = engine ?: return@TextButton
        if (speaking || speech.isSpeaking) {
            speech.stop()
            speaking = false
            verseCallback(null)
            audioManager?.abandonAudioFocusRequest(focusRequest)
        } else {
            val localVoice = speech.voices.orEmpty().asSequence()
                .filter {
                    it.locale.language == "en" && !it.isNetworkConnectionRequired &&
                        TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
                }
                .sortedWith(
                    compareByDescending<android.speech.tts.Voice> { it.locale == Locale.US }
                        .thenByDescending { it.quality }.thenBy { it.name }
                )
                .firstOrNull()
            if (localVoice == null || speech.setVoice(localVoice) != TextToSpeech.SUCCESS) {
                status = -1
                return@TextButton
            }
            audioManager?.requestAudioFocus(focusRequest)
            speaking = true
            verses.forEachIndexed { index, verse ->
                speech.speak(
                    verse.text,
                    if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                    null,
                    verse.id.toString()
                )
            }
        }
    }) {
        Text(when {
            status == -1 -> "Install an offline English voice in Android settings"
            status != 1 -> "Opening speech engine…"
            speaking -> "Stop Device Voice"
            else -> "Listen · Device Voice"
        })
    }
}
