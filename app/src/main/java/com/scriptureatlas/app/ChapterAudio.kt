package com.scriptureatlas.app

import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.foundation.layout.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Composable
internal fun ChapterAudio(bookName: String, chapter: Int, verses: List<Verse>, translation: Translation) {
    if (translation != Translation.BSB) {
        DeviceChapterAudio(verses)
        return
    }
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("reader", 0) }
    var voice by remember {
        mutableStateOf(prefs.getString("narrator", null)
            ?: if (prefs.getBoolean("device_voice", false)) "DEVICE" else Narrator.SOUER.name)
    }
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.weight(1f)) {
            key(voice) {
                val narrator = Narrator.entries.find { it.name == voice }
                if (narrator == null) DeviceChapterAudio(verses)
                else RecordedChapter(bookName, chapter, narrator)
            }
        }
        Box {
            TextButton(onClick = { menu = true }) { Text("Voice") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                val choices = Narrator.entries.map { it.name to (it.label + " · streaming") } +
                    ("DEVICE" to "Device Voice · offline")
                choices.forEach { (id, title) ->
                    DropdownMenuItem(text = { Text(if (voice == id) "✓ " + title else title) },
                        onClick = {
                            voice = id
                            prefs.edit().putString("narrator", id).apply()
                            menu = false
                        })
                }
            }
        }
    }
}

@Composable
private fun DeviceChapterAudio(verses: List<Verse>) {
    val context = LocalContext.current
    val lifecycle = (LocalActivity.current as? ComponentActivity)?.lifecycle
    var status by remember { mutableIntStateOf(0) }
    var engine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context, lifecycle) {
        val speech = TextToSpeech(context) { result -> status = if (result == TextToSpeech.SUCCESS) 1 else -1 }
        engine = speech
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) speech.stop()
        }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            speech.stop()
            speech.shutdown()
        }
    }
    TextButton(enabled = status == 1, onClick = {
        val speech = engine ?: return@TextButton
        if (speech.isSpeaking) speech.stop()
        else {
            val localVoice = speech.voices.orEmpty().asSequence()
                .filter { it.locale.language == "en" && !it.isNetworkConnectionRequired &&
                    TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty() }
                .sortedWith(compareByDescending<android.speech.tts.Voice> { it.locale == Locale.US }
                    .thenByDescending { it.quality }.thenBy { it.name })
                .firstOrNull()
            if (localVoice == null || speech.setVoice(localVoice) != TextToSpeech.SUCCESS) {
                status = -1
                return@TextButton
            }
            verses.forEachIndexed { index, verse ->
                speech.speak(verse.text, if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                    null, verse.id.toString())
            }
        }
    }) {
        Text(when (status) {
            1 -> "Play / Stop Chapter Audio"
            -1 -> "Install an offline English voice in Android settings"
            else -> "Opening speech engine…"
        })
    }
}
