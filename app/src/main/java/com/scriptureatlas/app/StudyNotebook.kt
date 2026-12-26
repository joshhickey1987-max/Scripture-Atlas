package com.scriptureatlas.app

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

private val noteReferencePattern = Regex(
    """(?<![A-Za-z0-9])((?:[1-3]\s+|I{1,3}\s+)?[A-Za-z][A-Za-z.]+(?:\s+of\s+[A-Za-z]+)?)\s+(\d{1,3})(?:\s*:\s*(\d{1,3})(?:\s*[-–]\s*(\d{1,3}))?)?"""
)

internal fun extractNoteReferences(text: String, parser: ReferenceParser): List<VerseRange> {
    if (text.isBlank()) return emptyList()
    val seen = LinkedHashSet<VerseRange>()
    for (match in noteReferencePattern.findAll(text)) {
        val candidate = match.value.trim()
        val parsed = parser.parseRange(candidate) ?: continue
        seen.add(parsed)
    }
    return seen.toList()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudyNotebook(
    bible: Scripture,
    library: StudyLibrary,
    openVerse: (Address) -> Unit,
    onMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var notes by remember { mutableStateOf<List<StudyNote>?>(null) }
    var editing by remember { mutableStateOf<StudyNote?>(null) }
    var creating by remember { mutableStateOf(false) }
    var draftTitle by remember { mutableStateOf("") }
    var draftBody by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf<StudyNote?>(null) }
    val dateFormat = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }

    fun reload() {
        scope.launch {
            notes = withContext(Dispatchers.IO) { library.notes() }
        }
    }
    LaunchedEffect(library) { reload() }

    val loaded = notes

    if (creating || editing != null) {
        val active = editing
        val detectedRefs = remember(draftBody, bible) { extractNoteReferences(draftBody, bible.parser) }
        LazyColumn(
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { creating = false; editing = null }) { Text("‹ All Notes") }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (active != null) {
                            TextButton(onClick = { confirmDelete = active }) { Text("Delete") }
                        }
                        Button(
                            enabled = draftTitle.isNotBlank() || draftBody.isNotBlank(),
                            onClick = {
                                val id = active?.id
                                val title = draftTitle.trim().ifEmpty { "Study Note" }
                                val body = draftBody
                                scope.launch {
                                    withContext(Dispatchers.IO) { library.saveNote(id, title, body) }
                                    notes = withContext(Dispatchers.IO) { library.notes() }
                                    creating = false
                                    editing = null
                                    onMessage("Saved to Study Notebook.")
                                }
                            }
                        ) { Text("Save") }
                    }
                }
                Heading(if (active == null) "New Study Note" else "Edit Study Note")
            }
            item {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    label = { Text("Title (e.g., Sunday Sermon, Romans 8 Study)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = draftBody,
                    onValueChange = { draftBody = it },
                    label = { Text("Write notes — verse references like Romans 8:28 auto-link below") },
                    minLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (detectedRefs.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "Detected Scripture References",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                detectedRefs.forEach { range ->
                                    AssistChip(
                                        onClick = { openVerse(range.start) },
                                        label = { Text(bible.rangeLabel(range)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Heading("Study Notebook")
                Text(
                    "Keep sermon notes, journal reflections, and saved AI study answers. Any Scripture reference you mention automatically becomes a tappable link.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
                Button(onClick = {
                    draftTitle = ""
                    draftBody = ""
                    editing = null
                    creating = true
                }) { Text("+ New Note") }
            }
            if (loaded == null) {
                item { CircularProgressIndicator() }
            } else if (loaded.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("No notebook entries yet.", fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap + New Note to start a sermon or chapter study, or save an answer from the AI Study Guide.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(loaded, key = { it.id }) { note ->
                    val refs = remember(note.id, note.body) { extractNoteReferences(note.body, bible.parser) }
                    Surface(
                        onClick = {
                            draftTitle = note.title
                            draftBody = note.body
                            editing = note
                            creating = false
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    note.title,
                                    fontFamily = FontFamily.Serif,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    dateFormat.format(Date(note.updatedAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (note.body.isNotBlank()) {
                                Text(
                                    note.body.take(240) + if (note.body.length > 240) "…" else "",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (refs.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    refs.take(6).forEach { range ->
                                        AssistChip(
                                            onClick = { openVerse(range.start) },
                                            label = { Text(bible.rangeLabel(range)) }
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = {
                                    draftTitle = note.title
                                    draftBody = note.body
                                    editing = note
                                    creating = false
                                }) { Text("Edit") }
                                TextButton(onClick = {
                                    val shareText = note.title + "\n\n" + note.body
                                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, note.title)
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }, "Share Study Note"))
                                }) { Text("Share") }
                                TextButton(onClick = { confirmDelete = note }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete Note?") },
            text = { Text("Delete \"${target.title}\" from your Study Notebook?") },
            confirmButton = {
                TextButton(onClick = {
                    val id = target.id
                    confirmDelete = null
                    scope.launch {
                        withContext(Dispatchers.IO) { library.deleteNote(id) }
                        notes = withContext(Dispatchers.IO) { library.notes() }
                        if (editing?.id == id) {
                            editing = null
                            creating = false
                        }
                        onMessage("Note deleted.")
                    }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } }
        )
    }
}
