package com.scriptureatlas.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun buildGroundedStudyPrompt(
    reference: String,
    translationName: String,
    verseText: String,
    chronology: BookChronology?,
    alongsideBookNames: List<String>,
    crossRefs: List<String>,
    question: String
): String = buildString {
    appendLine("You are an offline Bible study assistant inside Scripture Atlas.")
    appendLine("Answer clearly in 3-5 plain-language sentences using ONLY the provided Scripture and context.")
    appendLine("Distinguish what the biblical text says from historical context or interpretation. Do not invent verse citations.")
    appendLine()
    appendLine("Passage: $reference ($translationName)")
    appendLine("Text: \"$verseText\"")
    if (chronology != null) {
        appendLine("Era: ${chronology.era.title} (${chronology.settingLabel})")
        appendLine("Book context: ${chronology.summary}")
        if (alongsideBookNames.isNotEmpty()) {
            appendLine("Books aligned in this era: ${alongsideBookNames.joinToString(", ")}")
        }
    }
    if (crossRefs.isNotEmpty()) {
        appendLine("Indexed cross-references:")
        crossRefs.take(4).forEach { appendLine("- $it") }
    }
    appendLine()
    appendLine("User question: $question")
}

private enum class GuideAvailability { CHECKING, AVAILABLE, DOWNLOADABLE, DOWNLOADING, UNAVAILABLE }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnDeviceStudyGuideCard(
    bible: Scripture,
    verse: Verse,
    translation: Translation,
    links: List<Reference>?
) {
    val scope = rememberCoroutineScope()
    val model: GenerativeModel? = remember {
        try {
            Generation.getClient()
        } catch (_: Throwable) {
            null
        }
    }
    DisposableEffect(model) {
        onDispose {
            try {
                model?.close()
            } catch (_: Throwable) {
            }
        }
    }

    var availability by remember { mutableStateOf(GuideAvailability.CHECKING) }
    var downloadProgress by remember { mutableStateOf<String?>(null) }
    var customQuestion by remember(verse.id) { mutableStateOf("") }
    var answer by remember(verse.id) { mutableStateOf<String?>(null) }
    var error by remember(verse.id) { mutableStateOf<String?>(null) }
    var generating by remember(verse.id) { mutableStateOf(false) }

    LaunchedEffect(model) {
        if (model == null) {
            availability = GuideAvailability.UNAVAILABLE
            return@LaunchedEffect
        }
        availability = try {
            when (model.checkStatus()) {
                FeatureStatus.AVAILABLE -> GuideAvailability.AVAILABLE
                FeatureStatus.DOWNLOADABLE -> GuideAvailability.DOWNLOADABLE
                FeatureStatus.DOWNLOADING -> GuideAvailability.DOWNLOADING
                else -> GuideAvailability.UNAVAILABLE
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            GuideAvailability.UNAVAILABLE
        }
    }

    if (availability == GuideAvailability.UNAVAILABLE || availability == GuideAvailability.CHECKING) return

    val chronology = remember(verse.address.book) { bookChronology(verse.address.book) }
    val alongsideNames = remember(chronology, bible) {
        chronology?.alongside.orEmpty().map { bible.books[it - 1].name }
    }

    fun ask(question: String) {
        val activeModel = model ?: return
        if (generating) return
        generating = true
        error = null
        answer = null
        scope.launch {
            try {
                val resolvedRefs = links ?: withContext(Dispatchers.IO) {
                    bible.references(verse.copy(address = canonicalComparisonAddress(verse.address, translation)))
                }
                val refSummaries = resolvedRefs.take(4).map { ref ->
                    "${referenceLabel(bible, ref)}: \"${ref.first.text.take(140)}\""
                }
                val prompt = buildGroundedStudyPrompt(
                    reference = bible.label(verse.address),
                    translationName = translation.name,
                    verseText = verse.text,
                    chronology = chronology,
                    alongsideBookNames = alongsideNames,
                    crossRefs = refSummaries,
                    question = question
                )
                val response = activeModel.generateContent(prompt)
                val text = response.candidates.firstOrNull()?.text?.trim().orEmpty()
                if (text.isNotEmpty()) {
                    answer = text
                } else {
                    error = "No response was generated. Try rephrasing your question."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: GenAiException) {
                error = when (e.errorCode) {
                    GenAiException.ErrorCode.BUSY -> "On-device AI is busy. Please wait a moment and try again."
                    GenAiException.ErrorCode.PER_APP_BATTERY_USE_QUOTA_EXCEEDED ->
                        "On-device AI reached its temporary battery limit. Try again later."
                    GenAiException.ErrorCode.BACKGROUND_USE_BLOCKED ->
                        "Keep Scripture Atlas open while the on-device guide responds."
                    else -> "On-device study guide could not respond right now."
                }
            } catch (_: Throwable) {
                error = "On-device study guide is unavailable right now."
            } finally {
                generating = false
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "On-Device Study Guide · Gemini Nano",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            when (availability) {
                GuideAvailability.DOWNLOADABLE -> {
                    Text(
                        "Your phone supports private, offline AI study summaries via Android AICore with no API key.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = {
                        val activeModel = model ?: return@Button
                        availability = GuideAvailability.DOWNLOADING
                        scope.launch {
                            try {
                                activeModel.download().collect { status ->
                                    when (status) {
                                        is DownloadStatus.DownloadStarted -> downloadProgress = "Starting on-device model download…"
                                        is DownloadStatus.DownloadProgress ->
                                            downloadProgress = "Downloading on-device model (${status.totalBytesDownloaded / (1024 * 1024)} MB)…"
                                        is DownloadStatus.DownloadCompleted -> {
                                            downloadProgress = null
                                            availability = GuideAvailability.AVAILABLE
                                        }
                                        is DownloadStatus.DownloadFailed -> {
                                            downloadProgress = null
                                            error = "Model download did not finish. Check storage and network, then try again."
                                            availability = GuideAvailability.DOWNLOADABLE
                                        }
                                    }
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Throwable) {
                                downloadProgress = null
                                error = "Could not start the on-device model download."
                                availability = GuideAvailability.DOWNLOADABLE
                            }
                        }
                    }) { Text("Enable On-Device Guide") }
                }
                GuideAvailability.DOWNLOADING -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(downloadProgress ?: "Preparing on-device model…", style = MaterialTheme.typography.bodySmall)
                }
                GuideAvailability.AVAILABLE -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(enabled = !generating, onClick = {
                            ask("Explain this verse in plain everyday language.")
                        }) { Text("Plain Language") }
                        OutlinedButton(enabled = !generating, onClick = {
                            ask("What was happening in biblical history around this book and verse?")
                        }) { Text("In Time") }
                        OutlinedButton(enabled = !generating, onClick = {
                            ask("How do the indexed cross-references connect to this verse?")
                        }) { Text("Connections") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = customQuestion,
                            onValueChange = { customQuestion = it },
                            label = { Text("Ask about this verse") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            enabled = customQuestion.isNotBlank() && !generating,
                            onClick = {
                                val q = customQuestion.trim()
                                customQuestion = ""
                                ask(q)
                            },
                            modifier = Modifier.padding(top = 6.dp)
                        ) { Text("Ask") }
                    }
                    if (generating) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text("Thinking locally on your device…", style = MaterialTheme.typography.bodySmall)
                    }
                    answer?.let { text ->
                        Text(text, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Generated on-device from your local Scripture and timeline context. Always compare with the biblical text.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> Unit
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
