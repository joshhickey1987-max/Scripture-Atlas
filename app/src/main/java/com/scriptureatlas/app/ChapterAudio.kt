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
import android.speech.tts.Voice
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.texttospeech.SpeechSynthesis
import com.google.mlkit.genai.texttospeech.SpeechSynthesizer
import com.google.mlkit.genai.texttospeech.SpeechSynthesizerOptions
import com.google.mlkit.genai.texttospeech.SpeechSynthesizerRequest
import com.google.mlkit.genai.texttospeech.SpeechSynthesizerResponse
import com.google.mlkit.genai.texttospeech.VoiceInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

internal data class VerseSpan(val verseId: Int, val startOffset: Int, val endOffset: Int)

internal data class SpeechChunk(
    val text: String,
    val spans: List<VerseSpan>
) {
    fun verseIdAt(charOffset: Int): Int? =
        spans.firstOrNull { charOffset in it.startOffset..it.endOffset }?.verseId
            ?: spans.firstOrNull()?.verseId
}

/**
 * Joins adjacent verses into smooth natural sentence/paragraph chunks so narration flows
 * smoothly across verse boundaries without artificial pauses mid-sentence.
 */
internal fun buildSpeechChunks(verses: List<Verse>, targetLength: Int = 460): List<SpeechChunk> {
    if (verses.isEmpty()) return emptyList()
    val chunks = mutableListOf<SpeechChunk>()
    val currentText = StringBuilder()
    val currentSpans = mutableListOf<VerseSpan>()

    fun flush() {
        if (currentText.isNotEmpty()) {
            chunks.add(SpeechChunk(currentText.toString(), currentSpans.toList()))
            currentText.clear()
            currentSpans.clear()
        }
    }

    for (verse in verses) {
        val clean = verse.text.trim()
        if (clean.isEmpty()) continue
        if (currentText.isNotEmpty()) currentText.append(' ')
        val start = currentText.length
        currentText.append(clean)
        val end = currentText.length
        currentSpans.add(VerseSpan(verse.id, start, end))

        val endsSentence = clean.endsWith(".") || clean.endsWith("!") || clean.endsWith("?") ||
            clean.endsWith(".”") || clean.endsWith("!”") || clean.endsWith("?”") ||
            clean.endsWith(".\"") || clean.endsWith("!\"") || clean.endsWith("?\"")
        if (currentText.length >= targetLength && endsSentence) {
            flush()
        } else if (currentText.length >= targetLength + 240) {
            flush()
        }
    }
    flush()
    return chunks
}

private val preferredFemaleVoiceTokens = listOf(
    "sfg", "tpc", "tpf", "iob", "iog", "sfb", "female", "f00", "f01", "f02", "f03", "f04"
)

private val knownMaleVoiceTokens = listOf(
    "tpd", "iom", "iol", "sfd", "male", "m00", "m01", "m02"
)

private fun scoreFemaleEnglishVoice(voice: Voice): Int {
    val name = voice.name.lowercase(Locale.ROOT)
    var score = 0
    if (voice.locale == Locale.US) score += 120
    else if (voice.locale.language == "en") score += 40
    if (!voice.isNetworkConnectionRequired) score += 80
    score += when {
        voice.quality >= Voice.QUALITY_VERY_HIGH -> 100
        voice.quality >= Voice.QUALITY_HIGH -> 70
        voice.quality >= Voice.QUALITY_NORMAL -> 30
        else -> 0
    }
    if (preferredFemaleVoiceTokens.any { it in name }) score += 160
    if (knownMaleVoiceTokens.any { it in name }) score -= 120
    if ("network" in name) score -= 40
    if ("local" in name) score += 35
    return score
}

private fun friendlyVoiceName(voice: Voice, index: Int): String {
    val name = voice.name.lowercase(Locale.ROOT)
    val region = when (voice.locale.country.uppercase(Locale.ROOT)) {
        "US" -> "US"
        "GB" -> "UK"
        "AU" -> "AU"
        else -> voice.locale.language.uppercase(Locale.ROOT)
    }
    val style = when {
        preferredFemaleVoiceTokens.any { it in name } -> "Warm Female"
        knownMaleVoiceTokens.any { it in name } -> "Male"
        else -> "English"
    }
    return "$style $region #${index + 1}"
}

