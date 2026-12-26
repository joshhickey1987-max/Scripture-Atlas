package com.scriptureatlas.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
    question: String,
    surroundingContext: String = "",
    historicalEvents: List<String> = emptyList()
): String = buildString {
    appendLine("You are Scripture Atlas's knowledgeable offline Bible study guide.")
    appendLine("Answer clearly and thoughtfully in plain everyday language (a concise paragraph or short bullet points).")
    appendLine("Ground your explanation in the provided Scripture, surrounding context, timeline, and cross-references. Do not invent verse citations.")
    appendLine("Distinguish what the biblical text says from historical context or interpretation.")
    appendLine()
    appendLine("Focus passage: $reference ($translationName)")
    appendLine("Verse text: \"$verseText\"")
    if (surroundingContext.isNotBlank()) {
        appendLine("Surrounding chapter context:")
        appendLine(surroundingContext)
    }
    if (chronology != null) {
        appendLine("Era: ${chronology.era.title} (${chronology.settingLabel})")
        appendLine("Book context: ${chronology.summary}")
        if (alongsideBookNames.isNotEmpty()) {
            appendLine("Books aligned in this era: ${alongsideBookNames.joinToString(", ")}")
        }
    }
    if (historicalEvents.isNotEmpty()) {
        appendLine("Related historical events:")
        historicalEvents.take(3).forEach { appendLine("- $it") }
    }
    if (crossRefs.isNotEmpty()) {
        appendLine("Indexed cross-references:")
        crossRefs.take(5).forEach { appendLine("- $it") }
    }
    appendLine()
    appendLine("User question: $question")
}

private enum class GuideAvailability { CHECKING, AVAILABLE, DOWNLOADABLE, DOWNLOADING, UNAVAILABLE }

