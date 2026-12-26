package com.scriptureatlas.app

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class ResearchCollection(val id: Long, val title: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Collections(
    bible: Scripture,
    library: StudyLibrary,
    saved: List<SavedVerse>,
    open: (Address) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var collections by remember { mutableStateOf(emptyList<ResearchCollection>()) }
    var selection by rememberSaveable { mutableLongStateOf(0) }
    var passages by remember { mutableStateOf(emptyList<Address>()) }
    var previews by remember { mutableStateOf<Map<Address, String>>(emptyMap()) }
    var error by remember { mutableStateOf<String?>(null) }
    var writing by remember { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<ResearchCollection?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<ResearchCollection?>(null) }

    LaunchedEffect(library) {
        try { collections = withContext(Dispatchers.IO) { library.collections() } }
        catch (_: android.database.sqlite.SQLiteException) { error = "Could not load your collections." }
    }
    LaunchedEffect(library, selection) {
        passages = emptyList()
        previews = emptyMap()
        if (selection == 0L) return@LaunchedEffect
        try {
            val loaded = withContext(Dispatchers.IO) {
                val list = library.collectionPassages(selection)
                val map = list.associateWith { bible.verse(it)?.text.orEmpty() }
                list to map
            }
            passages = loaded.first
            previews = loaded.second
        } catch (_: android.database.sqlite.SQLiteException) {
            error = "Could not load saved passages."
        }
    }

    fun updatePassage(id: Long, address: Address, include: Boolean) {
        if (writing) return
        writing = true
        error = null
        scope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    library.setCollectionPassage(id, address, include)
                    val list = library.collectionPassages(id)
                    list to list.associateWith { bible.verse(it)?.text.orEmpty() }
                }
                if (selection == id) {
                    passages = updated.first
                    previews = updated.second
                }
            } catch (_: android.database.sqlite.SQLiteException) {
                error = "Could not update this collection. Please try again."
            } finally {
                writing = false
            }
        }
    }

    val collection = collections.firstOrNull { it.id == selection }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (collection == null) {
                Heading("Research Collections")
                OutlinedTextField(
                    title, { title = it }, label = { Text("Collection Name") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                Button(onClick = {
                    val name = title.trim()
                    if (!writing && name.isNotEmpty()) {
                        writing = true
                        error = null
                        scope.launch {
                            try {
                                val created = withContext(Dispatchers.IO) {
                                    library.createCollection(name)
                                    library.collections()
                                }
                                collections = created
                                val collectionId = created.firstOrNull { it.title == name }?.id
                                    ?: created.firstOrNull { it.title.equals(name, true) }?.id
                                if (collectionId != null) {
                                    title = ""
                                    selection = collectionId
                                }
                            } catch (_: android.database.sqlite.SQLiteException) {
                                error = "Could not create the collection. Please try again."
                            } finally {
                                writing = false
                            }
                        }
                    }
                }, enabled = title.isNotBlank() && !writing) { Text("Create Collection") }
            } else {
                TextButton(onClick = { selection = 0 }) { Text("‹ All Collections") }
                Heading(collection.title)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        scope.launch {
                            val text = withContext(Dispatchers.IO) {
                                buildString {
                                    appendLine(collection.title)
                                    for (address in passages) {
                                        val verse = bible.verse(address) ?: continue
                                        appendLine()
                                        appendLine(bible.label(address) + " (Berean Standard Bible)")
                                        appendLine(verse.text)
                                        saved.firstOrNull { it.address == address }?.note?.takeIf { it.isNotBlank() }
                                            ?.let { appendLine("Note: " + it) }
                                    }
                                    appendLine()
                                    appendLine("Bible source: https://berean.bible/downloads.htm")
                                }
                            }
                            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, collection.title)
                                putExtra(Intent.EXTRA_TEXT, text)
                            }, null))
                        }
                    }, enabled = passages.isNotEmpty()) { Text("Export Study") }
                    TextButton(enabled = !writing, onClick = {
                        renameDraft = collection.title
                        renameTarget = collection
                    }) { Text("Rename") }
                    TextButton(enabled = !writing, onClick = {
                        deleteTarget = collection
                    }) { Text("Delete") }
                }
            }
        }
        if (collection == null) items(collections, key = { it.id }) {
            Entry(it.title) { selection = it.id }
        } else {
            items(passages, key = { "${it.book}:${it.chapter}:${it.verse}" }) { address ->
                Entry(bible.label(address), previews[address].orEmpty()) { open(address) }
                TextButton(enabled = !writing, onClick = { updatePassage(collection.id, address, false) }) {
                    Text("Remove from Collection")
                }
            }
            item { Text("Add Saved Passages", style = MaterialTheme.typography.titleMedium) }
            items(saved.filter { it.address !in passages }, key = { "add:${it.address.book}:${it.address.chapter}:${it.address.verse}" }) { item ->
                TextButton(enabled = !writing, onClick = { updatePassage(collection.id, item.address, true) }) {
                    Text("+ Add " + bible.label(item.address))
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Collection") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("Collection Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(enabled = renameDraft.isNotBlank() && !writing, onClick = {
                    val nextName = renameDraft.trim()
                    renameTarget = null
                    writing = true
                    error = null
                    scope.launch {
                        try {
                            val (renamed, updated) = withContext(Dispatchers.IO) {
                                library.renameCollection(target.id, nextName) to library.collections()
                            }
                            collections = updated
                            if (!renamed) error = "A collection with that name already exists."
                        } catch (_: android.database.sqlite.SQLiteException) {
                            error = "Could not rename the collection."
                        } finally {
                            writing = false
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Collection?") },
            text = { Text("Remove \"${target.title}\"? Your bookmarked verses and notes will remain in your Library.") },
            confirmButton = {
                TextButton(enabled = !writing, onClick = {
                    deleteTarget = null
                    writing = true
                    error = null
                    scope.launch {
                        try {
                            val updated = withContext(Dispatchers.IO) {
                                library.deleteCollection(target.id)
                                library.collections()
                            }
                            collections = updated
                            selection = 0
                        } catch (_: android.database.sqlite.SQLiteException) {
                            error = "Could not delete the collection."
                        } finally {
                            writing = false
                        }
                    }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}