private val ttsSpeeds = listOf(0.85f, 0.93f, 1.0f, 1.15f)

@Composable
internal fun ChapterAudio(
    bookName: String,
    chapter: Int,
    verses: List<Verse>,
    translation: Translation,
    onSpeakingVerse: (Int?) -> Unit = {}
) {
    if (translation != Translation.BSB) {
        NaturalVoiceAudio(verses, onSpeakingVerse)
        return
    }
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("reader", 0) }
    var voice by remember {
        mutableStateOf(
            prefs.getString("narrator", null)
                ?: if (prefs.getBoolean("device_voice", false)) "FEMALE_NEURAL" else Narrator.SOUER.name
        )
    }
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.weight(1f)) {
            key(voice) {
                val narrator = Narrator.entries.find { it.name == voice }
                if (narrator == null) NaturalVoiceAudio(verses, onSpeakingVerse)
                else {
                    LaunchedEffect(Unit) { onSpeakingVerse(null) }
                    RecordedChapter(bookName, chapter, narrator)
                }
            }
        }
        Box {
            TextButton(onClick = { menu = true }) { Text("Voice") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                val choices = listOf("FEMALE_NEURAL" to "Natural Female Voice · offline") +
                    Narrator.entries.map { it.name to (it.label + " · studio") }
                choices.forEach { (id, title) ->
                    DropdownMenuItem(
                        text = { Text(if (voice == id || (id == "FEMALE_NEURAL" && voice == "DEVICE")) "✓ " + title else title) },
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
private fun NaturalVoiceAudio(verses: List<Verse>, onSpeakingVerse: (Int?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { context.getSharedPreferences("reader", 0) }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val lifecycle = (LocalActivity.current as? ComponentActivity)?.lifecycle
    val verseCallback by rememberUpdatedState(onSpeakingVerse)

    // Tier 1: ML Kit GenAI on-device neural TTS (human-like female voices on supported Pixel/Samsung devices)
    val neuralClient: SpeechSynthesizer? = remember {
        try {
            SpeechSynthesis.getClient(SpeechSynthesizerOptions.builder(Locale.US).build())
        } catch (_: Throwable) {
            null
        }
    }
    var neuralVoices by remember { mutableStateOf<List<VoiceInfo>>(emptyList()) }
    var selectedNeuralVoice by remember { mutableStateOf<VoiceInfo?>(null) }
    var neuralReady by remember { mutableStateOf(false) }
    var neuralDownloadable by remember { mutableStateOf(false) }
    var neuralDownloading by remember { mutableStateOf(false) }
    var neuralSpeaking by remember { mutableStateOf(false) }
    var neuralJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(neuralClient) {
        val client = neuralClient ?: return@LaunchedEffect
        try {
            val supported = client.getSupportedVoices(Locale.US)
            val femaleFirst = supported.sortedByDescending { it.gender == VoiceInfo.Gender.FEMALE }
            neuralVoices = femaleFirst
            val savedName = prefs.getString("neural_voice_name", null)
            val chosen = femaleFirst.firstOrNull { it.name == savedName }
                ?: femaleFirst.firstOrNull { it.gender == VoiceInfo.Gender.FEMALE }
                ?: femaleFirst.firstOrNull()
            selectedNeuralVoice = chosen
            if (chosen != null) {
                when (client.checkStatus(chosen).status) {
                    FeatureStatus.AVAILABLE -> neuralReady = true
                    FeatureStatus.DOWNLOADABLE -> neuralDownloadable = true
                    FeatureStatus.DOWNLOADING -> neuralDownloading = true
                    else -> Unit
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            neuralReady = false
        }
    }

    // Tier 2: Smooth sentence-chunked Android TTS fallback with female-first neural voice picker
    var platformStatus by remember { mutableIntStateOf(0) }
    var platformSpeaking by remember { mutableStateOf(false) }
    var platformEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var platformVoices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var selectedPlatformVoiceName by remember { mutableStateOf(prefs.getString("platform_voice_name", null)) }
    var speechRate by remember { mutableFloatStateOf(prefs.getFloat("tts_speed", 0.93f).takeIf { it in ttsSpeeds } ?: 0.93f) }
    var voiceMenuOpen by remember { mutableStateOf(false) }

    val speechAttributes = remember {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }

    fun stopAll() {
        neuralJob?.cancel()
        neuralJob = null
        try { neuralClient?.stop() } catch (_: Throwable) {}
        neuralSpeaking = false
        platformEngine?.stop()
        platformSpeaking = false
        verseCallback(null)
    }

    val focusRequest = remember(audioManager) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(speechAttributes)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                    stopAll()
                }
            }
            .build()
    }

    val chunks = remember(verses) { buildSpeechChunks(verses) }
    val chunksRef by rememberUpdatedState(chunks)

    DisposableEffect(context, lifecycle) {
        lateinit var speech: TextToSpeech
        speech = TextToSpeech(context) { result ->
            if (result == TextToSpeech.SUCCESS) {
                val installed = speech.voices.orEmpty()
                    .filter {
                        it.locale.language == "en" && !it.isNetworkConnectionRequired &&
                            TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
                    }
                    .sortedByDescending(::scoreFemaleEnglishVoice)
                platformVoices = installed
                platformStatus = if (installed.isNotEmpty()) 1 else -1
            } else {
                platformStatus = -1
            }
        }
        speech.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                platformSpeaking = true
                val idx = utteranceId?.toIntOrNull()
                val firstVerse = idx?.let { chunksRef.getOrNull(it)?.spans?.firstOrNull()?.verseId }
                if (firstVerse != null) verseCallback(firstVerse)
            }

            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                val idx = utteranceId?.toIntOrNull() ?: return
                val verseId = chunksRef.getOrNull(idx)?.verseIdAt(start)
                if (verseId != null) verseCallback(verseId)
            }

            override fun onDone(utteranceId: String?) {
                val idx = utteranceId?.toIntOrNull()
                if (idx != null && idx >= chunksRef.lastIndex) {
                    platformSpeaking = false
                    verseCallback(null)
                    audioManager?.abandonAudioFocusRequest(focusRequest)
                }
            }

            @Deprecated("Deprecated in Android API")
            override fun onError(utteranceId: String?) {
                platformSpeaking = false
                verseCallback(null)
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                platformSpeaking = false
                verseCallback(null)
            }
        })
        platformEngine = speech

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                stopAll()
                audioManager?.abandonAudioFocusRequest(focusRequest)
            }
        }
        val noisyReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) stopAll()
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
            stopAll()
            try { neuralClient?.close() } catch (_: Throwable) {}
            speech.stop()
            speech.shutdown()
            audioManager?.abandonAudioFocusRequest(focusRequest)
        }
    }

    val isSpeaking = neuralSpeaking || platformSpeaking
    val activeNeural = selectedNeuralVoice?.takeIf { neuralReady }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                enabled = (activeNeural != null || platformStatus == 1) && chunks.isNotEmpty(),
                onClick = {
                    if (isSpeaking) {
                        stopAll()
                        audioManager?.abandonAudioFocusRequest(focusRequest)
                        return@TextButton
                    }
                    audioManager?.requestAudioFocus(focusRequest)
                    if (activeNeural != null && neuralClient != null) {
                        neuralSpeaking = true
                        neuralJob = scope.launch {
                            try {
                                for ((chunkIndex, chunk) in chunks.withIndex()) {
                                    verseCallback(chunk.spans.firstOrNull()?.verseId)
                                    val mode = if (chunkIndex == 0) SpeechSynthesizerRequest.QueueMode.QUEUE_FLUSH
                                    else SpeechSynthesizerRequest.QueueMode.QUEUE_ADD
                                    val req = SpeechSynthesizerRequest(
                                        SpeechSynthesizerRequest.Input.Text(chunk.text, activeNeural),
                                        speechAttributes,
                                        mode
                                    )
                                    neuralClient.synthesize(req).collect { resp ->
                                        when (resp) {
                                            is SpeechSynthesizerResponse.RangeStart -> {
                                                chunk.verseIdAt(resp.start)?.let(verseCallback)
                                            }
                                            is SpeechSynthesizerResponse.Error -> {
                                                throw IllegalStateException("Neural TTS error ${resp.errorCode}")
                                            }
                                            else -> Unit
                                        }
                                    }
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Throwable) {
                                // Seamlessly fall back to smooth sentence-chunked platform voice
                                neuralSpeaking = false
                                speakWithPlatform(
                                    platformEngine, platformVoices, selectedPlatformVoiceName,
                                    speechRate, chunks
                                ) { platformSpeaking = it }
                                return@launch
                            }
                            neuralSpeaking = false
                            verseCallback(null)
                            audioManager?.abandonAudioFocusRequest(focusRequest)
                        }
                    } else {
                        speakWithPlatform(
                            platformEngine, platformVoices, selectedPlatformVoiceName,
                            speechRate, chunks
                        ) { platformSpeaking = it }
                    }
                }
            ) {
                Text(
                    when {
                        isSpeaking -> "Stop Narration"
                        activeNeural != null -> "Listen · Natural Female Voice"
                        platformStatus == 1 -> "Listen · Female Voice"
                        platformStatus == -1 -> "Install an offline English voice in Android settings"
                        else -> "Preparing voice…"
                    }
                )
            }

            if (activeNeural == null && platformStatus == 1) {
                TextButton(onClick = {
                    val next = ttsSpeeds[(ttsSpeeds.indexOf(speechRate) + 1) % ttsSpeeds.size]
                    speechRate = next
                    prefs.edit().putFloat("tts_speed", next).apply()
                    platformEngine?.setSpeechRate(next)
                }) { Text(String.format(Locale.ROOT, "%.2g×", speechRate)) }
            }

            if (platformVoices.size > 1 || neuralVoices.size > 1) {
                Box {
                    TextButton(onClick = { voiceMenuOpen = true }) { Text("Tone") }
                    DropdownMenu(expanded = voiceMenuOpen, onDismissRequest = { voiceMenuOpen = false }) {
                        if (activeNeural != null && neuralVoices.isNotEmpty()) {
                            neuralVoices.filter { it.gender == VoiceInfo.Gender.FEMALE }.ifEmpty { neuralVoices }
                                .take(6)
                                .forEachIndexed { idx, v ->
                                    val label = (if (v.gender == VoiceInfo.Gender.FEMALE) "Neural Female" else "Neural") + " #${idx + 1}"
                                    DropdownMenuItem(
                                        text = { Text(if (selectedNeuralVoice?.name == v.name) "✓ $label" else label) },
                                        onClick = {
                                            stopAll()
                                            selectedNeuralVoice = v
                                            prefs.edit().putString("neural_voice_name", v.name).apply()
                                            voiceMenuOpen = false
                                        }
                                    )
                                }
                        } else {
                            platformVoices.take(8).forEachIndexed { idx, v ->
                                val label = friendlyVoiceName(v, idx)
                                DropdownMenuItem(
                                    text = { Text(if (selectedPlatformVoiceName == v.name || (selectedPlatformVoiceName == null && idx == 0)) "✓ $label" else label) },
                                    onClick = {
                                        stopAll()
                                        selectedPlatformVoiceName = v.name
                                        prefs.edit().putString("platform_voice_name", v.name).apply()
                                        voiceMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (neuralDownloadable && !neuralReady && !neuralDownloading && selectedNeuralVoice != null && neuralClient != null) {
            TextButton(onClick = {
                val target = selectedNeuralVoice ?: return@TextButton
                neuralDownloading = true
                scope.launch {
                    try {
                        neuralClient.download(target).collect { status ->
                            if (status is DownloadStatus.DownloadCompleted) {
                                neuralReady = true
                                neuralDownloadable = false
                                neuralDownloading = false
                            } else if (status is DownloadStatus.DownloadFailed) {
                                neuralDownloading = false
                            }
                        }
                    } catch (_: Throwable) {
                        neuralDownloading = false
                    }
                }
            }) { Text("Download Natural Female Neural Voice (Free, On-Device)") }
        } else if (neuralDownloading) {
            Text("Downloading natural neural voice…", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 12.dp))
        }
    }
}

private fun speakWithPlatform(
    speech: TextToSpeech?,
    voices: List<Voice>,
    selectedVoiceName: String?,
    rate: Float,
    chunks: List<SpeechChunk>,
    setSpeaking: (Boolean) -> Unit
) {
    if (speech == null || voices.isEmpty() || chunks.isEmpty()) return
    val chosen = voices.firstOrNull { it.name == selectedVoiceName } ?: voices.first()
    speech.setVoice(chosen)
    speech.setSpeechRate(rate)
    speech.setPitch(1.02f)
    setSpeaking(true)
    chunks.forEachIndexed { index, chunk ->
        speech.speak(
            chunk.text,
            if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
            null,
            index.toString()
        )
    }
}