private val starterQuestions = listOf(
    "How do Haggai, Zechariah, and Ezra line up in time?",
    "Which prophets were active during 2 Kings?",
    "Trace Paul’s letters along the book of Acts",
    "What happened during the Babylonian Exile?",
    "How does Daniel 7:13 connect to the New Testament?"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudyAssistantScreen(
    bible: Scripture,
    translation: Translation,
    currentAddress: Address,
    openVerse: (Address) -> Unit,
    explore: (String) -> Unit,
    onSaveToNotebook: (title: String, body: String) -> Unit = { _, _ -> },
    onMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val places by produceState(emptyList<AtlasPlace>(), context) {
        value = withContext(Dispatchers.IO) {
            try { AtlasContent.load(context).places } catch (_: Exception) { emptyList() }
        }
    }

    val model: GenerativeModel? = remember {
        try { Generation.getClient() } catch (_: Throwable) { null }
    }
    DisposableEffect(model) {
        onDispose { try { model?.close() } catch (_: Throwable) {} }
    }

    var availability by remember { mutableStateOf(GuideAvailability.CHECKING) }
    var downloadProgress by remember { mutableStateOf<String?>(null) }
    var depth by remember { mutableStateOf(StudyDepth.DEEP) }
    var input by remember { mutableStateOf("") }
    val turns = remember { mutableStateListOf<StudyTurn>() }
    var streamingAnswer by remember { mutableStateOf<String?>(null) }
    var pendingQuestion by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(model) {
        if (model == null) {
            availability = GuideAvailability.UNAVAILABLE
            return@LaunchedEffect
        }
        availability = try {
            when (model.checkStatus()) {
                FeatureStatus.AVAILABLE -> {
                    try { model.warmup() } catch (_: Throwable) {}
                    GuideAvailability.AVAILABLE
                }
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

    fun submit(rawQuestion: String) {
        val q = rawQuestion.trim()
        if (q.isEmpty() || busy) return
        input = ""
        busy = true
        statusError = null
        pendingQuestion = q
        streamingAnswer = ""
        val activeDepth = depth
        scope.launch {
            try {
                val packet = withContext(Dispatchers.IO) {
                    gatherStudyContext(q, bible, translation, currentAddress, places)
                }
                val activeModel = model
                if (activeModel != null && availability == GuideAvailability.AVAILABLE) {
                    val prompt = buildConversationalStudyPrompt(q, packet.contextBlock, turns.toList(), activeDepth)
                    val buffer = StringBuilder()
                    try {
                        activeModel.generateContentStream(prompt).collect { chunk ->
                            val piece = chunk.candidates.firstOrNull()?.text.orEmpty()
                            if (piece.isNotEmpty()) {
                                if (piece.startsWith(buffer.toString()) && piece.length >= buffer.length) {
                                    buffer.clear()
                                    buffer.append(piece)
                                } else {
                                    buffer.append(piece)
                                }
                                streamingAnswer = buffer.toString()
                            }
                        }
                        val finalAnswer = buffer.toString().trim().ifEmpty { packet.offlineBrief }
                        turns.add(
                            StudyTurn(
                                question = q,
                                answer = finalAnswer,
                                citations = packet.citations,
                                fromOnDeviceAi = buffer.isNotBlank(),
                                intentLabel = packet.intent.label,
                                followUps = packet.followUps
                            )
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (e: GenAiException) {
                        statusError = when (e.errorCode) {
                            GenAiException.ErrorCode.BUSY -> "On-device AI was busy — showing an instant local study synthesis instead."
                            GenAiException.ErrorCode.PER_APP_BATTERY_USE_QUOTA_EXCEEDED ->
                                "On-device AI reached its temporary battery limit — showing local study synthesis instead."
                            else -> "On-device AI could not respond — showing local study synthesis from your offline database."
                        }
                        turns.add(StudyTurn(q, packet.offlineBrief, packet.citations, fromOnDeviceAi = false, intentLabel = packet.intent.label, followUps = packet.followUps))
                    } catch (_: Throwable) {
                        turns.add(StudyTurn(q, packet.offlineBrief, packet.citations, fromOnDeviceAi = false, intentLabel = packet.intent.label, followUps = packet.followUps))
                    }
                } else {
                    turns.add(StudyTurn(q, packet.offlineBrief, packet.citations, fromOnDeviceAi = false, intentLabel = packet.intent.label, followUps = packet.followUps))
                }
            } finally {
                pendingQuestion = null
                streamingAnswer = null
                busy = false
                if (turns.isNotEmpty()) listState.animateScrollToItem(turns.size)
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val badge = when (availability) {
                            GuideAvailability.AVAILABLE -> "On-Device Gemini Nano Ready · Private & Offline"
                            GuideAvailability.DOWNLOADABLE -> "On-Device Gemini Nano Available to Enable"
                            GuideAvailability.DOWNLOADING -> "Downloading On-Device Gemini Nano…"
                            GuideAvailability.CHECKING -> "Checking On-Device AI Support…"
                            GuideAvailability.UNAVAILABLE -> "Local Bible Study Intelligence · 100% On-Phone"
                        }
                        Text(badge, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "Synthesizes answers directly on your phone using your 5 Bible translations, 336k cross-reference graph, 66-book chronology, glossary, and atlas — zero cloud API keys.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StudyDepth.entries.forEach { mode ->
                                FilterChip(
                                    selected = depth == mode,
                                    onClick = { depth = mode },
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                        if (availability == GuideAvailability.DOWNLOADABLE) {
                            Button(onClick = {
                                val activeModel = model ?: return@Button
                                availability = GuideAvailability.DOWNLOADING
                                scope.launch {
                                    try {
                                        activeModel.download().collect { status ->
                                            when (status) {
                                                is DownloadStatus.DownloadStarted -> downloadProgress = "Starting Gemini Nano download…"
                                                is DownloadStatus.DownloadProgress ->
                                                    downloadProgress = "Downloading (${status.totalBytesDownloaded / (1024 * 1024)} MB)…"
                                                is DownloadStatus.DownloadCompleted -> {
                                                    downloadProgress = null
                                                    availability = GuideAvailability.AVAILABLE
                                                }
                                                is DownloadStatus.DownloadFailed -> {
                                                    downloadProgress = null
                                                    statusError = "Model download did not finish. You can still ask questions using the local study engine."
                                                    availability = GuideAvailability.DOWNLOADABLE
                                                }
                                            }
                                        }
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Throwable) {
                                        downloadProgress = null
                                        availability = GuideAvailability.DOWNLOADABLE
                                    }
                                }
                            }) { Text("Enable On-Device Gemini Nano") }
                        }
                        if (availability == GuideAvailability.DOWNLOADING) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            Text(downloadProgress ?: "Preparing model…", style = MaterialTheme.typography.bodySmall)
                        }
                        if (turns.isNotEmpty()) {
                            TextButton(onClick = { turns.clear(); statusError = null }) { Text("New Conversation") }
                        }
                    }
                }
            }

            if (turns.isEmpty() && pendingQuestion == null) {
                item {
                    Text("Try asking:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            submit("Explain ${bible.label(currentAddress.copy(verse = null))} and where it fits in biblical history")
                        }) { Text("Current Chapter · ${bible.label(currentAddress.copy(verse = null))}") }
                        starterQuestions.forEach { suggestion ->
                            OutlinedButton(onClick = { submit(suggestion) }) { Text(suggestion) }
                        }
                    }
                }
            }

            itemsIndexed(turns) { _, turn ->
                StudyTurnView(turn, bible, openVerse, explore, onSaveToNotebook, onMessage) { followUp ->
                    submit(followUp)
                }
            }

            pendingQuestion?.let { q ->
                item(key = "streaming") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(q, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LinearProgressIndicator(Modifier.fillMaxWidth())
                                val live = streamingAnswer.orEmpty()
                                Text(
                                    if (live.isBlank()) "Searching local Scripture, timeline & atlas…" else live,
                                    fontFamily = FontFamily.Serif,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            statusError?.let { msg ->
                item { Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary) }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Ask a Bible or history question…") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(enabled = input.isNotBlank() && !busy, onClick = { submit(input) }) {
                    Text("Ask")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyTurnView(
    turn: StudyTurn,
    bible: Scripture,
    openVerse: (Address) -> Unit,
    explore: (String) -> Unit,
    onSaveToNotebook: (title: String, body: String) -> Unit,
    onMessage: (String) -> Unit,
    onFollowUp: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Text(
                turn.question,
                Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val sourceTag = if (turn.fromOnDeviceAi) "On-Device Gemini Nano" else "Local Study Engine"
                val header = if (turn.intentLabel.isNotBlank()) "$sourceTag · ${turn.intentLabel}" else sourceTag
                Text(header, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(turn.answer, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString("${turn.question}\n\n${turn.answer}"))
                        onMessage("Copied study answer.")
                    }) { Text("Copy") }
                    TextButton(onClick = {
                        val citationsSummary = buildString {
                            if (turn.citations.verses.isNotEmpty()) {
                                append("\n\nReferences: ")
                                append(turn.citations.verses.joinToString(", ") { bible.label(it) })
                            }
                        }
                        onSaveToNotebook(turn.question.take(80), turn.answer + citationsSummary)
                    }) { Text("Save to Notebook") }
                }
                val c = turn.citations
                if (c.verses.isNotEmpty() || c.bookIds.isNotEmpty() || c.places.isNotEmpty() || c.people.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        c.verses.forEach { addr ->
                            AssistChip(onClick = { openVerse(addr) }, label = { Text("Read " + bible.label(addr)) })
                        }
                        c.bookIds.forEach { bookId ->
                            AssistChip(
                                onClick = { explore("Timeline/book:$bookId") },
                                label = { Text("Timeline: " + bible.books[bookId - 1].name) }
                            )
                        }
                        c.places.forEach { place ->
                            AssistChip(
                                onClick = { explore("Biblical Atlas/$place") },
                                label = { Text("Map: $place") }
                            )
                        }
                        c.people.forEach { person ->
                            AssistChip(
                                onClick = { explore("People/$person") },
                                label = { Text("Person: $person") }
                            )
                        }
                    }
                }
                if (turn.followUps.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Dig deeper:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        turn.followUps.forEach { nextQ ->
                            OutlinedButton(
                                onClick = { onFollowUp(nextQ) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text(nextQ, style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnDeviceStudyGuideCard(
    bible: Scripture,
    verse: Verse,
    translation: Translation,
    links: List<Reference>?,
    onSaveToNotebook: (title: String, body: String) -> Unit = { _, _ -> },
    onMessage: (String) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val model: GenerativeModel? = remember {
        try { Generation.getClient() } catch (_: Throwable) { null }
    }
    DisposableEffect(model) {
        onDispose { try { model?.close() } catch (_: Throwable) {} }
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
        answer = ""
        scope.launch {
            try {
                val (surrounding, refSummaries, eventNotes) = withContext(Dispatchers.IO) {
                    val ch = bible.chapter(verse.address, translation)
                    val vNum = verse.address.verse ?: 1
                    val around = ch.filter { (it.address.verse ?: 0) in (vNum - 2)..(vNum + 2) && it.address.verse != vNum }
                        .joinToString("\n") { "${bible.label(it.address)}: ${it.text.take(160)}" }
                    val resolvedRefs = links ?: bible.references(
                        verse.copy(address = canonicalComparisonAddress(verse.address, translation))
                    )
                    val refs = resolvedRefs.take(5).map { ref ->
                        "${referenceLabel(bible, ref)}: \"${ref.first.text.take(140)}\""
                    }
                    val events = historyEvents.filter { ev ->
                        ev.passages.any { p -> bible.parser.parse(p)?.book == verse.address.book }
                    }.take(3).map { "${it.name} (${it.date()}): ${it.description}" }
                    Triple(around, refs, events)
                }
                val prompt = buildGroundedStudyPrompt(
                    reference = bible.label(verse.address),
                    translationName = translation.name,
                    verseText = verse.text,
                    chronology = chronology,
                    alongsideBookNames = alongsideNames,
                    crossRefs = refSummaries,
                    question = question,
                    surroundingContext = surrounding,
                    historicalEvents = eventNotes
                )
                val buffer = StringBuilder()
                activeModel.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.candidates.firstOrNull()?.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        if (piece.startsWith(buffer.toString()) && piece.length >= buffer.length) {
                            buffer.clear()
                            buffer.append(piece)
                        } else {
                            buffer.append(piece)
                        }
                        answer = buffer.toString()
                    }
                }
                if (buffer.isBlank()) {
                    answer = null
                    error = "No response was generated. Try rephrasing your question."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: GenAiException) {
                answer = null
                error = when (e.errorCode) {
                    GenAiException.ErrorCode.BUSY -> "On-device AI is busy. Please wait a moment and try again."
                    GenAiException.ErrorCode.PER_APP_BATTERY_USE_QUOTA_EXCEEDED ->
                        "On-device AI reached its temporary battery limit. Try again later."
                    GenAiException.ErrorCode.BACKGROUND_USE_BLOCKED ->
                        "Keep Scripture Atlas open while the on-device guide responds."
                    else -> "On-device study guide could not respond right now."
                }
            } catch (_: Throwable) {
                answer = null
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
                            ask("Explain this verse in plain everyday language, using the surrounding verses for context.")
                        }) { Text("Plain Language") }
                        OutlinedButton(enabled = !generating, onClick = {
                            ask("What was happening in biblical history and in other books of the Bible around this passage?")
                        }) { Text("In Time") }
                        OutlinedButton(enabled = !generating, onClick = {
                            ask("How do the indexed cross-references connect to this verse and its theme?")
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
                    }
                    answer?.takeIf { it.isNotBlank() }?.let { text ->
                        Text(text, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.bodyMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = {
                                clipboard.setText(AnnotatedString("${bible.label(verse.address)} (${translation.name})\n\n$text"))
                                onMessage("Copied study guide summary.")
                            }) { Text("Copy") }
                            TextButton(onClick = {
                                onSaveToNotebook(
                                    "Study: ${bible.label(verse.address)}",
                                    "${bible.label(verse.address)} (${translation.name})\n\"${verse.text}\"\n\n$text"
                                )
                            }) { Text("Save to Notebook") }
                        }
                        Text(
                            "Generated on-device from your local Scripture, chapter context, and timeline. Always compare with the biblical text.",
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
